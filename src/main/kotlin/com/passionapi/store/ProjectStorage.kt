package com.passionapi.store

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import java.awt.Desktop
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * passionApi 的项目级数据目录 `.passionApi`。
 *
 * 所有插件数据都放在项目根目录下，随项目独立保存：
 * - apis.json    扫描出来的接口缓存（增量合并）
 * - params.json  每个接口最后填写的参数 / Body / URL
 * - settings.json 环境、Base URL、全局请求头、变量、常用参数
 * - history.json 最近请求记录
 * - exports/     导出的文档
 */
object ProjectStorage {

    const val DIR_NAME = ".passionApi"

    val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()

    fun root(project: Project): File? =
        project.basePath?.let { File(it, DIR_NAME) }

    fun ensureRoot(project: Project): File? {
        val dir = root(project) ?: return null
        if (!dir.exists()) {
            dir.mkdirs()
            LocalFileSystem.getInstance().refreshAndFindFileByPath(dir.absolutePath)
        }
        return dir
    }

    fun file(project: Project, name: String): File? = ensureRoot(project)?.resolve(name)

    fun exists(project: Project, name: String): Boolean =
        root(project)?.resolve(name)?.isFile == true

    fun readObject(project: Project, name: String): JsonObject? {
        val file = root(project)?.resolve(name) ?: return null
        if (!file.isFile) return null
        return try {
            val text = file.readText(StandardCharsets.UTF_8)
            if (text.isBlank()) null else JsonParser.parseString(text) as? JsonObject
        } catch (_: Throwable) {
            null
        }
    }

    fun write(project: Project, name: String, element: JsonElement): Boolean {
        val dir = ensureRoot(project) ?: return false
        val target = File(dir, name)
        val temp = File(dir, "$name.tmp")
        return try {
            temp.writeText(gson.toJson(element), StandardCharsets.UTF_8)
            try {
                Files.move(
                    temp.toPath(),
                    target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Throwable) {
                Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            LocalFileSystem.getInstance().refreshAndFindFileByPath(target.absolutePath)
            true
        } catch (_: Throwable) {
            try {
                temp.delete()
            } catch (_: Throwable) {
                // ignore
            }
            false
        }
    }

    fun relativePath(project: Project, file: File): String {
        val base = project.basePath
        return if (base != null && file.path.startsWith(base)) {
            file.path.removePrefix(base).trimStart(File.separatorChar).replace(File.separatorChar, '/')
        } else {
            file.name
        }
    }

    /** 在系统文件管理器中打开 `.passionApi`。 */
    fun openFolder(project: Project): Boolean {
        val dir = ensureRoot(project) ?: return false
        return try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(dir)
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }
}
