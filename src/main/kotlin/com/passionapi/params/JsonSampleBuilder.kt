package com.passionapi.params

import com.google.gson.JsonPrimitive
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiArrayType
import com.intellij.psi.PsiClass
import com.intellij.psi.PsiClassType
import com.intellij.psi.PsiEnumConstant
import com.intellij.psi.PsiField
import com.intellij.psi.PsiModifier
import com.intellij.psi.PsiPrimitiveType
import com.intellij.psi.PsiType
import com.passionapi.model.BodySample
import com.passionapi.scan.Ann
import com.passionapi.scan.DocParser

class FieldInfo(
    val name: String,
    val typeText: String,
    val comment: String,
    val required: Boolean,
    val sample: String
)

private sealed class Node {
    class Prim(val value: String, val quoted: Boolean, val comment: String = "") : Node()
    class Obj(val fields: List<Pair<String, Node>>, val comment: String = "") : Node()
    class Arr(val item: Node?, val comment: String = "") : Node()
    class Raw(val text: String, val comment: String = "") : Node()
}

/**
 * 依据 DTO 结构生成 JSON 示例，同时保留字段注释。
 * 同一棵语法树渲染两遍：一遍纯 JSON（用于发送），一遍带 // 注释（用于展示和复制）。
 */
class JsonSampleBuilder(private val project: Project) {

    private val listTypes = setOf(
        "java.util.List", "java.util.Set", "java.util.Collection", "java.util.ArrayList",
        "java.util.LinkedList", "java.util.HashSet", "java.util.LinkedHashSet", "java.util.TreeSet",
        "java.lang.Iterable", "java.util.stream.Stream"
    )

    private val intTypes = setOf(
        "int", "long", "short", "byte", "java.lang.Integer", "java.lang.Long",
        "java.lang.Short", "java.lang.Byte", "java.math.BigInteger"
    )

    private val decimalTypes = setOf(
        "float", "double", "java.lang.Float", "java.lang.Double", "java.math.BigDecimal"
    )

    private val dateTimeTypes = setOf(
        "java.util.Date", "java.sql.Date", "java.sql.Timestamp",
        "java.time.LocalDateTime", "java.time.OffsetDateTime", "java.time.ZonedDateTime", "java.time.Instant"
    )

    fun sample(type: PsiType): BodySample {
        val root = nodeOf(type, 0, mutableSetOf(), "")
        return BodySample(
            plain = render(root, annotated = false),
            annotated = render(root, annotated = true),
            className = type.presentableText,
            contentType = "application/json"
        )
    }

    fun fieldsForExpansion(cls: PsiClass): List<FieldInfo> =
        collectFields(cls).mapNotNull { field ->
            if (!isSimple(field.type)) return@mapNotNull null
            FieldInfo(
                name = jsonName(field),
                typeText = field.type.presentableText,
                comment = fieldComment(field),
                required = isRequired(field),
                sample = paramSample(field.type)
            )
        }

    fun paramSample(type: PsiType): String {
        val cls = (type as? PsiClassType)?.resolve()
        val qualified = cls?.qualifiedName ?: (type as? PsiClassType)?.canonicalText?.substringBefore('<')
        return when {
            type is PsiPrimitiveType -> when (type.canonicalText) {
                "boolean" -> "true"
                "char" -> "a"
                else -> "1"
            }
            qualified == "java.lang.String" || qualified == "java.lang.CharSequence" -> "string"
            qualified in intTypes -> "1"
            qualified in decimalTypes -> "1.0"
            qualified == "java.lang.Boolean" -> "true"
            qualified == "java.util.UUID" -> "00000000-0000-0000-0000-000000000000"
            qualified == "java.time.LocalDate" || qualified == "java.sql.Date" -> "2026-11-27"
            qualified == "java.time.LocalTime" -> "09:30:00"
            qualified in dateTimeTypes -> "2026-11-27 09:30:00"
            cls?.isEnum == true -> firstEnumConstant(cls) ?: ""
            else -> ""
        }
    }

