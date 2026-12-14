package com.passionapi.scan

import com.intellij.ide.highlighter.JavaFileType
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiManager
import com.intellij.psi.search.FileTypeIndex
import com.intellij.psi.search.GlobalSearchScope
import com.passionapi.model.ApiEndpoint

/**
 * 项目级扫描缓存：PSI 修改计数器不变时复用上次全量结果；
 * 传入 [incrementalSince] 时只扫描上次扫描之后修改过的源码文件，实现真正的增量补充。
 */
@Service(Service.Level.PROJECT)
class ScanService(private val project: Project) {

    private var cache: List<ApiEndpoint>? = null
    private var stamp: Long = -1
    private var cachedTests: Boolean = false

    fun cached(): List<ApiEndpoint>? = cache

    fun scan(
        force: Boolean,
        includeTests: Boolean,
        incrementalSince: Long? = null,
        onProgress: (Int, Int) -> Unit
    ): List<ApiEndpoint> {
        val before = PsiManager.getInstance(project).modificationTracker.modificationCount
        val existing = cache
        if (!force && incrementalSince == null && existing != null && before == stamp && cachedTests == includeTests) {
            return existing
        }

        val result = ApplicationManager.getApplication()
            .runReadAction<List<ApiEndpoint>> {
                val scanner = SpringScanner(project, includeTests)
                if (!force && incrementalSince != null && incrementalSince > 0L) {
                    val since = incrementalSince
                    val changed = sourceFiles(includeTests).filter { it.timeStamp > since }
                    scanner.scanFiles(changed, onProgress)
                } else {
                    scanner.scan(onProgress)
                }
            }
            .sortedWith(compareBy({ it.module }, { it.controllerClass }, { it.path }, { it.httpMethod }))

        // 只有全量扫描才更新缓存，增量结果由 ApiStore 合并
        if (incrementalSince == null || force) {
            cache = result
            stamp = PsiManager.getInstance(project).modificationTracker.modificationCount
            cachedTests = includeTests
        }
        return result
    }

    private fun sourceFiles(includeTests: Boolean): List<VirtualFile> {
        val scope = GlobalSearchScope.projectScope(project)
        val fileIndex = ProjectFileIndex.getInstance(project)
        return FileTypeIndex.getFiles(JavaFileType.INSTANCE, scope)
            .filter { fileIndex.isInSourceContent(it) && (includeTests || !fileIndex.isInTestSourceContent(it)) }
            .sortedBy { it.path }
    }
}
