package com.eonvault.developerutility.logs

data class LogPattern(
    val text: String,
    val count: Int,
    val firstLine: Int,
)

data class LogSummary(
    val totalLines: Int,
    val levelCounts: Map<LogLevel, Int>,
    val levelFirstLines: Map<LogLevel, Int>,
    val firstTimestamp: String?,
    val lastTimestamp: String?,
    val exceptions: List<LogPattern>,
    val problems: List<LogPattern>,
    val repeated: List<LogPattern>,
)

enum class LogLevel(
    vararg val names: String,
) {
    FATAL("FATAL", "CRITICAL", "SEVERE"),
    ERROR("ERROR", "ERR"),
    WARN("WARN", "WARNING"),
    INFO("INFO"),
    DEBUG("DEBUG"),
    TRACE("TRACE"),
}

object LogAnalyzer {
    private val levelNames =
        LogLevel
            .values()
            .flatMap { it.names.toList() }
            .sortedByDescending { it.length }
            .joinToString("|")
    private val levelPattern = Regex("\\b($levelNames)\\b")

    // Lowercase words such as "error" count only in a level position: [error] or level=error.
    // A list of fields such as "[Debug] 1 [Name] Editor" is not a level.
    private val markedLevelPattern =
        Regex("(?i)(?:\\[|\\blevel\"?\\s*[=:]\\s*\"?)($levelNames)\\b(?!\\]\\s+\\d+\\s+\\[)")

    // "Error: text" at the start of a message, also after a [source] or a file position, and with a code: "error CS0103:".
    // Only problems count here, because "debug: false" is more likely to be a setting.
    private val messagePrefixPattern =
        Regex("(?i)(?:^|[\\]:]\\s)\\s*(FATAL|CRITICAL|SEVERE|ERROR|WARNING|WARN)(?:\\s+[A-Z]+\\d+)?:")
    private val timestampPattern =
        Regex("\\d{4}[-/]\\d{2}[-/]\\d{2}[T ]\\d{2}:\\d{2}:\\d{2}(?:[.,]\\d+)?(?:Z|[+-]\\d{2}:?\\d{2})?")
    private val exceptionPattern = Regex("\\b(?:[a-zA-Z_$][\\w$]*\\.)*[A-Z][\\w$]*(?:Exception|Error)\\b")
    private val stackFramePattern = Regex("\\s+(?:at |\\.\\.\\. \\d+ more|File \").*")
    private val variablePattern =
        Regex("\\b[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}\\b|\\b0x[0-9a-fA-F]+\\b|\\d+")

    fun analyze(text: String): LogSummary {
        val levels = linkedMapOf<LogLevel, Int>()
        val levelFirstLines = linkedMapOf<LogLevel, Int>()
        val exceptions = Counter()
        val problems = Counter()
        val messages = Counter()
        var firstTimestamp: String? = null
        var lastTimestamp: String? = null
        var total = 0

        text.lineSequence().forEachIndexed { index, line ->
            if (line.isBlank()) return@forEachIndexed
            total++
            timestampPattern.find(line)?.let {
                firstTimestamp = firstTimestamp ?: it.value
                lastTimestamp = it.value
            }
            if (stackFramePattern.matches(line)) return@forEachIndexed

            exceptionPattern.find(line)?.let { exceptions.add(it.value, index + 1) }
            val level = levelOf(line) ?: return@forEachIndexed
            levels.merge(level, 1, Int::plus)
            levelFirstLines.putIfAbsent(level, index + 1)
            val pattern = normalize(line)
            messages.add(pattern, index + 1)
            if (level <= LogLevel.WARN) problems.add(pattern, index + 1)
        }

        return LogSummary(
            totalLines = total,
            levelCounts = levels.toSortedMap(),
            levelFirstLines = levelFirstLines,
            firstTimestamp = firstTimestamp,
            lastTimestamp = lastTimestamp,
            exceptions = exceptions.sorted(),
            problems = problems.sorted(),
            repeated = messages.sorted().filter { it.count > 1 },
        )
    }

    private fun levelOf(line: String): LogLevel? {
        val matches = listOf(levelPattern, markedLevelPattern, messagePrefixPattern).mapNotNull { it.find(line) }
        val name = matches.minByOrNull { it.range.first }?.groupValues?.get(1) ?: return null
        return LogLevel.values().first { name.uppercase() in it.names }
    }

    private fun normalize(line: String): String =
        line
            .replace(timestampPattern, "")
            .replace(variablePattern, "#")
            .trim()

    private class Counter {
        private val counts = linkedMapOf<String, LogPattern>()

        fun add(
            text: String,
            line: Int,
        ) {
            val known = counts[text]
            counts[text] = known?.copy(count = known.count + 1) ?: LogPattern(text, 1, line)
        }

        // The sort is stable, so equal counts stay in the order they appear in the log.
        fun sorted(): List<LogPattern> = counts.values.sortedByDescending { it.count }
    }
}
