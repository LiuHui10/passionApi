package com.passionapi.git

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent

class AddToGitIgnoreAction : AnAction() {

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val result = GitIgnoreService.add(project)
        val message = when (result) {
            GitIgnoreService.Result.ADDED -> "已把 .passionApi 目录写入 .gitignore"
            GitIgnoreService.Result.UPDATED -> "已清理旧规则，并把 .passionApi 目录写入 .gitignore"
            GitIgnoreService.Result.EXISTS -> "`.gitignore` 里已经有 .passionApi 规则了"
            GitIgnoreService.Result.NO_PROJECT -> "当前没有打开的项目"
        }
        NotificationGroupManager.getInstance()
            .getNotificationGroup("passionApi")
            .createNotification("passionApi", message, NotificationType.INFORMATION)
            .notify(project)
    }

    override fun update(event: AnActionEvent) {
        val project = event.project
        event.presentation.isEnabledAndVisible = project != null && !project.isDefault
    }
}
