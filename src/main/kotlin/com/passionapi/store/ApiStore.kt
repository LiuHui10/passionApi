package com.passionapi.store

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.passionapi.model.ApiEndpoint
import com.passionapi.settings.PassionApiSettings
import com.passionapi.settings.SettingsCodec
import com.intellij.util.Alarm

/**
 * 项目级接口 / 参数 / 历史存储。
 *
 * 优先读取 `.passionApi` 下的缓存，避免每次打开 IDE 都全量扫描；
 * 再次扫描时只把新接口追加进来，已有接口同步元数据，用户填过的参数不受影响。
 */
@Service(Service.Level.PROJECT)
class ApiStore(private val project: Project) : Disposable {

    private val lock = Any()
    private val alarm = Alarm(Alarm.ThreadToUse.POOLED_THREAD, project)

    private var endpoints: MutableList<ApiEndpoint> = mutableListOf()
    private var drafts: MutableMap<String, PassionApiSettings.Draft> = linkedMapOf()
    private var history: MutableList<PassionApiSettings.History> = mutableListOf()

    private var loaded = false
    private var endpointsDirty = false
    private var draftsDirty = false
    private var historyDirty = false
    private var lastUpdatedAt = 0L
    private var lastScanAt = 0L

    class MergeResult(
        val endpoints: List<ApiEndpoint>,
        val added: Int,
        val updated: Int,
        val newIds: List<String>,
        val firstRun: Boolean
    )

    class StoreInfo(
        var dir: String = ProjectStorage.DIR_NAME,
        var dirPath: String = "",
        var endpointCount: Int = 0,
        var draftCount: Int = 0,
        var historyCount: Int = 0,
        var updatedAt: Long = 0,
        var lastScanAt: Long = 0,
        var ignored: Boolean = false
    )

    fun allEndpoints(): List<ApiEndpoint> = synchronized(lock) {
        ensureLoadedLocked()
        endpoints.toList()
    }

    fun findById(id: String): ApiEndpoint? = synchronized(lock) {
        ensureLoadedLocked()
        endpoints.firstOrNull { it.id == id }
    }

    fun draftsJson(): JsonObject = synchronized(lock) {
        ensureLoadedLocked()
        JsonObject().apply {
            drafts.forEach { (id, draft) -> add(id, SettingsCodec.draftToJson(draft)) }
        }
    }

    fun history(): List<PassionApiSettings.History> = synchronized(lock) {
        ensureLoadedLocked()
        history.toList()
    }

    fun saveDraft(endpointId: String, draft: JsonObject) {
        if (endpointId.isBlank()) return
        synchronized(lock) {
            ensureLoadedLocked()
            drafts[endpointId] = SettingsCodec.draftFromJson(draft)
            draftsDirty = true
        }
        scheduleFlush()
    }

    fun addHistory(item: PassionApiSettings.History) {
        synchronized(lock) {
            ensureLoadedLocked()
            history.add(0, item)
            while (history.size > 40) history.removeAt(history.size - 1)
            historyDirty = true
        }
        scheduleFlush(delayMs = 400)
    }

    fun clearHistory() {
        synchronized(lock) {
            ensureLoadedLocked()
            history.clear()
            historyDirty = true
        }
        scheduleFlush(delayMs = 120)
    }

