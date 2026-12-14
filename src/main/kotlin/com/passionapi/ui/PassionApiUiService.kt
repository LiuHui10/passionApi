package com.passionapi.ui

import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindowManager

/**
 * 工具窗口与编辑器之间的桥梁：行标记点击后打开工具窗口并定位到对应接口。
 */
@Service(Service.Level.PROJECT)
class PassionApiUiService(private val project: Project) {

    @Volatile
    private var panel: PassionApiPanel? = null

    @Volatile
    private var pendingTarget: Pair<String, Int>? = null

    fun attach(target: PassionApiPanel) {
        panel = target
        flush()
    }

    fun detach(target: PassionApiPanel) {
        if (panel === target) panel = null
    }

    /** 打开工具窗口并定位到指定源码位置对应的接口。 */
    fun openEndpointAt(filePath: String, offset: Int) {
        pendingTarget = filePath to offset
        ToolWindowManager.getInstance(project).getToolWindow("passionApi")?.apply {
            show()
            activate(null)
        }
        flush()
    }

    private fun flush() {
        val target = pendingTarget ?: return
        val current = panel ?: return
        pendingTarget = null
        current.locateEndpoint(target.first, target.second)
    }

    companion object {
        fun getInstance(project: Project): PassionApiUiService =
            project.getService(PassionApiUiService::class.java)
    }
}