package com.passionapi.settings

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import java.util.LinkedHashMap

/** 设置 / 接口参数草稿与前端 / `.passionApi` JSON 之间的编解码。 */
object SettingsCodec {

    fun toJson(settings: PassionApiSettings): JsonObject {
        val data = settings.data()
        val root = JsonObject()
        root.addProperty("version", 1)
        root.addProperty("activeEnv", data.activeEnv)
        root.addProperty("includeComments", data.includeComments)
        root.addProperty("autoScan", data.autoScan)
        root.addProperty("scanTests", data.scanTests)
        root.addProperty("timeoutMs", data.timeoutMs)
        root.addProperty("insecureTls", data.insecureTls)
        root.addProperty("exportDir", data.exportDir)

        root.add("environments", JsonArray().apply {
            data.environments.forEach { env ->
                add(JsonObject().apply {
                    addProperty("name", env.name)
                    addProperty("baseUrl", env.baseUrl)
                    add("headers", JsonArray().apply {
                        env.headers.forEach { header ->
                            add(JsonObject().apply {
                                addProperty("name", header.name)
                                addProperty("value", header.value)
                                addProperty("enabled", header.enabled)
                            })
                        }
                    })
                })
            }
        })

        root.add("variables", JsonArray().apply {
            data.variables.forEach { variable ->
                add(JsonObject().apply {
                    addProperty("name", variable.name)
                    addProperty("value", variable.value)
                })
            }
        })

        root.add("savedParams", JsonArray().apply {
            data.savedParams.forEach { add(savedParamToJson(it)) }
        })
        return root
    }

    fun apply(settings: PassionApiSettings, obj: JsonObject?) {
        obj ?: return
        val data = settings.data()

        obj.get("activeEnv")?.let { if (it.isJsonPrimitive) data.activeEnv = it.asString }
        obj.get("includeComments")?.let { if (it.isJsonPrimitive) data.includeComments = it.asBoolean }
        obj.get("autoScan")?.let { if (it.isJsonPrimitive) data.autoScan = it.asBoolean }
        obj.get("scanTests")?.let { if (it.isJsonPrimitive) data.scanTests = it.asBoolean }
        obj.get("timeoutMs")?.let { if (it.isJsonPrimitive) data.timeoutMs = it.asLong.coerceIn(1000L, 300_000L) }
        obj.get("insecureTls")?.let { if (it.isJsonPrimitive) data.insecureTls = it.asBoolean }
        obj.get("exportDir")?.let { if (it.isJsonPrimitive) data.exportDir = it.asString }

        obj.getAsJsonArray("environments")?.let { array ->
            val envs = mutableListOf<PassionApiSettings.Env>()
            array.forEach { element ->
                if (!element.isJsonObject) return@forEach
                val env = PassionApiSettings.Env()
                val source = element.asJsonObject
                source.get("name")?.let { if (it.isJsonPrimitive) env.name = it.asString }
                source.get("baseUrl")?.let { if (it.isJsonPrimitive) env.baseUrl = it.asString }
                source.getAsJsonArray("headers")?.forEach { headerElement ->
                    if (!headerElement.isJsonObject) return@forEach
                    val header = PassionApiSettings.Header()
                    val h = headerElement.asJsonObject
                    h.get("name")?.let { if (it.isJsonPrimitive) header.name = it.asString }
                    h.get("value")?.let { if (it.isJsonPrimitive) header.value = it.asString }
                    h.get("enabled")?.let { if (it.isJsonPrimitive) header.enabled = it.asBoolean }
                    env.headers.add(header)
                }
                envs.add(env)
            }
            if (envs.isNotEmpty()) data.environments = envs
        }

        obj.getAsJsonArray("variables")?.let { array ->
            val variables = mutableListOf<PassionApiSettings.Variable>()
            array.forEach { element ->
                if (!element.isJsonObject) return@forEach
                val variable = PassionApiSettings.Variable()
                val v = element.asJsonObject
                v.get("name")?.let { if (it.isJsonPrimitive) variable.name = it.asString }
                v.get("value")?.let { if (it.isJsonPrimitive) variable.value = it.asString }
                variables.add(variable)
            }
            data.variables = variables
        }

        obj.getAsJsonArray("savedParams")?.let { array ->
            data.savedParams = array.map { readSavedParam(it) }.toMutableList()
        }

        if (data.environments.none { it.name == data.activeEnv }) {
            data.activeEnv = data.environments.firstOrNull()?.name ?: "dev"
        }
        if (data.exportDir.isBlank()) data.exportDir = ".passionApi/exports"
    }

