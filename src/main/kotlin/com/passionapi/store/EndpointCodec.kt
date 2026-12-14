package com.passionapi.store

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.passionapi.model.ApiEndpoint
import com.passionapi.model.ApiParam

/** `ApiEndpoint` 与 `apis.json` 之间的稳定格式转换。 */
object EndpointCodec {

    fun toJson(endpoint: ApiEndpoint): JsonObject = JsonObject().apply {
        addProperty("id", endpoint.id)
        addProperty("module", endpoint.module)
        addProperty("controller", endpoint.controller)
        addProperty("controllerClass", endpoint.controllerClass)
        addProperty("controllerPath", endpoint.controllerPath)
        addProperty("methodName", endpoint.methodName)
        addProperty("httpMethod", endpoint.httpMethod)
        addProperty("path", endpoint.path)
        addProperty("summary", endpoint.summary)
        addProperty("description", endpoint.description)
        add("params", JsonArray().apply {
            endpoint.params.forEach { add(paramToJson(it)) }
        })
        addProperty("bodyClass", endpoint.bodyClass)
        addProperty("bodyJson", endpoint.bodyJson)
        addProperty("bodyJsonAnnotated", endpoint.bodyJsonAnnotated)
        addProperty("contentType", endpoint.contentType)
        addProperty("returnType", endpoint.returnType)
        addProperty("deprecated", endpoint.deprecated)
        addProperty("filePath", endpoint.filePath)
        addProperty("line", endpoint.line)
        addProperty("offset", endpoint.offset)
        add("tags", JsonArray().apply {
            endpoint.tags.forEach { add(it) }
        })
    }

    fun fromJson(obj: JsonObject): ApiEndpoint = ApiEndpoint(
        id = obj.string("id"),
        module = obj.string("module"),
        controller = obj.string("controller"),
        controllerClass = obj.string("controllerClass"),
        controllerPath = obj.string("controllerPath"),
        methodName = obj.string("methodName"),
        httpMethod = obj.string("httpMethod", "GET").ifBlank { "GET" },
        path = obj.string("path"),
        summary = obj.string("summary"),
        description = obj.string("description"),
        params = obj.array("params").mapNotNull { item ->
            (item as? JsonObject)?.let { paramFromJson(it) }
        }.toMutableList(),
        bodyClass = obj.string("bodyClass"),
        bodyJson = obj.string("bodyJson"),
        bodyJsonAnnotated = obj.string("bodyJsonAnnotated"),
        contentType = obj.string("contentType"),
        returnType = obj.string("returnType", "void"),
        deprecated = obj.bool("deprecated"),
        filePath = obj.string("filePath"),
        line = obj.int("line"),
        offset = obj.int("offset"),
        tags = obj.array("tags").mapNotNull { if (it.isJsonPrimitive) it.asString else null }.toMutableList()
    )

    private fun paramToJson(param: ApiParam): JsonObject = JsonObject().apply {
        addProperty("name", param.name)
        addProperty("location", param.location)
        addProperty("type", param.type)
        addProperty("required", param.required)
        addProperty("comment", param.comment)
        addProperty("defaultValue", param.defaultValue)
        addProperty("sample", param.sample)
        addProperty("enabled", param.enabled)
    }

    private fun paramFromJson(obj: JsonObject): ApiParam = ApiParam(
        name = obj.string("name"),
        location = obj.string("location", "query").ifBlank { "query" },
        type = obj.string("type", "String").ifBlank { "String" },
        required = obj.bool("required", true),
        comment = obj.string("comment"),
        defaultValue = obj.string("defaultValue"),
        sample = obj.string("sample"),
        enabled = obj.bool("enabled", true)
    )

    private fun JsonObject.string(name: String, fallback: String = ""): String =
        get(name)?.takeIf { it.isJsonPrimitive }?.asString ?: fallback

    private fun JsonObject.bool(name: String, fallback: Boolean = false): Boolean =
        get(name)?.takeIf { it.isJsonPrimitive }?.asBoolean ?: fallback

    private fun JsonObject.int(name: String, fallback: Int = 0): Int =
        get(name)?.takeIf { it.isJsonPrimitive }?.asInt ?: fallback

    private fun JsonObject.array(name: String): JsonArray =
        getAsJsonArray(name) ?: JsonArray()
}
