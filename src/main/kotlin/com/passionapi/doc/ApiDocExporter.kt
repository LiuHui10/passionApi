package com.passionapi.doc

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.passionapi.model.ApiEndpoint
import com.passionapi.model.ApiParam
import com.passionapi.settings.PassionApiSettings
import java.io.File
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.nio.charset.StandardCharsets

object ApiDocExporter {

    private val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
    private val fileStamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
    private val readStamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun export(
        project: Project,
        endpoints: List<ApiEndpoint>,
        settings: PassionApiSettings,
        format: String
    ): List<String> {
        val basePath = project.basePath ?: return emptyList()
        val exportDir = settings.data().exportDir.trim().ifBlank { ".passionApi/exports" }
        val dir = File(basePath, exportDir)
        dir.mkdirs()

        val stamp = LocalDateTime.now().format(fileStamp)
        val now = LocalDateTime.now().format(readStamp)
        val written = mutableListOf<String>()

        if (format == "md" || format == "all") {
            val file = File(dir, "api-docs-$stamp.md")
            file.writeText(markdown(project.name, endpoints, settings, now), Charsets.UTF_8)
            written += file.absolutePath
        }
        if (format == "html" || format == "all") {
            val file = File(dir, "api-docs-$stamp.html")
            file.writeText(html(project.name, endpoints, settings, now), Charsets.UTF_8)
            written += file.absolutePath
        }
        if (format == "openapi" || format == "all") {
            val file = File(dir, "openapi-$stamp.json")
            file.writeText(openapi(project.name, endpoints, settings), Charsets.UTF_8)
            written += file.absolutePath
        }

        LocalFileSystem.getInstance().refreshAndFindFileByPath(dir.absolutePath)
        return written
    }

    // ------------------------------------------------------------------ Markdown

    private fun markdown(
        projectName: String,
        endpoints: List<ApiEndpoint>,
        settings: PassionApiSettings,
        now: String
    ): String {
        val env = settings.activeEnv()
        val builder = StringBuilder()
        builder.appendLine("# $projectName · API 文档")
        builder.appendLine()
        builder.appendLine("> passionApi 自动生成 · $now · 共 **${endpoints.size}** 个接口 · 环境 `${env.name}` · `${env.baseUrl}`")
        builder.appendLine()

        val groups = endpoints.groupBy { it.controllerClass }
        builder.appendLine("## 目录")
        builder.appendLine()
        groups.entries.forEachIndexed { index, entry ->
            val controller = entry.value.firstOrNull()?.controller ?: entry.key
            builder.appendLine("- [$controller](#controller-$index) · ${entry.value.size} 个接口")
        }
        builder.appendLine()

        groups.entries.forEachIndexed { index, entry ->
            val items = entry.value
            val controller = items.firstOrNull()?.controller ?: entry.key
            builder.appendLine("<a id=\"controller-$index\"></a>")
            builder.appendLine()
            builder.appendLine("## $controller")
            builder.appendLine()
            builder.appendLine("`${entry.key}` · 基础路径 `${items.firstOrNull()?.controllerPath.orEmpty()}`")
            builder.appendLine()

            items.forEach { endpoint ->
                builder.appendLine("### `${endpoint.httpMethod}` `${endpoint.path}`")
                builder.appendLine()
                if (endpoint.summary.isNotBlank()) {
                    builder.appendLine("**${escapeMd(endpoint.summary)}**")
                    builder.appendLine()
                }
                if (endpoint.description.isNotBlank() && endpoint.description != endpoint.summary) {
                    builder.appendLine(escapeMd(endpoint.description))
                    builder.appendLine()
                }
                builder.appendLine("| 项 | 值 |")
                builder.appendLine("| --- | --- |")
                builder.appendLine("| 控制器方法 | `${endpoint.controllerClass}#${endpoint.methodName}` |")
                builder.appendLine("| 返回类型 | `${escapeMd(endpoint.returnType)}` |")
                builder.appendLine("| Content-Type | `${endpoint.contentType.ifBlank { "application/json" }}` |")
                builder.appendLine()

                val paramGroups = endpoint.params.filter { it.location != "body" }.groupBy { it.location }
                if (paramGroups.isNotEmpty()) {
                    builder.appendLine("**请求参数**")
                    builder.appendLine()
                    paramGroups.forEach { (location, params) ->
                        builder.appendLine("${locationName(location)}（${params.size}）")
                        builder.appendLine()
                        builder.appendLine("| 名称 | 类型 | 必填 | 说明 | 示例 |")
                        builder.appendLine("| --- | --- | --- | --- | --- |")
                        params.forEach { param ->
                            builder.appendLine(
                                "| `${param.name}` | `${escapeMd(param.type)}` | ${if (param.required) "是" else "否"} | " +
                                    "${escapeMd(param.comment)} | `${escapeMd(param.defaultValue.ifBlank { param.sample })}` |"
                            )
                        }
                        builder.appendLine()
                    }
                }

                if (endpoint.bodyJson.isNotBlank()) {
                    builder.appendLine("**请求体示例（含字段注释）**")
                    builder.appendLine()
                    builder.appendLine("```jsonc")
                    builder.appendLine(endpoint.bodyJsonAnnotated.ifBlank { endpoint.bodyJson })
                    builder.appendLine("```")
                    builder.appendLine()
                }

                builder.appendLine("**cURL**")
                builder.appendLine()
                builder.appendLine("```bash")
                builder.appendLine(curl(endpoint, env.baseUrl))
                builder.appendLine("```")
                builder.appendLine()
                builder.appendLine("---")
                builder.appendLine()
            }
        }

        return builder.toString()
    }

