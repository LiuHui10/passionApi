package com.passionapi.params

import com.intellij.openapi.project.Project
import com.intellij.psi.PsiAnnotation
import com.intellij.psi.PsiClassType
import com.intellij.psi.PsiMethod
import com.intellij.psi.PsiParameter
import com.intellij.psi.PsiType
import com.passionapi.model.ApiParam
import com.passionapi.model.BodySample
import com.passionapi.scan.Ann
import com.passionapi.scan.DocInfo
import com.passionapi.scan.DocParser

class ResolvedParams(
    val params: MutableList<ApiParam> = mutableListOf(),
    val body: BodySample? = null,
    val contentType: String = ""
)

/**
 * 把 Java 方法签名翻译成一组可编辑的请求参数。
 */
class ParamResolver(private val project: Project, private val json: JsonSampleBuilder) {

    private val ignoredTypes = setOf(
        "javax.servlet.http.HttpServletRequest", "javax.servlet.http.HttpServletResponse",
        "jakarta.servlet.http.HttpServletRequest", "jakarta.servlet.http.HttpServletResponse",
        "javax.servlet.ServletRequest", "javax.servlet.ServletResponse",
        "jakarta.servlet.ServletRequest", "jakarta.servlet.ServletResponse",
        "javax.servlet.http.HttpSession", "jakarta.servlet.http.HttpSession",
        "javax.servlet.http.HttpServletMapping",
        "org.springframework.validation.BindingResult",
        "org.springframework.validation.Errors",
        "org.springframework.ui.Model", "org.springframework.ui.ModelMap",
        "org.springframework.web.context.request.WebRequest",
        "org.springframework.web.context.request.NativeWebRequest",
        "org.springframework.web.servlet.mvc.support.RedirectAttributes",
        "org.springframework.web.bind.support.SessionStatus",
        "org.springframework.security.core.Authentication",
        "java.security.Principal",
        "java.io.InputStream", "java.io.OutputStream", "java.io.Reader", "java.io.Writer"
    )

    private val fileTypes = setOf(
        "org.springframework.web.multipart.MultipartFile",
        "java.io.File",
        "org.springframework.core.io.Resource"
    )

