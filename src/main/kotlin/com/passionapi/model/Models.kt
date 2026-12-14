package com.passionapi.model

/**
 * 单个请求参数：路径变量、Query、Header、表单字段或文件。
 * 用可变 class 是为了直接交给 Gson 序列化给前端。
 */
class ApiParam(
    var name: String = "",
    var location: String = "query",
    var type: String = "String",
    var required: Boolean = true,
    var comment: String = "",
    var defaultValue: String = "",
    var sample: String = "",
    var enabled: Boolean = true
)

/** 扫描出来的一个接口。 */
class ApiEndpoint(
    var id: String = "",
    var module: String = "",
    var controller: String = "",
    var controllerClass: String = "",
    var controllerPath: String = "",
    var methodName: String = "",
    var httpMethod: String = "GET",
    var path: String = "",
    var summary: String = "",
    var description: String = "",
    var params: MutableList<ApiParam> = mutableListOf(),
    var bodyClass: String = "",
    var bodyJson: String = "",
    var bodyJsonAnnotated: String = "",
    var contentType: String = "",
    var returnType: String = "",
    var deprecated: Boolean = false,
    var filePath: String = "",
    var line: Int = 0,
    var offset: Int = 0,
    var tags: MutableList<String> = mutableListOf()
)

/** JSON Body 示例：纯净版 + 带注释版。 */
class BodySample(
    var plain: String = "",
    var annotated: String = "",
    var className: String = "",
    var contentType: String = "application/json"
)

/** 一组请求头。 */
class HeaderLine(
    var name: String = "",
    var value: String = ""
)

/** 一次请求的输入。 */
class RequestSpec(
    var method: String = "GET",
    var url: String = "",
    var headers: MutableList<HeaderLine> = mutableListOf(),
    var body: String? = null,
    var contentType: String = "",
    var timeoutMs: Long = 30_000,
    var insecureTls: Boolean = false
)

/** 一次请求的结果。 */
class ResponseData(
    var ok: Boolean = false,
    var status: Int = 0,
    var statusText: String = "",
    var durationMs: Long = 0,
    var sizeBytes: Long = 0,
    var contentType: String = "",
    var headers: MutableList<HeaderLine> = mutableListOf(),
    var body: String = "",
    var error: String = "",
    var cancelled: Boolean = false,
    var url: String = ""
)