    fun draftToJson(draft: PassionApiSettings.Draft): JsonObject = JsonObject().apply {
        add("path", mapJson(draft.path))
        add("query", mapJson(draft.query))
        add("form", mapJson(draft.form))
        add("enabled", JsonObject().apply {
            draft.enabled.forEach { (key, value) -> addProperty(key, value) }
        })
        add("headers", JsonArray().apply {
            draft.headers.forEach { row ->
                add(JsonObject().apply {
                    addProperty("name", row.name)
                    addProperty("value", row.value)
                    addProperty("enabled", row.enabled)
                    addProperty("global", row.global)
                })
            }
        })
        add("custom", JsonArray().apply {
            draft.custom.forEach { add(savedParamToJson(it)) }
        })
        addProperty("body", draft.body)
        addProperty("bodyMode", draft.bodyMode)
        addProperty("method", draft.method)
        addProperty("url", draft.url)
        addProperty("urlCustom", draft.urlCustom)
    }

    fun draftFromJson(obj: JsonObject?): PassionApiSettings.Draft {
        val draft = PassionApiSettings.Draft()
        obj ?: return draft
        draft.path = readMap(obj.getAsJsonObject("path"))
        draft.query = readMap(obj.getAsJsonObject("query"))
        draft.form = readMap(obj.getAsJsonObject("form"))
        draft.enabled = readBooleanMap(obj.getAsJsonObject("enabled"))
        obj.getAsJsonArray("headers")?.forEach { element ->
            if (!element.isJsonObject) return@forEach
            val row = PassionApiSettings.HeaderRow()
            val source = element.asJsonObject
            source.get("name")?.let { if (it.isJsonPrimitive) row.name = it.asString }
            source.get("value")?.let { if (it.isJsonPrimitive) row.value = it.asString }
            source.get("enabled")?.let { if (it.isJsonPrimitive) row.enabled = it.asBoolean }
            source.get("global")?.let { if (it.isJsonPrimitive) row.global = it.asBoolean }
            draft.headers.add(row)
        }
        obj.getAsJsonArray("custom")?.let { array ->
            draft.custom = array.map { readSavedParam(it) }.toMutableList()
        }
        obj.get("body")?.let { if (it.isJsonPrimitive) draft.body = it.asString }
        obj.get("bodyMode")?.let { if (it.isJsonPrimitive) draft.bodyMode = it.asString }
        obj.get("method")?.let { if (it.isJsonPrimitive) draft.method = it.asString }
        obj.get("url")?.let { if (it.isJsonPrimitive) draft.url = it.asString }
        obj.get("urlCustom")?.let { if (it.isJsonPrimitive) draft.urlCustom = it.asBoolean }
        return draft
    }

    private fun mapJson(map: Map<String, String>): JsonObject = JsonObject().apply {
        map.forEach { (key, value) -> addProperty(key, value) }
    }

    private fun savedParamToJson(param: PassionApiSettings.SavedParam): JsonObject = JsonObject().apply {
        addProperty("name", param.name)
        addProperty("value", param.value)
        addProperty("location", param.location)
        addProperty("comment", param.comment)
        addProperty("enabled", param.enabled)
    }

    private fun readSavedParam(element: JsonElement?): PassionApiSettings.SavedParam {
        val param = PassionApiSettings.SavedParam()
        val source = element as? JsonObject ?: return param
        source.get("name")?.let { if (it.isJsonPrimitive) param.name = it.asString }
        source.get("value")?.let { if (it.isJsonPrimitive) param.value = it.asString }
        source.get("location")?.let { if (it.isJsonPrimitive) param.location = it.asString }
        source.get("comment")?.let { if (it.isJsonPrimitive) param.comment = it.asString }
        source.get("enabled")?.let { if (it.isJsonPrimitive) param.enabled = it.asBoolean }
        return param
    }

    private fun readMap(obj: JsonObject?): MutableMap<String, String> {
        val map = LinkedHashMap<String, String>()
        obj?.entrySet()?.forEach { entry ->
            if (entry.value.isJsonPrimitive) map[entry.key] = entry.value.asString
        }
        return map
    }

    private fun readBooleanMap(obj: JsonObject?): MutableMap<String, Boolean> {
        val map = LinkedHashMap<String, Boolean>()
        obj?.entrySet()?.forEach { entry ->
            if (entry.value.isJsonPrimitive) {
                val primitive = entry.value.asJsonPrimitive
                map[entry.key] = if (primitive.isBoolean) primitive.asBoolean else primitive.asString.toBoolean()
            }
        }
        return map
    }
}
