package com.passionapi.git

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.passionapi.store.ProjectStorage
import java.io.File

object GitIgnoreService {

    enum class Result { ADDED, UPDATED, EXISTS, NO_PROJECT }

    private const val NEW_MARKER = "# >>> passionApi data >>>"

    private val NEW_BLOCK = buildString {
        appendLine(NEW_MARKER)
        appendLine("/${ProjectStorage.DIR_NAME}/")
        appendLine("# <<< passionApi data <<<")
    }

    fun add(project: Project): Result {
        val basePath = project.basePath ?: return Result.NO_PROJECT
        ProjectStorage.ensureRoot(project)

        val file = File(basePath, ".gitignore")
        val existing = if (file.exists()) file.readText() else ""
        if (existing.contains(NEW_MARKER) && existing.contains("/${ProjectStorage.DIR_NAME}/")) {
            return Result.EXISTS
        }

        val cleaned = removeLegacyBlocks(existing)
        val hadLegacy = cleaned != existing
        val prefix = when {
            cleaned.isEmpty() -> ""
            cleaned.endsWith("\n") -> "\n"
            else -> "\n\n"
        }
        file.writeText(cleaned + prefix + NEW_BLOCK + "\n")
        LocalFileSystem.getInstance().refreshAndFindFileByPath(file.absolutePath)
        return if (hadLegacy) Result.UPDATED else Result.ADDED
    }

    fun contains(project: Project): Boolean {
        val basePath = project.basePath ?: return false
        val file = File(basePath, ".gitignore")
        if (!file.isFile) return false
        val text = try {
            file.readText()
        } catch (_: Throwable) {
            return false
        }
        return text.contains(NEW_MARKER) && text.contains("/${ProjectStorage.DIR_NAME}/")
    }

    /** 清掉旧版本（RestPilot / possionPost）留下的块，统一成 passionApi 一条规则。 */
    private fun removeLegacyBlocks(text: String): String {
        var out = text
        listOf("possionPost", "RestPilot", "PassionApi").forEach { name ->
            val regex = Regex(
                "# >>> ${Regex.escape(name)} generated files >>>.*?# <<< ${Regex.escape(name)} generated files <<<\\s*",
                RegexOption.DOT_MATCHES_ALL
            )
            out = out.replace(regex, "")
        }
        val newBlockRegex = Regex(
            "# >>> passionApi data >>>.*?# <<< passionApi data <<<\\s*",
            RegexOption.DOT_MATCHES_ALL
        )
        out = out.replace(newBlockRegex, "")
        return out
    }
}
