package com.eonvault.developerutility.toolwindow

import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory

class DeveloperUtilityToolWindowFactory : ToolWindowFactory, DumbAware {
    override fun createToolWindowContent(
        project: Project,
        toolWindow: ToolWindow,
    ) {
        val content = ContentFactory.getInstance().createContent(DeveloperUtilityPanel(), null, false)
        toolWindow.contentManager.addContent(content)
    }
}
