package com.eonvault.developerutility.data

import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import org.yaml.snakeyaml.error.Mark
import org.yaml.snakeyaml.error.MarkedYAMLException
import org.yaml.snakeyaml.error.YAMLException
import org.yaml.snakeyaml.nodes.MappingNode
import org.yaml.snakeyaml.nodes.Node
import org.yaml.snakeyaml.nodes.NodeTuple
import org.yaml.snakeyaml.nodes.ScalarNode
import org.yaml.snakeyaml.nodes.SequenceNode
import org.yaml.snakeyaml.nodes.Tag
import org.yaml.snakeyaml.representer.Representer
import org.yaml.snakeyaml.resolver.Resolver
import java.io.StringReader
import java.io.StringWriter
import java.math.BigDecimal
import java.math.BigInteger
import java.util.regex.Pattern

/**
 * Reads plain values by the YAML 1.2 rules, so `no`, `12:30` and `2024-01-01` stay strings.
 * Writes quotes around anything that a YAML 1.1 or 1.2 reader would not take as a string.
 */
internal object YamlFormat {
    private const val MAX_DEPTH = 500
    private const val MAX_VALUES = 2_000_000

    private val nullPattern = Regex("~|null|Null|NULL|")
    private val booleanPattern = Regex("true|True|TRUE|false|False|FALSE")
    private val integerPattern = Regex("[-+]?[0-9]+")
    private val octalPattern = Regex("0o[0-7]+")
    private val hexPattern = Regex("0x[0-9a-fA-F]+")
    private val floatPattern = Regex("[-+]?(\\.[0-9]+|[0-9]+(\\.[0-9]*)?)([eE][-+]?[0-9]+)?")
    private val infinityPattern = Regex("[-+]?\\.(inf|Inf|INF)")
    private val nanPattern = Regex("\\.(nan|NaN|NAN)")

    fun parseAll(
        text: String,
        allowCustomTags: Boolean,
    ): List<Any?> =
        try {
            val documents =
                yaml(CoreSchemaResolver())
                    .composeAll(StringReader(text.removePrefix("\uFEFF")))
                    .map { NodeReader(allowCustomTags).read(it) }
            documents.ifEmpty { throw StructuredDataException("The document is empty.") }
        } catch (e: MarkedYAMLException) {
            throw problem(listOfNotNull(e.context, e.problem).joinToString(", "), e.problemMark)
        } catch (e: YAMLException) {
            throw StructuredDataException(e.message ?: "The YAML could not be read.")
        }

    fun write(value: Any?): String {
        val writer = StringWriter()
        yaml(Resolver()).serialize(toNode(value), writer)
        return writer.toString()
    }

    private fun yaml(resolver: Resolver): Yaml {
        val loaderOptions =
            LoaderOptions().apply {
                codePointLimit = Int.MAX_VALUE
                nestingDepthLimit = MAX_DEPTH
            }
        val dumperOptions =
            DumperOptions().apply {
                defaultFlowStyle = DumperOptions.FlowStyle.BLOCK
                splitLines = false
                isAllowUnicode = true
            }
        return Yaml(SafeConstructor(loaderOptions), Representer(dumperOptions), dumperOptions, loaderOptions, resolver)
    }

    private fun problem(
        reason: String,
        mark: Mark?,
    ) = StructuredDataException(reason, mark?.line?.plus(1), mark?.column?.plus(1))

    private fun resolvePlain(text: String): Any? =
        when {
            nullPattern.matches(text) -> null
            booleanPattern.matches(text) -> text.lowercase() == "true"
            integerPattern.matches(text) -> NumberLiteral(BigInteger(text).toString())
            octalPattern.matches(text) -> NumberLiteral(BigInteger(text.drop(2), 8).toString())
            hexPattern.matches(text) -> NumberLiteral(BigInteger(text.drop(2), 16).toString())
            floatPattern.matches(text) ->
                try {
                    NumberLiteral(BigDecimal(text).toString())
                } catch (_: NumberFormatException) {
                    throw StructuredDataException("The number $text is out of range.")
                }
            infinityPattern.matches(text) -> NumberLiteral(if (text.startsWith("-")) "-.inf" else ".inf")
            nanPattern.matches(text) -> NumberLiteral(".nan")
            else -> text
        }

    private fun toNode(value: Any?): Node =
        when (value) {
            null -> scalar(Tag.NULL, "null")
            is Boolean -> scalar(Tag.BOOL, value.toString())
            is NumberLiteral -> {
                val isInteger = integerPattern.matches(value.text)
                scalar(if (isInteger) Tag.INT else Tag.FLOAT, value.text)
            }
            is Map<*, *> -> {
                val tuples = value.map { (key, item) -> NodeTuple(toNode(key), toNode(item)) }
                val style = if (value.isEmpty()) DumperOptions.FlowStyle.FLOW else DumperOptions.FlowStyle.BLOCK
                MappingNode(Tag.MAP, tuples, style)
            }
            is List<*> -> {
                val style = if (value.isEmpty()) DumperOptions.FlowStyle.FLOW else DumperOptions.FlowStyle.BLOCK
                SequenceNode(Tag.SEQ, value.map { toNode(it) }, style)
            }
            else -> stringNode(value as String)
        }

