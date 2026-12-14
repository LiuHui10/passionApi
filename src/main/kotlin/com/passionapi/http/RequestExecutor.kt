package com.passionapi.http

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.passionapi.model.HeaderLine
import com.passionapi.model.RequestSpec
import com.passionapi.model.ResponseData
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.time.Duration
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

object RequestExecutor {

    private val prettyGson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
    private const val MAX_BODY = 4 * 1024 * 1024

    fun execute(spec: RequestSpec): ResponseData {
        val started = System.nanoTime()
        val result = ResponseData(url = spec.url)
        try {
            val uri = URI.create(spec.url)
            val client = buildClient(spec)
            val builder = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofMillis(spec.timeoutMs.coerceIn(1_000L, 300_000L)))

            var hasContentType = false
            spec.headers.forEach { header ->
                if (header.name.isBlank()) return@forEach
                if (header.name.equals("Content-Type", ignoreCase = true)) hasContentType = true
                try {
                    builder.header(header.name.trim(), header.value)
                } catch (_: IllegalArgumentException) {
                    // 部分受限请求头（Host / Content-Length 等）由 JDK 自行管理，忽略即可。
                }
            }
            if (!hasContentType && spec.body != null && spec.contentType.isNotBlank()) {
                builder.header("Content-Type", spec.contentType)
            }

            val method = spec.method.uppercase().ifBlank { "GET" }
            val publisher = if (spec.body != null && method != "GET" && method != "HEAD") {
                HttpRequest.BodyPublishers.ofString(spec.body, StandardCharsets.UTF_8)
            } else {
                HttpRequest.BodyPublishers.noBody()
            }
            builder.method(method, publisher)

            val response = client.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray())
            val bytes = response.body() ?: ByteArray(0)
            val contentType = response.headers().firstValue("content-type").orElse("")

            result.ok = response.statusCode() in 200..399
            result.status = response.statusCode()
            result.statusText = reason(response.statusCode())
            result.durationMs = (System.nanoTime() - started) / 1_000_000
            result.sizeBytes = bytes.size.toLong()
            result.contentType = contentType

            response.headers().map().forEach { (name, values) ->
                values.forEach { value -> result.headers.add(HeaderLine(name, value)) }
            }

            val charset = resolveCharset(contentType)
            val fullText = try {
                String(bytes, charset)
            } catch (_: Exception) {
                String(bytes, StandardCharsets.UTF_8)
            }
            result.body = if (bytes.size > MAX_BODY) {
                String(bytes.copyOfRange(0, MAX_BODY), charset) +
                    "\n\n… 响应内容过大，已截断显示（共 ${bytes.size} 字节）"
            } else {
                pretty(fullText, contentType)
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            result.ok = false
            result.error = "请求被中断"
            result.durationMs = (System.nanoTime() - started) / 1_000_000
        } catch (e: Exception) {
            result.ok = false
            result.error = e.message ?: e.javaClass.simpleName
            result.durationMs = (System.nanoTime() - started) / 1_000_000
        }
        return result
    }

    private fun buildClient(spec: RequestSpec): HttpClient {
        val builder = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
        if (spec.insecureTls) {
            builder.sslContext(trustAllContext())
        }
        return builder.build()
    }

    private fun trustAllContext(): SSLContext {
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val context = SSLContext.getInstance("TLS")
        context.init(null, arrayOf(trustAll), SecureRandom())
        return context
    }

    private fun resolveCharset(contentType: String): Charset {
        val raw = contentType.substringAfter("charset=", "").substringBefore(';').trim().trim('"')
        if (raw.isBlank()) return StandardCharsets.UTF_8
        return try {
            Charset.forName(raw)
        } catch (_: Exception) {
            StandardCharsets.UTF_8
        }
    }

    private fun pretty(text: String, contentType: String): String {
        val trimmed = text.trim()
        val looksJson = contentType.contains("json", ignoreCase = true) ||
            trimmed.startsWith("{") || trimmed.startsWith("[")
        if (!looksJson || trimmed.isEmpty()) return text
        return try {
            prettyGson.toJson(JsonParser.parseString(trimmed))
        } catch (_: Exception) {
            text
        }
    }

    private fun reason(code: Int): String = when (code) {
        200 -> "OK"
        201 -> "Created"
        202 -> "Accepted"
        204 -> "No Content"
        301 -> "Moved Permanently"
        302 -> "Found"
        304 -> "Not Modified"
        307 -> "Temporary Redirect"
        308 -> "Permanent Redirect"
        400 -> "Bad Request"
        401 -> "Unauthorized"
        403 -> "Forbidden"
        404 -> "Not Found"
        405 -> "Method Not Allowed"
        408 -> "Request Timeout"
        409 -> "Conflict"
        415 -> "Unsupported Media Type"
        422 -> "Unprocessable Entity"
        429 -> "Too Many Requests"
        500 -> "Internal Server Error"
        501 -> "Not Implemented"
        502 -> "Bad Gateway"
        503 -> "Service Unavailable"
        504 -> "Gateway Timeout"
        else -> ""
    }
}
