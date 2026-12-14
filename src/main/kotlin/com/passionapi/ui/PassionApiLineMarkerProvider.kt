package com.passionapi.ui

import com.intellij.codeInsight.daemon.GutterIconNavigationHandler
import com.intellij.codeInsight.daemon.LineMarkerInfo
import com.intellij.codeInsight.daemon.LineMarkerProvider
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.IconLoader
import com.intellij.psi.PsiClass
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiMethod
import com.intellij.psi.PsiModifier
import com.passionapi.scan.Ann
import java.awt.event.MouseEvent
import javax.swing.Icon

/**
 * 在 Spring MVC / JAX-RS 接口方法左侧渲染 passionApi 按钮：
 * 点击打开工具窗口并定位到该接口，悬停显示简短中文说明。
 */
class PassionApiLineMarkerProvider : LineMarkerProvider, DumbAware {

    override fun getLineMarkerInfo(element: PsiElement): LineMarkerInfo<*>? {
        // 直接以 PsiMethod 作为标记入口，兼容新版平台的 line marker 遍历方式；
        // 图标锚定到方法名，避免只判断 PsiIdentifier 时整行按钮不出现。
        val method = element as? PsiMethod ?: return null
        if (method.hasModifierProperty(PsiModifier.STATIC)) return null
        if (!isMapping(method)) return null
        if (!isControllerClass(method.containingClass)) return null

        val virtualFile = method.containingFile?.virtualFile ?: return null
        val offset = method.textOffset
        val project = method.project
        val anchor = method.nameIdentifier ?: method
        val clickHandler = GutterIconNavigationHandler<PsiElement> { _: MouseEvent, _: PsiElement ->
            PassionApiUiService.getInstance(project).openEndpointAt(virtualFile.path, offset)
        }
        return NavigationGutterIconBuilder.create(ICON)
            .setTooltipText("去 passionApi 测试这个接口")
            .setTargets(anchor)
            .createLineMarkerInfo(anchor, clickHandler)
    }

    private fun isMapping(method: PsiMethod): Boolean =
        Ann.annotations(method).any {
            Ann.shortName(it) in Ann.MAPPINGS || Ann.shortName(it) in Ann.JAXRS_VERBS
        }

    private fun isControllerClass(cls: PsiClass?): Boolean {
        var current = cls
        while (current != null) {
            if (Ann.has(current, "RestController", "Controller", "Path")) return true
            current = current.containingClass
        }
        return false
    }

    private companion object {
        val ICON: Icon = IconLoader.getIcon("/icons/passionapi-13.svg", PassionApiLineMarkerProvider::class.java)
    }
}