    // YAML readers drop or normalize these characters unless they are escaped.
    private fun needsEscape(char: Char) = char != '\n' && (char.isISOControl() || char in "\u2028\u2029\uFEFF")

    private fun stringNode(text: String): Node {
        val style =
            when {
                resolvePlain(text) !is String || text == "<<" || text.any(::needsEscape) -> DumperOptions.ScalarStyle.DOUBLE_QUOTED
                '\n' in text -> DumperOptions.ScalarStyle.LITERAL
                else -> DumperOptions.ScalarStyle.PLAIN
            }
        return ScalarNode(Tag.STR, text, null, null, style)
    }

    private fun scalar(
        tag: Tag,
        text: String,
    ) = ScalarNode(tag, text, null, null, DumperOptions.ScalarStyle.PLAIN)

    /** The YAML 1.2 core schema. SnakeYAML's own resolver follows YAML 1.1. */
    private class CoreSchemaResolver : Resolver() {
        override fun addImplicitResolvers() {
            addImplicitResolver(Tag.BOOL, booleanPattern.exact(), "tTfF")
            addImplicitResolver(Tag.INT, integerPattern.exact(), "-+0123456789")
            addImplicitResolver(Tag.INT, octalPattern.exact(), "0")
            addImplicitResolver(Tag.INT, hexPattern.exact(), "0")
            addImplicitResolver(Tag.FLOAT, floatPattern.exact(), "-+.0123456789")
            addImplicitResolver(Tag.FLOAT, infinityPattern.exact(), "-+.")
            addImplicitResolver(Tag.FLOAT, nanPattern.exact(), ".")
            addImplicitResolver(Tag.NULL, nullPattern.exact(), "~nN\u0000")
            addImplicitResolver(Tag.NULL, Pattern.compile("^$"), null)
        }

        private fun Regex.exact(): Pattern = Pattern.compile("^(?:$pattern)$")
    }

    private class NodeReader(
        private val allowCustomTags: Boolean,
    ) {
        private val open = mutableSetOf<Node>()
        private var values = 0

        fun read(node: Node): Any? {
            // Aliases can repeat a node many times, so a small file can describe a huge document.
            if (++values > MAX_VALUES) throw problem("The document expands to too many values.", node.startMark)
            if (!allowCustomTags && !node.tag.value.startsWith(Tag.PREFIX)) {
                throw problem("The tag ${node.tag.value} would be lost in the conversion.", node.startMark)
            }
            return when (node) {
                is ScalarNode -> readScalar(node)
                is SequenceNode -> guarded(node) { node.value.map { read(it) } }
                is MappingNode -> guarded(node) { readMapping(node) }
                else -> throw problem("Unsupported YAML content.", node.startMark)
            }
        }

        private fun <T> guarded(
            node: Node,
            block: () -> T,
        ): T {
            // Nodes compare by identity.
            if (!open.add(node)) throw problem("An alias refers to the value that contains it.", node.startMark)
            try {
                return block()
            } finally {
                open.remove(node)
            }
        }

        private fun readScalar(node: ScalarNode): Any? =
            when (node.tag) {
                Tag.NULL, Tag.BOOL, Tag.INT, Tag.FLOAT ->
                    try {
                        resolvePlain(node.value)
                    } catch (e: StructuredDataException) {
                        throw problem(e.reason, node.startMark)
                    }
                else -> node.value
            }

        private fun readMapping(node: MappingNode): Map<String, Any?> {
            val own = linkedMapOf<String, Any?>()
            val merged = linkedMapOf<String, Any?>()
            for (tuple in node.value) {
                val key = tuple.keyNode
                if (key is ScalarNode && key.isPlain && key.value == "<<") {
                    readMerge(tuple.valueNode).forEach { (name, value) -> merged.putIfAbsent(name, value) }
                    continue
                }
                if (key !is ScalarNode) throw problem("Only simple keys are supported.", key.startMark)
                if (key.value in own) throw problem("Duplicate key '${key.value}'.", key.startMark)
                own[key.value] = read(tuple.valueNode)
            }
            merged.forEach { (name, value) -> own.putIfAbsent(name, value) }
            return own
        }

        private fun readMerge(node: Node): Map<String, Any?> =
            when (node) {
                is MappingNode -> guarded(node) { readMapping(node) }
                is SequenceNode ->
                    guarded(node) {
                        val result = linkedMapOf<String, Any?>()
                        node.value.forEach { item ->
                            readMerge(item).forEach { (name, value) -> result.putIfAbsent(name, value) }
                        }
                        result
                    }
                else -> throw problem("A merge key needs a mapping or a list of mappings.", node.startMark)
            }
    }
}
