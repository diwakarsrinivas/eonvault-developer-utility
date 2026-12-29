package com.eonvault.developerutility.commands.impl

import com.eonvault.developerutility.commands.DeveloperUtilityCommandCategory
import com.eonvault.developerutility.commands.DeveloperUtilityCommandContext
import com.eonvault.developerutility.commands.DeveloperUtilityCommandDefinition
import com.eonvault.developerutility.commands.DeveloperUtilityCommandId
import com.eonvault.developerutility.commands.DeveloperUtilityCommandInput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandOutput
import com.eonvault.developerutility.commands.GeneratedDocument
import com.eonvault.developerutility.logs.LogAnalyzer
import com.eonvault.developerutility.logs.LogReport

class AnalyzeLogsCommand : TextInputCommand(
    definition =
        DeveloperUtilityCommandDefinition(
            id = DeveloperUtilityCommandId.ANALYZE_LOGS,
            displayName = "Analyze Logs",
            description = "Parse logs and surface patterns, anomalies, and summaries.",
            category = DeveloperUtilityCommandCategory.LOG_ANALYSIS,
        ),
) {
    override fun run(
        input: DeveloperUtilityCommandInput,
        context: DeveloperUtilityCommandContext,
    ): DeveloperUtilityCommandOutput {
        val summary = LogAnalyzer.analyze(input.text)
        val levels = summary.levelCounts.entries.joinToString(", ") { (level, count) -> "$count ${level.name}" }
        val sourceName = input.fileName?.substringBeforeLast('.')?.ifEmpty { null } ?: "log"
        // The report opens as the active file, so a second click analyzes the report itself.
        val baseName = sourceName.replace(reportNamePattern, "")
        return DeveloperUtilityCommandOutput(
            title = definition.displayName,
            message = "Analyzed ${summary.totalLines} lines.",
            details = levels.ifEmpty { "No log levels found." },
            document =
                GeneratedDocument(
                    fileName = "$baseName-analysis.txt",
                    content = LogReport.render(summary, context.settings.logAnalysisPreviewLineLimit),
                ),
        )
    }

    private companion object {
        val reportNamePattern = Regex("-analysis( \\(\\d+\\))?$")
    }
}