    private fun nodeOf(type: PsiType, depth: Int, seen: MutableSet<String>, comment: String): Node {
        if (type is PsiPrimitiveType) {
            return when (type.canonicalText) {
                "boolean" -> Node.Prim("false", false, comment)
                "char" -> Node.Prim("a", true, comment)
                else -> Node.Prim("0", false, comment)
            }
        }
        if (type is PsiArrayType) {
            return Node.Arr(nodeOf(type.componentType, depth + 1, seen, ""), comment)
        }

        val classType = type as? PsiClassType ?: return Node.Raw("{}", comment)
        val cls = classType.resolve()
        val qualified = cls?.qualifiedName ?: classType.canonicalText.substringBefore('<')

        when (qualified) {
            "java.lang.String", "java.lang.CharSequence" -> return Node.Prim("", true, comment)
            "java.lang.Object" -> return Node.Raw("{}", comment)
            "java.lang.Boolean", "boolean" -> return Node.Prim("false", false, comment)
            "java.lang.Character", "char" -> return Node.Prim("a", true, comment)
            "java.util.UUID" -> return Node.Prim("00000000-0000-0000-0000-000000000000", true, comment)
            "java.time.LocalDate", "java.sql.Date" -> return Node.Prim("2026-11-27", true, comment)
            "java.time.LocalTime" -> return Node.Prim("09:30:00", true, comment)
            "java.time.YearMonth" -> return Node.Prim("2026-11", true, comment)
            in dateTimeTypes -> return Node.Prim("2026-11-27 09:30:00", true, comment)
            in decimalTypes -> return Node.Prim("0.0", false, comment)
            in intTypes -> return Node.Prim("0", false, comment)
            "java.util.Map", "java.util.HashMap", "java.util.LinkedHashMap" -> return Node.Raw("{}", comment)
            "java.util.Optional" -> {
                val inner = classType.parameters.firstOrNull()
                return if (inner != null) nodeOf(inner, depth, seen, comment) else Node.Raw("null", comment)
            }
            "org.springframework.data.domain.Pageable" -> return Node.Obj(
                listOf(
                    "page" to Node.Prim("0", false, "页码，从 0 开始"),
                    "size" to Node.Prim("10", false, "每页数量"),
                    "sort" to Node.Arr(Node.Prim("id,desc", true), "排序规则")
                ),
                comment
            )
        }

        if (qualified in listTypes) {
            val itemType = classType.parameters.firstOrNull()
            return Node.Arr(itemType?.let { nodeOf(it, depth + 1, seen, "") }, comment)
        }

        if (cls?.isEnum == true) {
            return Node.Prim(firstEnumConstant(cls) ?: "", true, comment)
        }

        if (depth >= 4) return Node.Raw("{}", comment)
        if (cls == null) return Node.Raw("{}", comment)

        val key = cls.qualifiedName ?: cls.name ?: type.presentableText
        if (!seen.add(key)) return Node.Raw("{}", comment)

        val fields = collectFields(cls).map { field ->
            jsonName(field) to nodeOf(field.type, depth + 1, seen, fieldComment(field))
        }
        seen.remove(key)
        return Node.Obj(fields, comment)
    }

    private fun collectFields(cls: PsiClass): List<PsiField> =
        cls.allFields.asSequence()
            .filter { !it.hasModifierProperty(PsiModifier.STATIC) }
            .filter { it.name != "serialVersionUID" && !it.name.contains('$') }
            .filter { Ann.annotation(it, "JsonIgnore", "JsonBackReference") == null }
            .toList()

    private fun jsonName(field: PsiField): String {
        val springName = Ann.stringValue(Ann.annotation(field, "JsonProperty"), "value")
        if (!springName.isNullOrBlank()) return springName
        val fastJsonName = Ann.stringValue(Ann.annotation(field, "JSONField"), "name")
        if (!fastJsonName.isNullOrBlank()) return fastJsonName
        val gsonName = Ann.stringValue(Ann.annotation(field, "SerializedName"), "value")
        if (!gsonName.isNullOrBlank()) return gsonName
        return field.name
    }