    fun merge(scanned: List<ApiEndpoint>): MergeResult = synchronized(lock) {
        ensureLoadedLocked()
        val wasEmpty = endpoints.isEmpty()
        val existing = endpoints.associateBy { it.id }
        val newIds = mutableListOf<String>()
        val matchedIds = mutableSetOf<String>()
        val scannedKeyCount = scanned.groupingBy { it.methodKey() }.eachCount()
        var updated = 0

        scanned.forEach { fresh ->
            if (fresh.id.isBlank()) return@forEach
            val old = existing[fresh.id]
            if (old != null) {
                if (old.metadataSignature() != fresh.metadataSignature()) updated += 1
                old.copyMetaFrom(fresh)
                matchedIds.add(old.id)
            } else {
                // 方法路由改路径时会生成新 id，这里沿用同一个方法的老记录，避免重复。
                val candidate = if (scannedKeyCount[fresh.methodKey()] == 1) {
                    endpoints.firstOrNull { it.id !in matchedIds && it.methodKey() == fresh.methodKey() }
                } else {
                    null
                }
                if (candidate != null) {
                    updated += 1
                    candidate.copyMetaFrom(fresh)
                    matchedIds.add(candidate.id)
                } else {
                    endpoints.add(fresh)
                    matchedIds.add(fresh.id)
                    newIds.add(fresh.id)
                }
            }
        }

        endpoints = endpoints.sortedWith(
            compareBy({ it.module }, { it.controllerClass }, { it.path }, { it.httpMethod })
        ).toMutableList()
        val now = System.currentTimeMillis()
        lastUpdatedAt = now
        lastScanAt = now
        endpointsDirty = true
        flushLocked()

        MergeResult(endpoints.toList(), newIds.size, updated, newIds, wasEmpty)
    }

    private fun ApiEndpoint.methodKey(): String =
        "$controllerClass|$methodName|$httpMethod"

    /** 上次扫描写盘的时间，用于判断增量扫描范围。 */
    fun lastScanAt(): Long = synchronized(lock) {
        ensureLoadedLocked()
        lastScanAt
    }

    fun info(): StoreInfo = synchronized(lock) {
        ensureLoadedLocked()
        StoreInfo(
            dir = ProjectStorage.DIR_NAME,
            dirPath = ProjectStorage.root(project)?.absolutePath.orEmpty(),
            endpointCount = endpoints.size,
            draftCount = drafts.size,
            historyCount = history.size,
            updatedAt = lastUpdatedAt,
            lastScanAt = lastScanAt
        )
    }

    fun hasEndpoints(): Boolean = synchronized(lock) {
        ensureLoadedLocked()
        endpoints.isNotEmpty()
    }

    fun flushNow() {
        synchronized(lock) {
            ensureLoadedLocked()
            flushLocked()
        }
    }

    private fun ensureLoadedLocked() {
        if (loaded) return
        loaded = true
        ProjectStorage.ensureRoot(project)

        val apis = ProjectStorage.readObject(project, "apis.json")
        if (apis != null) {
            lastUpdatedAt = apis.get("updatedAt")?.takeIf { it.isJsonPrimitive }?.asLong ?: 0L
            lastScanAt = apis.get("lastScanAt")?.takeIf { it.isJsonPrimitive }?.asLong ?: lastUpdatedAt
            apis.getAsJsonArray("endpoints")?.forEach { element ->
                val obj = element as? JsonObject ?: return@forEach
                try {
                    endpoints.add(EndpointCodec.fromJson(obj))
                } catch (_: Throwable) {
                    // 单条损坏时跳过，保留其余接口
                }
            }
        }

        val params = ProjectStorage.readObject(project, "params.json")
        params?.getAsJsonObject("drafts")?.entrySet()?.forEach { entry ->
            val obj = entry.value as? JsonObject ?: return@forEach
            try {
                drafts[entry.key] = SettingsCodec.draftFromJson(obj)
            } catch (_: Throwable) {
                // ignore broken draft
            }
        }

        val savedHistory = ProjectStorage.readObject(project, "history.json")
        savedHistory?.getAsJsonArray("history")?.forEach { element ->
            val obj = element as? JsonObject ?: return@forEach
            try {
                history.add(historyFromJson(obj))
            } catch (_: Throwable) {
                // ignore broken history row
            }
        }

        endpoints = endpoints.sortedWith(
            compareBy({ it.module }, { it.controllerClass }, { it.path }, { it.httpMethod })
        ).toMutableList()
    }

    private fun scheduleFlush(delayMs: Int = 900) {
        alarm.cancelAllRequests()
        alarm.addRequest({ flushNow() }, delayMs)
    }

