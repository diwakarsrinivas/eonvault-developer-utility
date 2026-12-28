package com.eonvault.developerutility.data

import com.fasterxml.jackson.core.JsonFactory
import com.fasterxml.jackson.core.JsonGenerator
import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.core.JsonToken
import com.fasterxml.jackson.core.util.DefaultIndenter
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter
import java.io.StringWriter

internal object JsonFormat {
    private val factory = JsonFactory().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)

    fun parse(text: String): Any? =
        try {
            factory.createParser(text.removePrefix("\uFEFF")).use { parser ->
                if (parser.nextToken() == null) throw StructuredDataException("The document is empty.")
                val value = readValue(parser)
                if (parser.nextToken() != null) {
                    val location = parser.currentTokenLocation()
                    throw StructuredDataException(
                        "Unexpected content after the end of the JSON value.",
                        location.lineNr,
                        location.columnNr,
                    )
                }
                value
            }
        } catch (e: JsonProcessingException) {
            throw StructuredDataException(e.originalMessage, e.location?.lineNr, e.location?.columnNr)
        }

    fun write(value: Any?): String {
        val indenter = DefaultIndenter("  ", "\n")
        val printer =
            DefaultPrettyPrinter()
                .withObjectIndenter(indenter)
                .withArrayIndenter(indenter)
        val writer = StringWriter()
        factory.createGenerator(writer).use { generator ->
            generator.prettyPrinter = printer
            writeValue(generator, value)
        }
        return writer.toString() + "\n"
    }

    private fun readValue(parser: JsonParser): Any? =
        when (parser.currentToken()) {
            JsonToken.START_OBJECT -> {
                val map = linkedMapOf<String, Any?>()
                while (parser.nextToken() != JsonToken.END_OBJECT) {
                    val name = parser.currentName()
                    parser.nextToken()
                    map[name] = readValue(parser)
                }
                map
            }
            JsonToken.START_ARRAY -> {
                val list = mutableListOf<Any?>()
                while (parser.nextToken() != JsonToken.END_ARRAY) list += readValue(parser)
                list
            }
            JsonToken.VALUE_NUMBER_INT, JsonToken.VALUE_NUMBER_FLOAT -> NumberLiteral(parser.text)
            JsonToken.VALUE_TRUE -> true
            JsonToken.VALUE_FALSE -> false
            JsonToken.VALUE_NULL -> null
            else -> parser.text
        }

    private fun writeValue(
        generator: JsonGenerator,
        value: Any?,
    ) {
        when (value) {
            null -> generator.writeNull()
            is Map<*, *> -> {
                generator.writeStartObject()
                value.forEach { (key, item) ->
                    generator.writeFieldName(key as String)
                    writeValue(generator, item)
                }
                generator.writeEndObject()
            }
            is List<*> -> {
                generator.writeStartArray()
                value.forEach { writeValue(generator, it) }
                generator.writeEndArray()
            }
            is Boolean -> generator.writeBoolean(value)
            is NumberLiteral -> {
                if (value.text.startsWith(".") || value.text.startsWith("-.")) {
                    throw StructuredDataException("JSON has no way to write the number ${value.text}.")
                }
                generator.writeNumber(value.text)
            }
            else -> generator.writeString(value as String)
        }
    }
}