    private fun fieldComment(field: PsiField): String {
        val doc = DocParser.summary(field.docComment)
        if (doc.isNotBlank()) return doc
        Ann.stringValue(Ann.annotation(field, "ApiModelProperty"), "value", "notes")?.let {
            if (it.isNotBlank()) return it
        }
        Ann.stringValue(Ann.annotation(field, "Schema"), "description", "title")?.let {
            if (it.isNotBlank()) return it
        }
        Ann.stringValue(Ann.annotation(field, "JsonPropertyDescription"), "value")?.let {
            if (it.isNotBlank()) return it
        }
        Ann.stringValue(Ann.annotation(field, "Parameter"), "description")?.let {
            if (it.isNotBlank()) return it
        }
        return ""
    }

    private fun isRequired(field: PsiField): Boolean =
        field.type is PsiPrimitiveType ||
            Ann.has(field, "NotNull", "NotBlank", "NotEmpty", "NonNull")

    private fun isSimple(type: PsiType): Boolean {
        if (type is PsiPrimitiveType || type is PsiArrayType) return true
        val qualified = (type as? PsiClassType)?.resolve()?.qualifiedName
            ?: (type as? PsiClassType)?.canonicalText?.substringBefore('<')
            ?: return false
        return qualified.startsWith("java.lang.") ||
            qualified.startsWith("java.time.") ||
            qualified.startsWith("java.math.") ||
            qualified in intTypes || qualified in decimalTypes ||
            qualified == "java.util.UUID" || qualified == "java.util.Date" || qualified == "java.sql.Date"
    }

    private fun firstEnumConstant(cls: PsiClass?): String? =
        cls?.fields?.filterIsInstance<PsiEnumConstant>()?.firstOrNull()?.name

    private fun render(node: Node, annotated: Boolean, indent: Int = 0, trailingComma: Boolean = false): String {
        val comma = if (trailingComma) "," else ""
        return when (node) {
            is Node.Prim -> {
                val value = if (node.quoted) JsonPrimitive(node.value).toString() else node.value
                value + comma + commentSuffix(node.comment, annotated)
            }
            is Node.Raw -> node.text + comma + commentSuffix(node.comment, annotated)
            is Node.Arr -> {
                val item = node.item
                when {
                    item == null -> "[]" + comma + commentSuffix(node.comment, annotated)
                    item is Node.Prim || item is Node.Raw ->
                        "[" + render(item, annotated, indent) + "]" + comma + commentSuffix(node.comment, annotated)
                    else -> buildString {
                        append("[\n")
                        append(pad(indent + 1)).append(render(item, annotated, indent + 1))
                        append("\n").append(pad(indent)).append("]").append(comma)
                        append(commentSuffix(node.comment, annotated))
                    }
                }
            }
            is Node.Obj -> {
                if (node.fields.isEmpty()) {
                    "{}" + comma + commentSuffix(node.comment, annotated)
                } else {
                    buildString {
                        append("{\n")
                        node.fields.forEachIndexed { index, (key, child) ->
                            append(pad(indent + 1)).append(JsonPrimitive(key).toString()).append(": ")
                            // 逗号由子节点拼在注释之前，保证注释版 JSON 语法正确
                            append(render(child, annotated, indent + 1, index != node.fields.size - 1))
                            append("\n")
                        }
                        append(pad(indent)).append("}").append(comma)
                        append(commentSuffix(node.comment, annotated))
                    }
                }
            }
        }
    }

    private fun commentSuffix(comment: String, annotated: Boolean): String {
        if (!annotated || comment.isBlank()) return ""
        return "  // " + comment.replace("\n", " ").trim()
    }

    private fun pad(level: Int): String = "  ".repeat(level.coerceAtLeast(0))
}