    fun resolve(method: PsiMethod, verbs: List<String>, mapping: PsiAnnotation?): ResolvedParams {
        val doc = DocParser.parse(method.docComment)
        val out = mutableListOf<ApiParam>()
        var body: BodySample? = null
        var formMode = false
        val writeVerb = verbs.any { it == "POST" || it == "PUT" || it == "PATCH" }

        for (parameter in method.parameterList.parameters) {
            val type = parameter.type
            if (ignored(type)) continue

            val anns = Ann.annotations(parameter)
            fun find(vararg names: String): PsiAnnotation? =
                anns.firstOrNull { Ann.shortName(it) in names }

            val pathAnn = find("PathVariable")
            val bodyAnn = find("RequestBody")
            val headerAnn = find("RequestHeader")
            val cookieAnn = find("CookieValue")
            val partAnn = find("RequestPart")
            val modelAnn = find("ModelAttribute")
            val queryAnn = find("RequestParam")
            val attributeAnn = find("RequestAttribute", "SessionAttribute")

            val comment = commentOf(parameter, doc, pathAnn, queryAnn, bodyAnn, headerAnn, partAnn)

            when {
                attributeAnn != null -> continue

                pathAnn != null -> {
                    out += ApiParam(
                        name = nameOf(parameter, pathAnn),
                        location = "path",
                        type = type.presentableText,
                        required = true,
                        comment = comment,
                        defaultValue = defaultOf(pathAnn),
                        sample = json.paramSample(type)
                    )
                }

                bodyAnn != null -> {
                    val sample = json.sample(type)
                    body = sample
                    out += ApiParam(
                        name = nameOf(parameter, bodyAnn),
                        location = "body",
                        type = type.presentableText,
                        required = Ann.boolValue(bodyAnn, "required", true),
                        comment = comment.ifBlank { sample.className },
                        defaultValue = "",
                        sample = ""
                    )
                }

                headerAnn != null -> {
                    val headerName = nameOf(parameter, headerAnn)
                    val default = defaultOf(headerAnn)
                    out += ApiParam(
                        name = headerName,
                        location = "header",
                        type = type.presentableText,
                        required = Ann.boolValue(headerAnn, "required", true),
                        comment = comment,
                        defaultValue = default,
                        sample = default
                    )
                }

                cookieAnn != null -> {
                    val cookieName = nameOf(parameter, cookieAnn)
                    out += ApiParam(
                        name = "Cookie",
                        location = "header",
                        type = "Cookie",
                        required = Ann.boolValue(cookieAnn, "required", true),
                        comment = if (comment.isBlank()) "Cookie: $cookieName=..." else comment,
                        defaultValue = "$cookieName=",
                        sample = "$cookieName="
                    )
                }

                partAnn != null || isFile(type) -> {
                    out += ApiParam(
                        name = nameOf(parameter, partAnn),
                        location = "file",
                        type = type.presentableText,
                        required = Ann.boolValue(partAnn, "required", true),
                        comment = comment,
                        defaultValue = "",
                        sample = ""
                    )
                }

                queryAnn != null -> {
                    if (isMap(type)) continue
                    val default = defaultOf(queryAnn)
                    out += ApiParam(
                        name = nameOf(parameter, queryAnn),
                        location = "query",
                        type = type.presentableText,
                        required = Ann.boolValue(queryAnn, "required", true),
                        comment = comment,
                        defaultValue = default,
                        sample = default.ifBlank { json.paramSample(type) }
                    )
                }

                isPageable(type) -> {
                    out += ApiParam("page", "query", "Integer", false, "页码，从 0 开始", "0", "0")
                    out += ApiParam("size", "query", "Integer", false, "每页数量", "10", "10")
                    out += ApiParam("sort", "query", "String", false, "排序，如 id,desc", "", "")
                }

                else -> {
                    val cls = (type as? PsiClassType)?.resolve()
                    val fields = cls?.let { json.fieldsForExpansion(it) } ?: emptyList()
                    if (fields.isNotEmpty()) {
                        val location = if (modelAnn != null && writeVerb) "form" else "query"
                        if (location == "form") formMode = true
                        fields.forEach { field ->
                            out += ApiParam(
                                name = field.name,
                                location = location,
                                type = field.typeText,
                                required = field.required,
                                comment = field.comment,
                                defaultValue = "",
                                sample = field.sample
                            )
                        }
                    } else if (!isSimple(type)) {
                        val sample = json.sample(type)
                        body = sample
                        out += ApiParam(
                            name = parameter.name,
                            location = "body",
                            type = type.presentableText,
                            required = true,
                            comment = comment.ifBlank { sample.className },
                            defaultValue = "",
                            sample = ""
                        )
                    } else {
                        out += ApiParam(
                            name = parameter.name,
                            location = "query",
                            type = type.presentableText,
                            required = true,
                            comment = comment,
                            defaultValue = "",
                            sample = json.paramSample(type)
                        )
                    }
                }
            }
        }

        val declaredConsumes = Ann.stringsValue(mapping, "consumes")
        val declared = declaredConsumes.firstOrNull { it.isNotBlank() }
        val contentType = when {
            formMode -> "application/x-www-form-urlencoded"
            declared != null && declared.contains("form") -> "application/x-www-form-urlencoded"
            declared != null && declared.contains("multipart") -> "multipart/form-data"
            body != null -> "application/json"
            else -> "application/json"
        }

        return ResolvedParams(out, body, contentType)
    }

