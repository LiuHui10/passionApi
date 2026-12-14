package com.passionapi.ui

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.jcef.JBCefApp
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.ui.jcef.JBCefBrowserBase
import com.intellij.ui.jcef.JBCefJSQuery
import com.passionapi.doc.ApiDocExporter
import com.passionapi.git.GitIgnoreService
import com.passionapi.http.RequestExecutor
import com.passionapi.model.ApiEndpoint
import com.passionapi.model.HeaderLine
import com.passionapi.model.RequestSpec
import com.passionapi.model.ResponseData
import com.passionapi.scan.ScanService
import com.passionapi.settings.PassionApiSettings
import com.passionapi.settings.SettingsCodec
import com.passionapi.store.ApiStore
import com.passionapi.store.ProjectStorage
import java.awt.BorderLayout
import java.awt.Color
import java.awt.datatransfer.StringSelection
import javax.swing.BorderFactory
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.SwingConstants
import kotlin.math.abs

/**
 * passionApi 工具窗口：JCEF 承载网页界面，Java 侧负责 PSI 扫描、HTTP、导出与项目级存储。
 */
class PassionApiPanel(private val project: Project) : Disposable {

    private val settings by lazy { PassionApiSettings.getInstance(project) }
    private val scanService by lazy { project.getService(ScanService::class.java) }
    private val store by lazy { ApiStore.getInstance(project) }
    private val uiService by lazy { project.getService(PassionApiUiService::class.java) }
    private val gson = GsonBuilder().disableHtmlEscaping().create()

    private val rootPanel = JPanel(BorderLayout())
    private var browser: JBCefBrowser? = null
    private var jsQuery: JBCefJSQuery? = null
    private var pageReady = false
    private var pendingEndpointId: String? = null

    @Volatile
    private var activeSendThread: Thread? = null

    @Volatile
    private var cancelRequested = false

    @Volatile
    private var sendInFlight = false

    private val fallbackComponent: JComponent by lazy { createFallbackComponent() }

    val component: JComponent
        get() = rootPanel

    init {
        rootPanel.background = JBColor(Color(0xF4F7FB), Color(0x090D13))
        rootPanel.add(loadingComponent(), BorderLayout.CENTER)
        // 工具窗口先显示加载占位，JCEF 初始化完成后再替换，避免首次打开时白屏。
        ApplicationManager.getApplication().invokeLater {
            if (project.isDisposed) return@invokeLater
            uiService.attach(this)
            createBrowser()
        }
    }

    private fun createBrowser() {
        if (browser != null) return
        if (!JBCefApp.isSupported()) {
            showFallback()
            return
        }
        try {
            val cefBrowser = JBCefBrowser.createBuilder()
                .setOffScreenRendering(false)
                .build()
            cefBrowser.component.background = JBColor(Color(0xF4F7FB), Color(0x090D13))
            browser = cefBrowser
            // 显式声明为 JBCefBrowserBase，选用非弃用的 create(JBCefBrowserBase) 重载。
            jsQuery = JBCefJSQuery.create(cefBrowser as JBCefBrowserBase).also { query ->
                query.addHandler { request ->
                    try {
                        handleMessage(request)
                    } catch (t: Throwable) {
                        notifyError(t)
                    }
                    JBCefJSQuery.Response("ok")
                }
            }
            LauncherHolder.cefReady = true
            rootPanel.removeAll()
            rootPanel.add(cefBrowser.component, BorderLayout.CENTER)
            rootPanel.revalidate()
            rootPanel.repaint()
            cefBrowser.loadHTML(buildHtml())
        } catch (t: Throwable) {
            LauncherHolder.cefReady = false
            browser = null
            notifyError(t)
            showFallback()
        }
    }

    private fun loadingComponent(): JComponent = JPanel(BorderLayout()).apply {
        background = JBColor(Color(0xF4F7FB), Color(0x090D13))
        add(JBLabel("正在加载 passionApi 界面…").apply {
            horizontalAlignment = SwingConstants.CENTER
        }, BorderLayout.CENTER)
    }

