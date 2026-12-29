package com.eonvault.developerutility.logs

object LogReport {
    /** Lists at most [entryLimit] entries in each section and says how many were left out. */
    fun render(
        summary: LogSummary,
        entryLimit: Int,
    ): String =
        buildString {
            appendLine("Log analysis")
            appendLine("============")
            appendLine("Lines: ${summary.totalLines}")
            if (summary.firstTimestamp != null) {
                appendLine("First timestamp: ${summary.firstTimestamp}")
                appendLine("Last timestamp:  ${summary.lastTimestamp}")
            }
            appendLine()
            appendLine("Levels")
            appendLine("------")
            if (summary.levelCounts.isEmpty()) appendLine("No log levels found.")
            summary.levelCounts.forEach { (level, count) ->
                appendLine("${level.name.padEnd(5)}  $count  (first on line ${summary.levelFirstLines[level]})")
            }
            val linesWithoutLevel = summary.totalLines - summary.levelCounts.values.sum()
            if (linesWithoutLevel > 0) appendLine("Lines without a level: $linesWithoutLevel of ${summary.totalLines}")
            section("Exceptions", summary.exceptions, entryLimit)
            section("Errors and warnings", summary.problems, entryLimit)
            section("Repeated messages", summary.repeated, entryLimit)
        }

    private fun StringBuilder.section(
        title: String,
        entries: List<LogPattern>,
        limit: Int,
    ) {
        if (entries.isEmpty()) return
        appendLine()
        appendLine(title)
        appendLine("-".repeat(title.length))
        entries.take(limit).forEach { appendLine("${it.count}x  ${it.text}  (first on line ${it.firstLine})") }
        if (entries.size > limit) appendLine("... and ${entries.size - limit} more")
    }
}
