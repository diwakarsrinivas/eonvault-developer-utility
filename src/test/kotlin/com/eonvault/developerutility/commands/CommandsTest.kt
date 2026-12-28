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
    fun `notifications escape text and break lines`() {
        assertEquals("a &lt;b&gt;<br>c", DeveloperUtilityNotifier.toHtml("a <b>", "c"))
    }
}
