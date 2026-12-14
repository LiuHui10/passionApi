package com.passionapi.scan

import com.intellij.psi.javadoc.PsiDocComment

/** 从 Javadoc 中提取摘要、描述、参数说明。 */
data class DocInfo(
    val summary: String = "",
    val description: String = "",
    val params: Map<String, String> = emptyMap(),
    val returnText: String = ""
)

object DocParser {

    fun parse(comment: PsiDocComment?): DocInfo {
        if (comment == null) return DocInfo()

        val lines = comment.text
            .removePrefix("/**")
            .removeSuffix("*/")
            .lines()
            .map { it.trim().removePrefix("*").trim() }

        val textLines = mutableListOf<String>()
        val params = mutableMapOf<String, String>()
        var returnText = ""
        var currentTag: String? = null
        var inTags = false

        lines.forEach { line ->
            if (line.startsWith("@")) {
                inTags = true
                val match = Regex("^@(\\w+)\\s*(.*)$").find(line)
                currentTag = match?.groupValues?.get(1)
                val rest = match?.groupValues?.get(2).orEmpty()
                if (currentTag == "param") {
                    val paramMatch = Regex("^(\\S+)\\s*(.*)$").find(rest)
                    if (paramMatch != null) {
                        val name = paramMatch.groupValues[1]
                        if (!name.startsWith("<")) params[name] = paramMatch.groupValues[2].trim()
                    }
                } else if (currentTag == "return") {
                    returnText = rest.trim()
                }
                return@forEach
            }

            when {
                line.isBlank() -> if (!inTags && textLines.isNotEmpty()) textLines.add("")
                inTags -> {
                    if (line.isBlank()) return@forEach
                    when (currentTag) {
                        "return" -> returnText = joinText(returnText, line)
                        "param" -> params.keys.lastOrNull()?.let { last ->
                            params[last] = joinText(params[last].orEmpty(), line)
                        }
                    }
                }
                else -> textLines.add(line)
            }
        }

        val text = textLines.joinToString("\n").trim()
        val summary = text.lines().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val description = if (text.isNotBlank()) {
            text.lines().drop(1).joinToString("\n").trim()
        } else ""

        val mergedDescription = when {
            description.isBlank() -> summary
            summary.isBlank() -> description
            else -> "$description"
        }

        return DocInfo(summary, mergedDescription, params, returnText)
    }

    fun summary(comment: PsiDocComment?): String = parse(comment).summary

    private fun joinText(base: String, next: String): String =
        if (base.isBlank()) next.trim() else "$base ${next.trim()}"
}