    // ---------------------------------------------------------------------- HTML

    private fun html(
        projectName: String,
        endpoints: List<ApiEndpoint>,
        settings: PassionApiSettings,
        now: String
    ): String {
        val env = settings.activeEnv()
        val builder = StringBuilder()
        builder.append("<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">")
        builder.append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
        builder.append("<title>").append(esc(projectName)).append(" · API 文档</title><style>")
        builder.append(DOC_CSS)
        builder.append("</style></head><body>")

        builder.append("<header class=\"hero\"><div class=\"hero-inner\">")
        builder.append("<div class=\"brand\"><div class=\"mark\">PP</div><div>")
        builder.append("<div class=\"eyebrow\">PASSIONAPI API DOCUMENT</div>")
        builder.append("<h1>").append(esc(projectName)).append(" <span>API 文档</span></h1>")
        builder.append("<p class=\"sub\">自动扫描 · 入参与注释同步 · ").append(esc(now)).append("</p>")
        builder.append("</div></div>")
        builder.append("<div class=\"hero-meta\">")
        builder.append("<div class=\"stat\"><b>").append(endpoints.size).append("</b><span>接口</span></div>")
        builder.append("<div class=\"stat\"><b>").append(endpoints.map { it.controllerClass }.distinct().size)
            .append("</b><span>控制器</span></div>")
        builder.append("<div class=\"stat\"><b>").append(esc(env.name)).append("</b><span>环境</span></div>")
        builder.append("</div></div></header>")

        builder.append("<div class=\"shell\"><aside class=\"toc\"><div class=\"toc-title\">目录</div>")
        endpoints.groupBy { it.controllerClass }.entries.forEachIndexed { index, entry ->
            val controller = entry.value.firstOrNull()?.controller ?: entry.key
            builder.append("<a href=\"#controller-").append(index).append("\">")
                .append(esc(controller)).append("<i>").append(entry.value.size).append("</i></a>")
        }
        builder.append("</aside><main class=\"content\">")

        endpoints.groupBy { it.controllerClass }.entries.forEachIndexed { index, entry ->
            val items = entry.value
            val controller = items.firstOrNull()?.controller ?: entry.key
            builder.append("<section class=\"controller\" id=\"controller-").append(index).append("\">")
            builder.append("<div class=\"controller-head\"><h2>").append(esc(controller)).append("</h2>")
            builder.append("<span class=\"count\">").append(items.size).append(" 个接口</span>")
            builder.append("<span class=\"classname\">").append(esc(entry.key)).append("</span></div>")

            items.forEach { endpoint ->
                builder.append("<article class=\"endpoint\">")
                builder.append("<div class=\"ep-head\"><span class=\"method ").append(methodClass(endpoint.httpMethod))
                    .append("\">").append(esc(endpoint.httpMethod)).append("</span>")
                builder.append("<code class=\"path\">").append(esc(endpoint.path)).append("</code>")
                if (endpoint.deprecated) builder.append("<span class=\"deprecated\">已废弃</span>")
                builder.append("</div>")
                if (endpoint.summary.isNotBlank()) {
                    builder.append("<p class=\"summary\">").append(esc(endpoint.summary)).append("</p>")
                }
                if (endpoint.description.isNotBlank() && endpoint.description != endpoint.summary) {
                    builder.append("<p class=\"desc\">").append(esc(endpoint.description)).append("</p>")
                }
                builder.append("<div class=\"meta\"><span>方法 <b>").append(esc(endpoint.methodName)).append("</b></span>")
                builder.append("<span>返回 <b>").append(esc(endpoint.returnType)).append("</b></span>")
                builder.append("<span>Content-Type <b>").append(esc(endpoint.contentType.ifBlank { "application/json" }))
                    .append("</b></span></div>")

                val paramGroups = endpoint.params.filter { it.location != "body" }.groupBy { it.location }
                if (paramGroups.isNotEmpty()) {
                    builder.append("<h3>请求参数</h3>")
                    paramGroups.forEach { (location, params) ->
                        builder.append("<div class=\"param-block\"><div class=\"param-title\">")
                            .append(esc(locationName(location)))
                            .append("<span>").append(params.size).append("</span></div>")
                        builder.append("<table><thead><tr><th>名称</th><th>类型</th><th>必填</th><th>说明</th><th>示例</th></tr></thead><tbody>")
                        params.forEach { param ->
                            builder.append("<tr><td><code>").append(esc(param.name)).append("</code></td>")
                            builder.append("<td><span class=\"type\">").append(esc(param.type)).append("</span></td>")
                            builder.append("<td>").append(if (param.required) "<span class=\"tag req\">必填</span>" else "<span class=\"tag\">可选</span>").append("</td>")
                            builder.append("<td class=\"comment\">").append(esc(param.comment)).append("</td>")
                            builder.append("<td><code class=\"sample\">").append(esc(param.defaultValue.ifBlank { param.sample })).append("</code></td></tr>")
                        }
                        builder.append("</tbody></table></div>")
                    }
                }

                if (endpoint.bodyJson.isNotBlank()) {
                    builder.append("<h3>请求体</h3><pre class=\"code\">")
                        .append(esc(endpoint.bodyJsonAnnotated.ifBlank { endpoint.bodyJson }))
                        .append("</pre>")
                }

                builder.append("<h3>cURL</h3><pre class=\"code curl\">")
                    .append(esc(curl(endpoint, env.baseUrl))).append("</pre>")
                builder.append("</article>")
            }
            builder.append("</section>")
        }

        builder.append("</main></div><footer>Generated by <b>passionApi</b> · ")
            .append(esc(now)).append(" · Base URL <code>").append(esc(env.baseUrl)).append("</code></footer>")
        builder.append("</body></html>")
        return builder.toString()
    }

    // -------------------------------------------------------------------- OpenAPI

    private fun openapi(
        projectName: String,
        endpoints: List<ApiEndpoint>,
        settings: PassionApiSettings
    ): String {
        val env = settings.activeEnv()
        val root = JsonObject()
        root.addProperty("openapi", "3.0.3")
        root.add("info", JsonObject().apply {
            addProperty("title", "$projectName API")
            addProperty("version", "1.0.0")
            addProperty("description", "Generated by passionApi")
        })
        root.add("servers", JsonArray().apply {
            add(JsonObject().apply { addProperty("url", env.baseUrl) })
        })

        val tags = endpoints.map { it.tags.firstOrNull() ?: it.controller }.distinct()
        if (tags.isNotEmpty()) {
            root.add("tags", JsonArray().apply {
                tags.forEach { tag -> add(JsonObject().apply { addProperty("name", tag) }) }
            })
        }

        val paths = JsonObject()
        endpoints.forEach { endpoint ->
            val pathItem = paths.getAsJsonObject(endpoint.path)
                ?: JsonObject().also { paths.add(endpoint.path, it) }
            pathItem.add(endpoint.httpMethod.lowercase(), operation(endpoint))
        }
        root.add("paths", paths)
        return gson.toJson(root)
    }

    private fun operation(endpoint: ApiEndpoint): JsonObject = JsonObject().apply {
        addProperty("summary", endpoint.summary.ifBlank { endpoint.methodName })
        if (endpoint.description.isNotBlank() && endpoint.description != endpoint.summary) {
            addProperty("description", endpoint.description)
        }
        addProperty("operationId", "${endpoint.controller}.${endpoint.methodName}")
        endpoint.tags.firstOrNull()?.let { tag ->
            add("tags", JsonArray().apply { add(tag) })
        }

        val params = JsonArray()
        endpoint.params.filter { it.location != "body" }.forEach { param ->
            val location = when (param.location) {
                "path" -> "path"
                "header" -> "header"
                else -> "query"
            }
            params.add(JsonObject().apply {
                addProperty("name", param.name)
                addProperty("in", location)
                addProperty("required", location == "path" || param.required)
                if (param.comment.isNotBlank()) addProperty("description", param.comment)
                add("schema", JsonObject().apply {
                    addProperty("type", schemaType(param.type))
                    val example = param.defaultValue.ifBlank { param.sample }
                    if (example.isNotBlank()) addProperty("example", example)
                })
            })
        }
        if (params.size() > 0) add("parameters", params)

        if (endpoint.bodyJson.isNotBlank()) {
            val example = runCatching { JsonParser.parseString(endpoint.bodyJson) }.getOrNull()
            add("requestBody", JsonObject().apply {
                addProperty("required", true)
                add("content", JsonObject().apply {
                    add(endpoint.contentType.ifBlank { "application/json" }, JsonObject().apply {
                        add("schema", JsonObject().apply { addProperty("type", "object") })
                        if (example != null) add("example", example)
                    })
                })
            })
        }

        add("responses", JsonObject().apply {
            add("200", JsonObject().apply { addProperty("description", "OK") })
        })
        if (endpoint.deprecated) addProperty("deprecated", true)
    }

    // -------------------------------------------------------------------- helpers

    private fun curl(endpoint: ApiEndpoint, baseUrl: String): String {
        val url = joinUrl(baseUrl, endpoint.path)
        val lines = mutableListOf("curl -X ${endpoint.httpMethod} '$url'")
        val contentType = endpoint.contentType.ifBlank { "application/json" }
        val hasBody = endpoint.bodyJson.isNotBlank() || endpoint.params.any { it.location == "form" }
        if (hasBody) lines += "-H 'Content-Type: $contentType'"
        endpoint.params.filter { it.location == "header" }.forEach { param ->
            val value = param.defaultValue.ifBlank { param.sample }
            if (param.name.isNotBlank() && value.isNotBlank()) {
                lines += "-H '${param.name}: ${value.replace("'", "'\\''")}'"
            }
        }
        val body = when {
            endpoint.bodyJson.isNotBlank() -> endpoint.bodyJson
            endpoint.params.any { it.location == "form" } -> formBody(endpoint)
            else -> ""
        }
        if (body.isNotBlank()) {
            lines += "--data-raw '${body.replace("'", "'\\''")}'"
        }
        return lines.joinToString(" \\\n  ")
    }

    private fun formBody(endpoint: ApiEndpoint): String =
        endpoint.params.filter { it.location == "form" }.joinToString("&") { param ->
            val value = param.defaultValue.ifBlank { param.sample }
            "${URLEncoder.encode(param.name, StandardCharsets.UTF_8.name())}=" +
                URLEncoder.encode(value, StandardCharsets.UTF_8.name())
        }

    private fun joinUrl(baseUrl: String, path: String): String {
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        if (baseUrl.isBlank()) return path
        return baseUrl.trimEnd('/') + if (path.startsWith("/")) path else "/$path"
    }

    private fun locationName(location: String): String = when (location) {
        "path" -> "路径参数"
        "query" -> "查询参数"
        "header" -> "请求头"
        "form" -> "表单字段"
        "file" -> "文件"
        "body" -> "请求体"
        else -> location
    }

    private fun methodClass(method: String): String = when (method.uppercase()) {
        "GET" -> "get"
        "POST" -> "post"
        "PUT" -> "put"
        "DELETE" -> "delete"
        "PATCH" -> "patch"
        else -> "other"
    }

    private fun schemaType(type: String): String {
        val normalized = type.substringBefore('<').trim()
        return when {
            normalized.contains("List") || normalized.contains("Set") || normalized.endsWith("[]") -> "array"
            normalized in setOf("int", "Integer", "long", "Long", "short", "Short", "BigInteger") -> "integer"
            normalized in setOf("float", "Float", "double", "Double", "BigDecimal") -> "number"
            normalized in setOf("boolean", "Boolean") -> "boolean"
            normalized == "String" || normalized == "char" || normalized == "Character" -> "string"
            else -> "object"
        }
    }

    private fun escapeMd(text: String): String =
        text.replace("|", "\\|").replace("\n", " ").trim()

    private fun esc(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private val DOC_CSS = """
        :root{--bg:#f6f8fc;--card:#ffffff;--line:#e6ecf5;--text:#0f172a;--muted:#64748b;--accent:#0d9488;--accent2:#0284c7;--mono:"JetBrains Mono","Cascadia Mono",Consolas,monospace;--sans:"Inter","PingFang SC","Microsoft YaHei UI",system-ui,sans-serif;}
        *{box-sizing:border-box}
        body{margin:0;background:var(--bg);color:var(--text);font-family:var(--sans);font-size:14px;line-height:1.65}
        .hero{background:radial-gradient(900px 300px at 12% -40%,rgba(13,148,136,.35),transparent 70%),radial-gradient(900px 400px at 95% -60%,rgba(2,132,199,.30),transparent 70%),#0b1220;color:#e8f1f8;padding:44px 0 38px}
        .hero-inner{max-width:1180px;margin:0 auto;padding:0 32px;display:flex;align-items:flex-end;justify-content:space-between;gap:32px;flex-wrap:wrap}
        .brand{display:flex;gap:18px;align-items:center}
        .mark{width:56px;height:56px;border-radius:16px;background:linear-gradient(135deg,#2ee6c5,#38bdf8);display:flex;align-items:center;justify-content:center;font-weight:800;color:#07211f;letter-spacing:.5px;box-shadow:0 12px 30px rgba(46,230,197,.25)}
        .eyebrow{font-size:11px;letter-spacing:.16em;color:#7dd3fc;font-weight:700}
        h1{font-size:30px;line-height:1.2;margin:6px 0 4px;font-weight:700}
        h1 span{color:#8aa4bb;font-weight:500;font-size:20px}
        .sub{color:#9fb4c6;margin:0;font-size:13px}
        .hero-meta{display:flex;gap:10px}
        .stat{background:rgba(255,255,255,.06);border:1px solid rgba(255,255,255,.1);border-radius:12px;padding:10px 16px;min-width:84px;text-align:center}
        .stat b{display:block;font-size:18px;color:#2ee6c5}
        .stat span{font-size:11px;color:#93a9bc}
        .shell{max-width:1180px;margin:0 auto;padding:28px 32px 56px;display:grid;grid-template-columns:210px 1fr;gap:32px}
        .toc{position:sticky;top:24px;align-self:start;font-size:12px}
        .toc-title{font-weight:700;color:var(--muted);letter-spacing:.08em;text-transform:uppercase;font-size:10px;margin-bottom:10px}
        .toc a{display:flex;justify-content:space-between;gap:8px;padding:7px 10px;border-radius:8px;color:var(--text);text-decoration:none;border-left:2px solid transparent}
        .toc a:hover{background:#eef3fb;border-left-color:var(--accent)}
        .toc i{font-style:normal;color:var(--muted);font-size:11px}
        .content{min-width:0;display:flex;flex-direction:column;gap:34px}
        .controller-head{display:flex;align-items:baseline;gap:12px;flex-wrap:wrap;margin-bottom:14px}
        .controller-head h2{font-size:20px;margin:0}
        .count{font-size:11px;color:var(--accent);background:#e6fffa;border:1px solid #bdf3ea;border-radius:999px;padding:2px 9px;font-weight:600}
        .classname{font-family:var(--mono);font-size:11px;color:var(--muted)}
        .endpoint{background:var(--card);border:1px solid var(--line);border-radius:16px;padding:20px 22px;margin-bottom:14px;box-shadow:0 1px 2px rgba(15,23,42,.03)}
        .ep-head{display:flex;align-items:center;gap:10px;flex-wrap:wrap}
        .method{font-size:10px;font-weight:800;letter-spacing:.06em;padding:5px 9px;border-radius:7px;font-family:var(--mono)}
        .get{color:#047857;background:#d9fbe8}.post{color:#0369a1;background:#e0f2fe}.put{color:#b45309;background:#fef3c7}.delete{color:#b91c1c;background:#fee2e2}.patch{color:#c2410c;background:#ffedd5}.other{color:#475569;background:#eef2f7}
        .path{font-family:var(--mono);font-size:14px;font-weight:600;word-break:break-all}
        .deprecated{font-size:10px;color:#b91c1c;background:#fee2e2;padding:2px 7px;border-radius:6px}
        .summary{margin:10px 0 2px;font-size:15px;font-weight:600}
        .desc{color:var(--muted);margin:4px 0 0}
        .meta{display:flex;flex-wrap:wrap;gap:18px;color:var(--muted);font-size:12px;margin-top:10px;padding-top:10px;border-top:1px dashed var(--line)}
        .meta b{color:var(--text);font-weight:600}
        h3{font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:var(--muted);margin:20px 0 8px}
        table{width:100%;border-collapse:collapse;font-size:12.5px}
        th{text-align:left;color:var(--muted);font-weight:600;background:#f9fbfe;padding:8px 10px;border-bottom:1px solid var(--line)}
        td{padding:8px 10px;border-bottom:1px solid #f0f4fa;vertical-align:top}
        td code{font-family:var(--mono);font-size:11.5px;color:#0f172a}
        .type{font-family:var(--mono);font-size:11px;color:#0369a1;background:#eff8ff;padding:2px 6px;border-radius:5px}
        .tag{font-size:10px;padding:1px 6px;border-radius:5px;background:#f1f5f9;color:#64748b}
        .tag.req{background:#fff1f2;color:#be123c}
        .comment{color:var(--muted)}
        .sample{color:#0f766e;background:#ecfdf5;padding:2px 6px;border-radius:5px}
        .param-block{margin-bottom:12px}
        .param-title{font-size:12px;font-weight:600;margin-bottom:6px}
        .param-title span{font-size:10px;color:var(--muted);margin-left:6px}
        pre.code{background:#0b1220;color:#d7e3f0;border-radius:12px;padding:16px;overflow:auto;font-family:var(--mono);font-size:12px;line-height:1.6;white-space:pre-wrap;word-break:break-word}
        pre.curl{background:#0f172a}
        footer{max-width:1180px;margin:0 auto;padding:0 32px 40px;color:var(--muted);font-size:12px}
        footer code{font-family:var(--mono)}
        @media(max-width:860px){.shell{grid-template-columns:1fr;padding:20px}.toc{position:static}.hero{padding:32px 0}.hero-inner,footer{padding:0 20px}h1{font-size:24px}}
    """.trimIndent()
}
