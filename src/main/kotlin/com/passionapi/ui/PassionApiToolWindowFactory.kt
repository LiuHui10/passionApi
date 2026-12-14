package com.passionapi.ui

import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBLabel
import com.intellij.ui.content.ContentFactory
import java.awt.BorderLayout
import javax.swing.BorderFactory
import javax.swing.JPanel
import javax.swing.SwingConstants

class PassionApiToolWindowFactory : ToolWindowFactory, DumbAware {

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = try {
            PassionApiPanel(project)
        } catch (t: Throwable) {
            LOG.error("passionApi 工具窗口初始化失败", t)
            null
        }
        val component = panel?.component ?: errorComponent(project)
        val content = ContentFactory.getInstance().createContent(component, "", false)
        content.isCloseable = false
        if (panel != null) content.setDisposer(panel)
        toolWindow.contentManager.addContent(content)
    }

    private fun errorComponent(project: Project): javax.swing.JComponent =
        JPanel(BorderLayout()).apply {
            border = BorderFactory.createEmptyBorder(20, 20, 20, 20)
            add(
                JBLabel(
                    "<html><body style='width:360px'>" +
                        "<b>passionApi 暂时无法打开</b><br><br>" +
                        "插件初始化时遇到异常。请打开 <b>Help → Show Log in Explorer</b>，" +
                        "查看最近的 passionApi 错误日志；也可以重启 IDE 后重试。<br><br>" +
                        "<span style='color:gray'>项目：${project.name}</span>" +
                        "</body></html>"
                ).apply { horizontalAlignment = SwingConstants.LEFT },
                BorderLayout.NORTH
            )
        }

    override fun shouldBeAvailable(project: Project): Boolean = !project.isDefault

    companion object {
        private val LOG = Logger.getInstance(PassionApiToolWindowFactory::class.java)
    }
}