    private fun showFallback() {
        rootPanel.removeAll()
        rootPanel.add(fallbackComponent, BorderLayout.CENTER)
        rootPanel.revalidate()
        rootPanel.repaint()
    }

    private fun buildHtml(): String {
        var html = readResource("/web/index.html")
        html = html.replace("/*__CSS__*/", readResource("/web/app.css"))
        html = html.replace("/*__BRIDGE__*/", bridgeScript())
        html = html.replace("/*__BOOTSTRAP__*/", bootstrapJson())
        html = html.replace("/*__JS__*/", readResource("/web/app.js"))
        return html
    }

    private fun readResource(path: String): String =
        javaClass.getResourceAsStream(path)?.use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        } ?: ""

    private fun bridgeScript(): String {
        val query = jsQuery ?: return ""
        val inject = query.inject("payload")
        return buildString {
            append("window.__sendToIde = function (payload) {\n")
            append("    try {\n")
            append("        ").append(inject).append("\n")
            append("    } catch (e) { console.error(e); }\n")
            append("};\n")
        }
    }

    private fun bootstrapJson(): String {
        val root = JsonObject()
        root.addProperty("theme", if (JBColor.isBright()) "light" else "dark")
        root.addProperty("version", "1.0.2")
        root.addProperty("projectName", project.name)
        root.addProperty("projectPath", project.basePath.orEmpty())
        root.addProperty("dataDir", ProjectStorage.DIR_NAME)
        root.addProperty("dataDirPath", ProjectStorage.root(project)?.absolutePath.orEmpty())
        root.add("settings", SettingsCodec.toJson(settings))
        root.add("endpoints", gson.toJsonTree(store.allEndpoints()))
        root.add("drafts", store.draftsJson())
        root.add("history", gson.toJsonTree(store.history()))

        val info = store.info().also { it.ignored = GitIgnoreService.contains(project) }
        root.add("store", gson.toJsonTree(info))
        root.addProperty("gitignoreIgnored", info.ignored)

        // 避免 JSON 字符串中的 "</script>" 破坏内联脚本
        return gson.toJson(root).replace("<", "\\u003c")
    }

    private fun handleMessage(raw: String) {
        val root = try {
            JsonParser.parseString(raw).asJsonObject
        } catch (_: Throwable) {
            return
        }
        val type = root.get("type")?.takeIf { it.isJsonPrimitive }?.asString ?: return
        when (type) {
            "ready" -> {
                pageReady = true
                flushPendingEndpoint()
            }
            "scan" -> doScan(root)
            "send" -> doSend(root)
            "cancelSend" -> cancelSend()
            "export" -> doExport(root)
            "gitignore" -> doGitIgnore()
            "settings:save" -> {
                SettingsCodec.apply(settings, root.getAsJsonObject("settings"))
                settings.save()
                val payload = JsonObject()
                payload.add("settings", SettingsCodec.toJson(settings))
                payload.add("store", storeInfoJson())
                payload.addProperty("savedAt", System.currentTimeMillis())
                push("onSettingsSaved", gson.toJson(payload))
            }
            "draft:save" -> {
                val endpointId = root.get("endpointId")?.asString.orEmpty()
                val draft = root.getAsJsonObject("draft")
                if (endpointId.isNotBlank() && draft != null) {
                    store.saveDraft(endpointId, draft)
                }
            }
            "history:clear" -> {
                store.clearHistory()
                pushToast("请求历史已清空", "info")
            }
            "openDataDir" -> {
                if (ProjectStorage.openFolder(project)) {
                    pushToast("已打开 ${ProjectStorage.DIR_NAME} 目录", "success")
                } else {
                    pushToast("无法打开目录，请手动进入项目根目录查看", "error")
                }
            }
            "openSource" -> openSource(root)
            "copy" -> {
                val text = root.get("text")?.asString.orEmpty()
                if (text.isNotEmpty()) {
                    CopyPasteManager.getInstance().setContents(StringSelection(text))
                }
            }
        }
    }

    private fun doScan(root: JsonObject) {
        val force = root.get("force")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
        val silent = root.get("silent")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
        val includeTests = root.get("includeTests")?.takeIf { it.isJsonPrimitive }?.asBoolean
            ?: settings.data().scanTests

        ApplicationManager.getApplication().executeOnPooledThread {
            try {
                var lastPush = 0L
                val since = if (force) null else store.lastScanAt().takeIf { it > 0L }
                val scanned = scanService.scan(force, includeTests, since) { done, total ->
                    val now = System.currentTimeMillis()
                    if (done == total || now - lastPush > 120) {
                        lastPush = now
                        push("onScanProgress", gson.toJson(mapOf("done" to done, "total" to total)))
                    }
                }
                val merged = store.merge(scanned)
                val payload = JsonObject().apply {
                    add("endpoints", gson.toJsonTree(merged.endpoints))
                    addProperty("count", merged.endpoints.size)
                    addProperty("added", merged.added)
                    addProperty("updated", merged.updated)
                    add("newIds", gson.toJsonTree(merged.newIds))
                    addProperty("firstRun", merged.firstRun)
                    addProperty("silent", silent)
                    add("store", storeInfoJson())
                }
                push("onScanDone", gson.toJson(payload))
            } catch (t: Throwable) {
                push(
                    "onScanError",
                    gson.toJson(mapOf("message" to (t.message ?: t.javaClass.simpleName)))
                )
            }
        }
    }

    private fun doSend(root: JsonObject) {
        val payload = root.getAsJsonObject("payload") ?: return
        val endpointId = payload.get("endpointId")?.asString.orEmpty()
        val url = payload.get("url")?.asString.orEmpty()

        if (url.isBlank()) {
            pushToast("请求 URL 为空", "error")
            return
        }

        val spec = RequestSpec(
            method = payload.get("method")?.asString ?: "GET",
            url = url,
            body = payload.get("body")?.takeIf { it.isJsonPrimitive }?.asString,
            contentType = payload.get("contentType")?.asString.orEmpty(),
            timeoutMs = payload.get("timeoutMs")?.asLong ?: settings.data().timeoutMs,
            insecureTls = payload.get("insecureTls")?.asBoolean ?: settings.data().insecureTls
        )

        payload.getAsJsonArray("headers")?.forEach { element ->
            if (!element.isJsonObject) return@forEach
            val header = element.asJsonObject
            val name = header.get("name")?.asString.orEmpty()
            val value = header.get("value")?.asString.orEmpty()
            if (name.isNotBlank()) {
                spec.headers.add(HeaderLine(name, substitute(value)))
            }
        }

        spec.url = substitute(spec.url)
        spec.body = spec.body?.let { substitute(it) }

        cancelRequested = false
        sendInFlight = true
        ApplicationManager.getApplication().executeOnPooledThread {
            val worker = Thread.currentThread()
            activeSendThread = worker
            val result = try {
                if (cancelRequested) {
                    cancelledResponse(spec.url)
                } else {
                    RequestExecutor.execute(spec)
                }
            } finally {
                if (activeSendThread === worker) activeSendThread = null
                sendInFlight = false
            }
            if (cancelRequested) {
                result.ok = false
                result.cancelled = true
                result.status = 0
                result.statusText = ""
                result.body = ""
                result.error = "请求已取消"
            }
            cancelRequested = false
            push("onSendResult", gson.toJson(result))
            if (!result.cancelled) {
                ApplicationManager.getApplication().invokeLater {
                    recordHistory(endpointId, spec, result)
                }
            }
        }
    }

    private fun cancelledResponse(url: String): ResponseData = ResponseData(url = url).apply {
        ok = false
        cancelled = true
        status = 0
        statusText = ""
        body = ""
        error = "请求已取消"
    }

    /** 终止当前正在进行的请求：中断阻塞中的 HttpClient 调用。 */
    private fun cancelSend() {
        if (!sendInFlight) {
            pushToast("当前没有正在进行的请求", "info")
            return
        }
        cancelRequested = true
        activeSendThread?.interrupt()
    }

    private fun recordHistory(endpointId: String, spec: RequestSpec, result: ResponseData) {
        val item = PassionApiSettings.History()
        item.endpointId = endpointId
        item.method = spec.method
        item.url = spec.url
        item.path = try {
            java.net.URI.create(spec.url).path
        } catch (_: Exception) {
            spec.url
        }
        item.status = result.status
        item.ok = result.ok
        item.time = result.durationMs
        item.at = System.currentTimeMillis()
        store.addHistory(item)
    }

    private fun doExport(root: JsonObject) {
        val payload = root.getAsJsonObject("payload") ?: return
        val format = payload.get("format")?.asString ?: "all"
        val ids = payload.getAsJsonArray("endpointIds")
            ?.mapNotNull { if (it.isJsonPrimitive) it.asString else null }
            .orEmpty()

        ApplicationManager.getApplication().executeOnPooledThread {
            try {
                val all = store.allEndpoints()
                val chosen = if (ids.isEmpty()) all else all.filter { it.id in ids }
                if (chosen.isEmpty()) {
                    pushToast("没有可导出的接口，请先扫描", "error")
                    return@executeOnPooledThread
                }
                val files = ApiDocExporter.export(project, chosen, settings, format)
                push("onExportDone", gson.toJson(mapOf("paths" to files)))
            } catch (t: Throwable) {
                pushToast("导出失败：${t.message ?: t.javaClass.simpleName}", "error")
            }
        }
    }

    private fun doGitIgnore() {
        val result = GitIgnoreService.add(project)
        val payload = JsonObject().apply {
            addProperty("added", result == GitIgnoreService.Result.ADDED || result == GitIgnoreService.Result.UPDATED)
            addProperty("ignored", GitIgnoreService.contains(project))
            addProperty(
                "message",
                when (result) {
                    GitIgnoreService.Result.ADDED -> "已把 .passionApi 写入 .gitignore"
                    GitIgnoreService.Result.UPDATED -> "已清理旧规则，并把 .passionApi 写入 .gitignore"
                    GitIgnoreService.Result.EXISTS -> ".gitignore 里已存在 .passionApi 规则"
                    GitIgnoreService.Result.NO_PROJECT -> "当前没有打开的项目"
                }
            )
        }
        push("onGitignore", gson.toJson(payload))
    }

    private fun storeInfoJson(): JsonObject {
        val info = store.info().also { it.ignored = GitIgnoreService.contains(project) }
        return gson.toJsonTree(info).asJsonObject
    }

    private fun openSource(root: JsonObject) {
        val path = root.get("path")?.asString.orEmpty()
        if (path.isBlank()) return
        val offset = root.get("offset")?.asInt ?: 0
        val line = root.get("line")?.asInt ?: 0
        val file = LocalFileSystem.getInstance().findFileByPath(path)
            ?: LocalFileSystem.getInstance().refreshAndFindFileByPath(path)
        if (file == null) {
            pushToast("找不到源码文件：$path", "error")
            return
        }
        // OpenFileDescriptor.navigate 会访问编辑器模型，必须回到 EDT 执行。
        ApplicationManager.getApplication().invokeLater {
            val descriptor = if (line > 0) {
                OpenFileDescriptor(project, file, line - 1, 0)
            } else {
                OpenFileDescriptor(project, file, offset.coerceAtLeast(0), 0)
            }
            descriptor.navigate(true)
        }
    }

    /** 从编辑器行标记定位到具体接口：优先使用 `.passionApi` 缓存，必要时增量扫描。 */
    fun locateEndpoint(filePath: String, offset: Int) {
        ApplicationManager.getApplication().executeOnPooledThread {
            try {
                var all = store.allEndpoints()
                var match = closest(all, filePath, offset)
                if (match == null) {
                    val scanned = scanService.scan(false, settings.data().scanTests, null) { _, _ -> }
                    val merged = store.merge(scanned)
                    all = merged.endpoints
                    match = closest(all, filePath, offset)
                    if (merged.added > 0 || merged.updated > 0) {
                        val payload = JsonObject().apply {
                            add("endpoints", gson.toJsonTree(merged.endpoints))
                            addProperty("count", merged.endpoints.size)
                            addProperty("added", merged.added)
                            addProperty("updated", merged.updated)
                            add("newIds", gson.toJsonTree(merged.newIds))
                            addProperty("firstRun", merged.firstRun)
                            addProperty("silent", true)
                            add("store", storeInfoJson())
                        }
                        push("onScanDone", gson.toJson(payload))
                    }
                }
                val id = match?.id
                ApplicationManager.getApplication().invokeLater {
                    if (id != null) {
                        focusEndpoint(id)
                    } else {
                        pushToast("没有找到这个接口，请先点击「扫描」", "info")
                    }
                }
            } catch (t: Throwable) {
                notifyError(t)
            }
        }
    }

    private fun closest(list: List<ApiEndpoint>, filePath: String, offset: Int): ApiEndpoint? =
        list.filter { it.filePath == filePath }.minByOrNull { abs(it.offset - offset) }

    private fun focusEndpoint(endpointId: String) {
        pendingEndpointId = endpointId
        flushPendingEndpoint()
    }

    private fun flushPendingEndpoint() {
        val id = pendingEndpointId ?: return
        if (!pageReady) return
        pendingEndpointId = null
        push("onSelectEndpoint", gson.toJson(mapOf("endpointId" to id)))
    }

    private fun substitute(text: String): String {
        var value = text
        settings.data().variables.forEach { variable ->
            if (variable.name.isNotBlank()) {
                value = value.replace("{{${variable.name}}}", variable.value)
            }
        }
        return value
    }

    private fun push(function: String, json: String) {
        ApplicationManager.getApplication().invokeLater {
            try {
                browser?.cefBrowser?.executeJavaScript(
                    "window.PassionApi && window.PassionApi.$function($json);",
                    "",
                    0
                )
            } catch (t: Throwable) {
                notifyError(t)
            }
        }
    }

    private fun pushToast(message: String, kind: String) {
        push("onToast", gson.toJson(mapOf("message" to message, "kind" to kind)))
    }

    private fun notifyError(t: Throwable) {
        NotificationGroupManager.getInstance()
            .getNotificationGroup("passionApi")
            .createNotification(
                "passionApi",
                t.message ?: t.javaClass.simpleName,
                NotificationType.ERROR
            )
            .notify(project)
    }

    private fun createFallbackComponent(): JComponent {
        val panel = JPanel(BorderLayout())
        panel.border = BorderFactory.createEmptyBorder(20, 20, 20, 20)
        val label = JBLabel(
            "<html><body style='width:320px'>" +
                "<b>passionApi 需要 JCEF</b><br><br>" +
                "当前 IDE 没有启用 Chromium 内嵌浏览器，界面无法渲染。<br><br>" +
                "可在 <b>Help → Find Action → Registry</b> 中确认 " +
                "<code>ide.browser.jcef.enabled</code> 为开启状态，然后重启 IDE。" +
                "</body></html>"
        )
        panel.add(label, BorderLayout.NORTH)
        return panel
    }

    override fun dispose() {
        try {
            cancelRequested = true
            activeSendThread?.interrupt()
        } catch (_: Throwable) {
            // ignore
        }
        uiService.detach(this)
        try {
            store.flushNow()
            settings.saveNow()
        } catch (_: Throwable) {
            // ignore
        }
        browser?.let { Disposer.dispose(it) }
        browser = null
        jsQuery = null
        pageReady = false
        pendingEndpointId = null
        LauncherHolder.cefReady = false
    }
}

/** 仅用于调试时判断 JCEF 是否初始化成功。 */
object LauncherHolder {
    @Volatile
    var cefReady: Boolean = false
}