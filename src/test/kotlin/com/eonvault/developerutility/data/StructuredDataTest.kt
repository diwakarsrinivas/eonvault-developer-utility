package com.eonvault.developerutility.data

import com.eonvault.developerutility.settings.StructuredDataFormat.JSON
import com.eonvault.developerutility.settings.StructuredDataFormat.YAML
import java.math.BigDecimal
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StructuredDataTest {
    private fun jsonToYaml(text: String) = StructuredData.write(StructuredData.parse(text, JSON).single(), YAML)

    private fun yamlToJson(text: String) = StructuredData.write(StructuredData.parse(text, YAML).single(), JSON)

    private fun compact(text: String) = yamlToJson(text).replace(Regex("\\s"), "")

    @Test
    fun `converts JSON to YAML in the original order`() {
        val yaml = jsonToYaml("""{"name":"app","ports":[80,443],"tls":true,"note":null,"tags":[],"extra":{}}""")

        assertEquals("name: app\nports:\n- 80\n- 443\ntls: true\nnote: null\ntags: []\nextra: {}\n", yaml)
    }

    @Test
    fun `converts YAML to JSON`() {
        assertEquals(
            "{\n  \"name\" : \"app\",\n  \"ports\" : [\n    80,\n    443\n  ]\n}\n",
            yamlToJson("name: app\nports: [80, 443]\n"),
        )
    }

    @Test
    fun `quotes strings that other YAML readers would misread`() {
        listOf("no", "yes", "on", "123", "1.5", "0o17", "0x1F", "1e3", "null", "~", "", "2024-01-01", "12:30:45", "<<", "010").forEach {
            val yaml = jsonToYaml("""{"v":"$it"}""")
            assertEquals(true, yaml.startsWith("v: \"") || yaml.startsWith("v: '"), yaml)
            assertEquals(it, (StructuredData.parse(yaml, YAML).single() as Map<*, *>)["v"])
        }
    }

    @Test
    fun `reads plain YAML values by the 1_2 rules`() {
        assertEquals(
            """{"a":"no","b":"12:30","c":"2024-01-01","d":10,"e":15,"f":31,"g":"123","h":null}""",
            compact("a: no\nb: 12:30\nc: 2024-01-01\nd: 010\ne: 0o17\nf: 0x1F\ng: !!str 123\nh:\n"),
        )
    }

    @Test
    fun `keeps the precision of numbers`() {
        val numbers = listOf("12345678901234567890123", "0.1234567890123456789012345", "1.0", "-0.5", "1e400", "2.5E-7")
        val yaml = jsonToYaml(numbers.toString())

        assertEquals(false, "!!" in yaml, yaml)
        val parsed = StructuredData.parse(yaml, YAML).single() as List<*>
        assertEquals(numbers.map { BigDecimal(it) }, parsed.map { BigDecimal((it as NumberLiteral).text) })
    }

    @Test
    fun `expands aliases and merge keys`() {
        assertEquals(
            """{"base":{"x":1,"y":2},"item":{"y":3,"x":1}}""",
            compact("base: &b {x: 1, y: 2}\nitem:\n  <<: *b\n  y: 3\n"),
        )
    }

    @Test
    fun `rejects input that cannot be converted safely`() {
        listOf(
            "a: 1\na: 2",
            "&a [*a]",
            "? [x]\n: 1",
            "role: !Ref Role",
            "v: .inf",
            "v: .nan",
            "v: 1e99999999999",
        ).forEach { assertFailsWith<StructuredDataException>(it) { yamlToJson(it) } }
        listOf("", "{} {}", """{"a":1,"a":2}""", "[1,]", "{'a':1}", "[1").forEach {
            assertFailsWith<StructuredDataException>(it) { StructuredData.parse(it, JSON) }
        }
    }

    @Test
    fun `stops a document that expands without limit`() {
        val lines = (1..12).joinToString("\n") { i -> "a$i: &a$i [${(1..9).joinToString(",") { "*a${i - 1}" }}]" }

        assertFailsWith<StructuredDataException> { yamlToJson("a0: &a0 x\n$lines") }
    }

    @Test
    fun `reports where a problem is`() {
        val json = assertFailsWith<StructuredDataException> { StructuredData.parse("{\n  \"a\": x\n}", JSON) }
        val yaml = assertFailsWith<StructuredDataException> { StructuredData.parse("a: 1\nb: [1, 2\nc: 3", YAML) }

        assertEquals(2, json.line)
        assertEquals(3, yaml.line)
    }

    @Test
    fun `detects the format`() {
        assertEquals(YAML, StructuredData.detectFormat("{}", "a.yml"))
        assertEquals(JSON, StructuredData.detectFormat("a: 1", "a.JSON"))
        assertEquals(JSON, StructuredData.detectFormat("""{"a": 1}""", null))
        assertEquals(JSON, StructuredData.detectFormat("""{"a": 1,, }""", "notes.txt"))
        assertEquals(YAML, StructuredData.detectFormat("a: 1", null))
        assertEquals(YAML, StructuredData.detectFormat("{a: b}", null))
    }

    @Test
    fun `any string survives a round trip through YAML`() {
        val random = Random(7)
        val alphabet = " \t\n\r:#-?'\"\\{}[],&*!|>%@`~<=ab0.eé😀\u0085\u2028\u0001\uFEFF".codePoints().toArray()
        repeat(5000) {
            val text = buildString { repeat(random.nextInt(8)) { appendCodePoint(alphabet[random.nextInt(alphabet.size)]) } }
            val value = mapOf(text to listOf(text, mapOf("k" to text)))
            val yaml = StructuredData.write(value, YAML)
            assertEquals<Any?>(value, StructuredData.parse(yaml, YAML).single(), yaml)
        }
    }
}
