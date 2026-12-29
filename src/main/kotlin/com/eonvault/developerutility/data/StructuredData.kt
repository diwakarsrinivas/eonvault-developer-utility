package com.eonvault.developerutility.data

import com.eonvault.developerutility.settings.StructuredDataFormat

/** A number kept as text, so that converting never changes its precision. */
data class NumberLiteral(
    val text: String,
)

/** [line] and [column] start at 1 and are null when the position is unknown. */
class StructuredDataException(
    val reason: String,
    val line: Int? = null,
    val column: Int? = null,
) : Exception(reason)

/** Values are Map<String, Any?>, List<Any?>, String, Boolean, [NumberLiteral] or null. */
object StructuredData {
    /** Uses the file extension when there is one, and otherwise treats text that parses as JSON as JSON. */
    fun detectFormat(
        text: String,
        fileName: String?,
    ): StructuredDataFormat {
        formatOf(fileName)?.let { return it }
        return if (looksLikeJson(text)) StructuredDataFormat.JSON else StructuredDataFormat.YAML
    }

    /**
     * Returns every document in [text]. JSON always has exactly one.
     * Custom YAML tags such as `!Ref` are an error unless [allowCustomTags] is set, because the result drops them.
     */
    fun parse(
        text: String,
        format: StructuredDataFormat,
        allowCustomTags: Boolean = false,
    ): List<Any?> =
        when (format) {
            StructuredDataFormat.JSON -> listOf(JsonFormat.parse(text))
            StructuredDataFormat.YAML -> YamlFormat.parseAll(text, allowCustomTags)
        }

    /**
     * Rejects notes, source code and other text that is YAML only because YAML allows a document to be a single string.
     * A file with a JSON or YAML extension is taken at its word.
     */
    fun rejectPlainText(
        documents: List<Any?>,
        format: StructuredDataFormat,
        fileName: String?,
    ) {
        if (format == StructuredDataFormat.YAML && formatOf(fileName) == null && documents.all { it is String }) {
            throw StructuredDataException("This doesn't look like JSON or YAML.")
        }
    }

    fun write(
        value: Any?,
        format: StructuredDataFormat,
    ): String =
        when (format) {
            StructuredDataFormat.JSON -> JsonFormat.write(value)
            StructuredDataFormat.YAML -> YamlFormat.write(value)
        }

    private fun formatOf(fileName: String?): StructuredDataFormat? =
        when (fileName?.substringAfterLast('.', "")?.lowercase()) {
            "json" -> StructuredDataFormat.JSON
            "yaml", "yml" -> StructuredDataFormat.YAML
            else -> null
        }

    private fun looksLikeJson(text: String): Boolean {
        val start = text.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        // Broken JSON should be reported as JSON, but {a: b} and [a, b] are valid YAML.
        if (!start.startsWith("{") && !start.startsWith("[")) return parses { JsonFormat.parse(text) }
        return parses { JsonFormat.parse(text) } || !parses { YamlFormat.parseAll(text, allowCustomTags = true) }
    }

    private fun parses(block: () -> Unit): Boolean =
        try {
            block()
            true
        } catch (_: StructuredDataException) {
            false
        }
}
