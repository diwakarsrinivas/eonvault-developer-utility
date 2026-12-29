package com.eonvault.developerutility.toolwindow

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.ui.components.ActionLink
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.BorderLayout
import java.awt.Component
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.ScrollPaneConstants

/** One icon and link per command. Each runs the same action as the Tools menu, on the open file or its selection. */
class DeveloperUtilityPanel : JPanel(BorderLayout()) {
    init {
        val commands = JPanel(GridBagLayout()).apply { border = JBUI.Borders.empty(8, 12) }
        commands.addRow(note("Works on the selected text, or on the whole open file."), bottomGap = 12)
        for (id in ACTION_IDS) {
            val action = ActionManager.getInstance().getAction(id) ?: continue
            commands.addRow(link(action), bottomGap = 2)
            commands.addRow(note(action.templatePresentation.description.orEmpty(), indent = ICON_WIDTH + ICON_GAP), bottomGap = 12)
        }
        val top = JPanel(BorderLayout()).apply { add(commands, BorderLayout.NORTH) }
        val scrollPane =
            JBScrollPane(top).apply {
                border = JBUI.Borders.empty()
                horizontalScrollBarPolicy = ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
            }
        add(scrollPane, BorderLayout.CENTER)
    }

    private fun link(action: AnAction) =
        ActionLink(action.templatePresentation.text) { event ->
            ActionManager.getInstance().tryToExecute(action, null, event.source as Component, PLACE, true)
        }.apply {
            icon = action.templatePresentation.icon
            iconTextGap = JBUI.scale(ICON_GAP)
            // The visible description can't take focus, so screen readers would skip it.
            accessibleContext.accessibleDescription = action.templatePresentation.description
        }

    /** [indent] lines the text up with the name of the command above it. */
    private fun note(
        text: String,
        indent: Int = 0,
    ) = JBTextArea(text).apply {
        isEditable = false
        isFocusable = false
        isOpaque = false
        lineWrap = true
        wrapStyleWord = true
        columns = 1
        border = JBUI.Borders.emptyLeft(indent)
        font = UIUtil.getLabelFont()
        foreground = UIUtil.getContextHelpForeground()
    }

    private fun JPanel.addRow(
        component: JComponent,
        bottomGap: Int,
    ) {
        val constraints =
            GridBagConstraints().apply {
                gridx = 0
                weightx = 1.0
                fill = GridBagConstraints.HORIZONTAL
                insets = JBUI.insetsBottom(bottomGap)
            }
        add(component, constraints)
    }

    companion object {
        private const val PLACE = "EonvaultToolWindow"
        private const val ICON_WIDTH = 16
        private const val ICON_GAP = 8

        internal val ACTION_IDS =
            listOf(
                "eonvault.developer.utility.openFile",
                "eonvault.developer.utility.convertStructuredData",
                "eonvault.developer.utility.validateStructuredData",
                "eonvault.developer.utility.analyzeLogs",
            )
    }
}
