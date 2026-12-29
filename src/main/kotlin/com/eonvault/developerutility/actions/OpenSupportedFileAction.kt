package com.eonvault.developerutility.actions

import com.eonvault.developerutility.commands.DeveloperUtilityCommandResult
import com.eonvault.developerutility.commands.ValidationError
import com.eonvault.developerutility.files.SupportedFiles
import com.eonvault.developerutility.notifications.DeveloperUtilityNotifier
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.DumbAwareAction

class OpenSupportedFileAction : DumbAwareAction() {
    override fun getActionUpdateThread() = ActionUpdateThread.BGT

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabled = event.project != null
    }

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val descriptor =
            // One file: no folders, archives or multiple selection.
            FileChooserDescriptor(true, false, false, false, false, false)
                .withFileFilter { SupportedFiles.isSupported(it.name) }
                .withTitle("Open JSON, YAML, or Log File")
        val file = FileChooser.chooseFile(descriptor, project, null) ?: return
        // The file dialog of the operating system may not apply the filter.
        if (SupportedFiles.isSupported(file.name)) {
            FileEditorManager.getInstance(project).openFile(file, true)
            return
        }
        val error =
            ValidationError(
                message = "${file.name} is not a supported file.",
                details = "Choose a .json, .yaml, .yml or .log file.",
            )
        DeveloperUtilityNotifier.notify(project, "Open File", DeveloperUtilityCommandResult.Failure(error))
    }
}