    fun resolveJaxRs(method: PsiMethod, verb: String): ResolvedParams {
        val doc = DocParser.parse(method.docComment)
        val out = mutableListOf<ApiParam>()
        var body: BodySample? = null
        var formMode = false

        for (parameter in method.parameterList.parameters) {
            val type = parameter.type
            if (ignored(type)) continue
            val anns = Ann.annotations(parameter)
            fun find(vararg names: String): PsiAnnotation? =
                anns.firstOrNull { Ann.shortName(it) in names }

            val pathAnn = find("PathParam")
            val queryAnn = find("QueryParam")
            val headerAnn = find("HeaderParam")
            val formAnn = find("FormParam")
            val beanAnn = find("BeanParam", "Context")
            val comment = commentOf(parameter, doc, pathAnn, queryAnn, headerAnn)

            when {
                beanAnn != null -> continue
                pathAnn != null -> out += ApiParam(
                    name = nameOf(parameter, pathAnn),
                    location = "path",
                    type = type.presentableText,
                    required = true,
                    comment = comment,
                    defaultValue = "",
                    sample = json.paramSample(type)
                )

                queryAnn != null -> out += ApiParam(
                    name = nameOf(parameter, queryAnn),
                    location = "query",
                    type = type.presentableText,
                    required = false,
                    comment = comment,
                    defaultValue = defaultOf(queryAnn),
                    sample = defaultOf(queryAnn).ifBlank { json.paramSample(type) }
                )

                headerAnn != null -> out += ApiParam(
                    name = nameOf(parameter, headerAnn),
                    location = "header",
                    type = type.presentableText,
                    required = false,
                    comment = comment,
                    defaultValue = defaultOf(headerAnn),
                    sample = defaultOf(headerAnn)
                )

                formAnn != null -> {
                    formMode = true
                    out += ApiParam(
                        name = nameOf(parameter, formAnn),
                        location = "form",
                        type = type.presentableText,
                        required = true,
                        comment = comment,
                        defaultValue = "",
                        sample = json.paramSample(type)
                    )
                }

                else -> {
                    if (!isSimple(type)) {
                        val sample = json.sample(type)
                        body = sample
                    } else {
                        out += ApiParam(parameter.name, "query", type.presentableText, true, comment, "", json.paramSample(type))
                    }
                }
            }
        }

        val contentType = if (formMode) "application/x-www-form-urlencoded" else "application/json"
        return ResolvedParams(out, body, contentType)
    }

    private fun commentOf(parameter: PsiParameter, doc: DocInfo, vararg annotations: PsiAnnotation?): String {
        val fromDoc = doc.params[parameter.name]
        if (!fromDoc.isNullOrBlank()) return fromDoc
        annotations.filterNotNull().forEach { annotation ->
            val text = Ann.stringValue(annotation, "description", "value", "title", "notes")
            if (!text.isNullOrBlank()) return text
        }
        return ""
    }

    private fun nameOf(parameter: PsiParameter, annotation: PsiAnnotation?): String {
        val explicit = Ann.stringValue(annotation, "value", "name")
        return explicit?.takeIf { it.isNotBlank() } ?: parameter.name
    }

    private fun defaultOf(annotation: PsiAnnotation?): String {
        val value = Ann.stringValue(annotation, "defaultValue") ?: return ""
        if (value.isBlank()) return ""
        if (value.startsWith("\n\t")) return ""
        if (value.contains('\uE000')) return ""
        return value
    }

    private fun ignored(type: PsiType): Boolean {
        val qualified = (type as? PsiClassType)?.resolve()?.qualifiedName
            ?: (type as? PsiClassType)?.canonicalText?.substringBefore('<')
        if (qualified != null && qualified in ignoredTypes) return true
        val text = type.presentableText
        return text.contains("HttpServletRequest") || text.contains("HttpServletResponse") ||
            text.contains("BindingResult") || text.contains("MultipartHttpServletRequest")
    }

    private fun isFile(type: PsiType): Boolean {
        val qualified = (type as? PsiClassType)?.resolve()?.qualifiedName
            ?: (type as? PsiClassType)?.canonicalText?.substringBefore('<')
        return qualified != null && qualified in fileTypes
    }

    private fun isPageable(type: PsiType): Boolean {
        val qualified = (type as? PsiClassType)?.resolve()?.qualifiedName
            ?: (type as? PsiClassType)?.canonicalText?.substringBefore('<')
        return qualified == "org.springframework.data.domain.Pageable"
    }

    private fun isMap(type: PsiType): Boolean {
        val qualified = (type as? PsiClassType)?.resolve()?.qualifiedName ?: return false
        return qualified == "java.util.Map" || qualified == "java.util.HashMap" ||
            qualified == "org.springframework.util.MultiValueMap"
    }

    private fun isSimple(type: PsiType): Boolean {
        if (type is com.intellij.psi.PsiPrimitiveType) return true
        if (type is com.intellij.psi.PsiArrayType) return true
        val qualified = (type as? PsiClassType)?.resolve()?.qualifiedName
            ?: (type as? PsiClassType)?.canonicalText?.substringBefore('<')
            ?: return false
        return qualified.startsWith("java.lang.") ||
            qualified.startsWith("java.math.") ||
            qualified.startsWith("java.time.") ||
            qualified == "java.util.UUID" ||
            qualified == "java.util.Date" ||
            qualified == "java.sql.Date" ||
            qualified == "java.sql.Timestamp"
    }
}
