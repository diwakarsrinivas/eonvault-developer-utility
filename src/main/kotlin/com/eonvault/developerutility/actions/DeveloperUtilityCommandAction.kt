package com.eonvault.developerutility.actions

import com.eonvault.developerutility.commands.DeveloperUtilityCommandContext
import com.eonvault.developerutility.commands.DeveloperUtilityCommandId
import com.eonvault.developerutility.commands.DeveloperUtilityCommandInput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandOutput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandRegistry
import com.eonvault.developerutility.commands.DeveloperUtilityCommandResult
import com.eonvault.developerutility.notifications.DeveloperUtilityNotifier
import com.eonvault.developerutility.settings.DeveloperUtilitySettingsService
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.components.service
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.DumbAwareAction
import com.intellij.openapi.project.Project
import com.intellij.testFramework.LightVirtualFile

abstract class DeveloperUtilityCommandAction(
    private val commandId: DeveloperUtilityCommandId,
) : DumbAwareAction() {
    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project
        val editor =
            event.getData(CommonDataKeys.EDITOR)
                ?: project?.let { FileEditorManager.getInstance(it).selectedTextEditor }
        val context =
            DeveloperUtilityCommandContext(
                project = project,
                source = event.place,
                settings = service<DeveloperUtilitySettingsService>().currentSettings(),
                input = editor?.let(::readInput),
            )
        val registry = service<DeveloperUtilityCommandRegistry>()
        val title = registry.find(commandId)?.definition?.displayName ?: commandId.name
        if (project == null) {
            DeveloperUtilityNotifier.notify(null, title, registry.execute(commandId, context))
            return
        }

        object : Task.Backgroundable(project, title, false) {
            private lateinit var result: DeveloperUtilityCommandResult<DeveloperUtilityCommandOutput>

            override fun run(indicator: ProgressIndicator) {
                indicator.isIndeterminate = true
                result = registry.execute(commandId, context)
            }

            override fun onSuccess() = show(project, title, result)
        }.queue()
    }

    private fun readInput(editor: Editor): DeveloperUtilityCommandInput {
        val fileName = FileDocumentManager.getInstance().getFile(editor.document)?.name
        val selection = editor.selectionModel
        val selectedText = selection.selectedText
        if (selectedText.isNullOrBlank()) return DeveloperUtilityCommandInput(editor.document.text, fileName)
        val firstLine = editor.document.getLineNumber(selection.selectionStart) + 1
        return DeveloperUtilityCommandInput(selectedText, fileName, firstLine)
    }

    private fun show(
        project: Project,
        commandName: String,
        result: DeveloperUtilityCommandResult<DeveloperUtilityCommandOutput>,
    ) {
        val document = (result as? DeveloperUtilityCommandResult.Success)?.value?.document
        if (document != null) {
            val editors = FileEditorManager.getInstance(project)
            val unique = document.withUniqueName(editors.openFiles.map { it.name }.toSet())
            editors.openFile(LightVirtualFile(unique.fileName, unique.content), true)
        }
        DeveloperUtilityNotifier.notify(project, commandName, result)
    }
}
