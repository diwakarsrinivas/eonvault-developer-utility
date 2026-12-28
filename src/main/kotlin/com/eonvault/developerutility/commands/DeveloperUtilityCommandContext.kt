package com.eonvault.developerutility.commands

import com.eonvault.developerutility.settings.DeveloperUtilitySettingsSnapshot
import com.intellij.openapi.project.Project

data class DeveloperUtilityCommandContext(
    val project: Project?,
    val source: String,
    val settings: DeveloperUtilitySettingsSnapshot,
    val input: DeveloperUtilityCommandInput? = null,
)

/** [firstLine] is the 1-based line where [text] starts in the file it came from. */
data class DeveloperUtilityCommandInput(
    val text: String,
    val fileName: String? = null,
    val firstLine: Int = 1,
)