    private fun flushLocked() {
        if (endpointsDirty) {
            val payload = JsonObject().apply {
                addProperty("version", 1)
                addProperty("updatedAt", lastUpdatedAt)
                addProperty("lastScanAt", lastScanAt)
                addProperty("count", endpoints.size)
                add("endpoints", JsonArray().apply {
                    endpoints.forEach { add(EndpointCodec.toJson(it)) }
                })
            }
            if (ProjectStorage.write(project, "apis.json", payload)) endpointsDirty = false
        }

        if (draftsDirty) {
            val payload = JsonObject().apply {
                addProperty("version", 1)
                addProperty("updatedAt", System.currentTimeMillis())
                add("drafts", JsonObject().apply {
                    drafts.forEach { (id, draft) -> add(id, SettingsCodec.draftToJson(draft)) }
                })
            }
            if (ProjectStorage.write(project, "params.json", payload)) draftsDirty = false
        }

        if (historyDirty) {
            val payload = JsonObject().apply {
                addProperty("version", 1)
                add("history", JsonArray().apply {
                    history.forEach { add(historyToJson(it)) }
                })
            }
            if (ProjectStorage.write(project, "history.json", payload)) historyDirty = false
        }
    }

    private fun historyToJson(item: PassionApiSettings.History): JsonObject = JsonObject().apply {
        addProperty("endpointId", item.endpointId)
        addProperty("method", item.method)
        addProperty("path", item.path)
        addProperty("url", item.url)
        addProperty("status", item.status)
        addProperty("ok", item.ok)
        addProperty("time", item.time)
        addProperty("at", item.at)
    }

    private fun historyFromJson(obj: JsonObject): PassionApiSettings.History =
        PassionApiSettings.History().apply {
            endpointId = obj.str("endpointId")
            method = obj.str("method", "GET").ifBlank { "GET" }
            path = obj.str("path")
            url = obj.str("url")
            status = obj.num("status")
            ok = obj.get("ok")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
            time = obj.long("time")
            at = obj.long("at")
        }

    private fun JsonObject.str(name: String, fallback: String = ""): String =
        get(name)?.takeIf { it.isJsonPrimitive }?.asString ?: fallback

    private fun JsonObject.num(name: String, fallback: Int = 0): Int =
        get(name)?.takeIf { it.isJsonPrimitive }?.asInt ?: fallback

    private fun JsonObject.long(name: String, fallback: Long = 0L): Long =
        get(name)?.takeIf { it.isJsonPrimitive }?.asLong ?: fallback

    override fun dispose() {
        try {
            flushNow()
        } catch (_: Throwable) {
            // project is closing, ignore
        }
    }

    companion object {
        fun getInstance(project: Project): ApiStore =
            project.getService(ApiStore::class.java)
    }
}

/** 接口元数据签名，用来判断扫描结果有没有实质变化。 */
internal fun ApiEndpoint.metadataSignature(): String = buildString {
    append(module).append('|')
    append(controllerClass).append('|')
    append(controller).append('|')
    append(methodName).append('|')
    append(httpMethod).append('|')
    append(path).append('|')
    append(summary).append('|')
    append(description).append('|')
    append(contentType).append('|')
    append(returnType).append('|')
    append(deprecated).append('|')
    append(bodyJson).append('|')
    params.forEach { param ->
        append(param.name).append(':')
        append(param.location).append(':')
        append(param.type).append(':')
        append(param.required).append(':')
        append(param.defaultValue).append(':')
        append(param.comment).append(';')
    }
}

/** 把最新扫描结果同步到已有记录，保留 id 与用户草稿的绑定关系。 */
internal fun ApiEndpoint.copyMetaFrom(other: ApiEndpoint) {
    module = other.module
    controller = other.controller
    controllerClass = other.controllerClass
    controllerPath = other.controllerPath
    methodName = other.methodName
    httpMethod = other.httpMethod
    path = other.path
    summary = other.summary
    description = other.description
    params.clear()
    params.addAll(other.params)
    bodyClass = other.bodyClass
    bodyJson = other.bodyJson
    bodyJsonAnnotated = other.bodyJsonAnnotated
    contentType = other.contentType
    returnType = other.returnType
    deprecated = other.deprecated
    filePath = other.filePath
    line = other.line
    offset = other.offset
    tags.clear()
    tags.addAll(other.tags)
}
