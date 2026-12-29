package com.eonvault.developerutility.commands

import com.eonvault.developerutility.commands.impl.AnalyzeLogsCommand
import com.eonvault.developerutility.commands.impl.ConvertStructuredDataCommand
import com.eonvault.developerutility.commands.impl.ValidateStructuredDataCommand
import com.eonvault.developerutility.notifications.DeveloperUtilityNotifier
import com.eonvault.developerutility.settings.DeveloperUtilitySettingsSnapshot
import com.eonvault.developerutility.settings.StructuredDataFormat
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CommandsTest {
    private fun run(
        command: DeveloperUtilityCommand,
        input: DeveloperUtilityCommandInput?,
    ) = command.execute(
        DeveloperUtilityCommandContext(
            project = null,
            source = "test",
            settings = DeveloperUtilitySettingsSnapshot(StructuredDataFormat.JSON, true, 200),
            input = input,
        ),
    )

    private fun succeed(
        command: DeveloperUtilityCommand,
        text: String,
        fileName: String? = null,
    ) = assertIs<DeveloperUtilityCommandResult.Success<DeveloperUtilityCommandOutput>>(
        run(command, DeveloperUtilityCommandInput(text, fileName)),
    ).value

    private fun fail(
        command: DeveloperUtilityCommand,
        input: DeveloperUtilityCommandInput?,
    ) = assertIs<DeveloperUtilityCommandResult.Failure>(run(command, input)).error

    @Test
    fun `convert opens the other format`() {
        val toYaml = succeed(ConvertStructuredDataCommand(), """{"a":1}""", "config.json").document
        val toJson = succeed(ConvertStructuredDataCommand(), "a: 1").document

        assertEquals(GeneratedDocument("config.yaml", "a: 1\n"), toYaml)
        assertEquals(GeneratedDocument("converted.json", "{\n  \"a\" : 1\n}\n"), toJson)
    }

    @Test
    fun `the README example is accurate`() {
        val json = """{"name": "orders", "ports": [8080, 8443], "enabled": true}"""

        assertEquals(
            "name: orders\nports:\n- 8080\n- 8443\nenabled: true\n",
            succeed(ConvertStructuredDataCommand(), json, "orders.json").document?.content,
        )
    }

    @Test
    fun `convert refuses several documents and validate counts them`() {
        val text = "a: 1\n---\nb: 2\n"

        assertContains(fail(ConvertStructuredDataCommand(), DeveloperUtilityCommandInput(text)).message, "2 YAML documents")
        assertEquals("2 documents.", succeed(ValidateStructuredDataCommand(), text).details)
        assertEquals("Valid YAML.", succeed(ValidateStructuredDataCommand(), "role: !Ref Role").message)
    }

    @Test
    fun `validate reports the line in the file, not in the selection`() {
        val error = fail(ValidateStructuredDataCommand(), DeveloperUtilityCommandInput("{\n\"a\": x}", "a.json", firstLine = 10))

        assertEquals(DeveloperUtilityErrorCode.VALIDATION_FAILED, error.code)
        assertContains(error.message, "Line 11, column")
    }

    @Test
    fun `missing text is explained`() {
        listOf(null, DeveloperUtilityCommandInput(" \n")).forEach {
            assertEquals("There is no text to work on.", fail(AnalyzeLogsCommand(), it).message)
        }
    }

    @Test
    fun `analyze logs opens a report`() {
        val output = succeed(AnalyzeLogsCommand(), "ERROR a\nERROR b")

        assertEquals("2 ERROR", output.details)
        assertEquals("log-analysis.txt", output.document?.fileName)
    }

    @Test
    fun `results have names that can be told apart`() {
        assertEquals("server-analysis.txt", succeed(AnalyzeLogsCommand(), "ERROR a", "server.log").document?.fileName)

        val document = GeneratedDocument("sample.yaml", "a: 1\n")
        assertEquals(document, document.withUniqueName(setOf("sample.json")))
        assertEquals("sample (2).yaml", document.withUniqueName(setOf("sample.yaml")).fileName)
        assertEquals("sample (3).yaml", document.withUniqueName(setOf("sample.yaml", "sample (2).yaml")).fileName)
        assertEquals("notes (2)", GeneratedDocument("notes", "").withUniqueName(setOf("notes")).fileName)
    }

    @Test
    fun `running a command on its own result again and again keeps names short`() {
        fun namesAfterRepeating(
            command: DeveloperUtilityCommand,
            first: GeneratedDocument,
        ): List<String> {
            val tabs = mutableListOf(first)
            repeat(6) {
                val result = succeed(command, tabs.last().content, tabs.last().fileName).document!!
                tabs += result.withUniqueName(tabs.map { it.fileName }.toSet())
            }
            return tabs.map { it.fileName }
        }

        assertEquals(
            listOf(
                "sample.json",
                "sample.yaml",
                "sample (2).json",
                "sample (2).yaml",
                "sample (3).json",
                "sample (3).yaml",
                "sample (4).json",
            ),
            namesAfterRepeating(ConvertStructuredDataCommand(), GeneratedDocument("sample.json", "{\"a\": 1}")),
        )
        assertEquals(
            listOf("server.log", "server-analysis.txt") + (2..6).map { "server-analysis ($it).txt" },
            namesAfterRepeating(AnalyzeLogsCommand(), GeneratedDocument("server.log", "ERROR a")),
        )
    }

    @Test
    fun `notifications escape text and break lines`() {
        assertEquals("a &lt;b&gt;<br>c", DeveloperUtilityNotifier.toHtml("a <b>", "c"))
    }
}
