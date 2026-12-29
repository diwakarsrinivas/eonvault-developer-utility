package com.eonvault.developerutility.personas

import com.eonvault.developerutility.commands.DeveloperUtilityCommandContext
import com.eonvault.developerutility.commands.DeveloperUtilityCommandId
import com.eonvault.developerutility.commands.DeveloperUtilityCommandInput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandOutput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandRegistry
import com.eonvault.developerutility.commands.DeveloperUtilityCommandResult
import com.eonvault.developerutility.commands.GeneratedDocument
import com.eonvault.developerutility.settings.DeveloperUtilitySettingsSnapshot
import com.eonvault.developerutility.settings.StructuredDataFormat
import com.intellij.openapi.project.Project
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** Each test follows one kind of user through a whole task. All data is made up. */
class PersonaTest {
    private val registry = DeveloperUtilityCommandRegistry()

    // The registry only checks that a project is open, and there is no running IDE to open one.
    private val openProject =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(Project::class.java)) { _, _, _ -> null } as Project

    private fun run(
        id: DeveloperUtilityCommandId,
        input: DeveloperUtilityCommandInput?,
    ) = registry.execute(
        id,
        DeveloperUtilityCommandContext(
            project = openProject,
            source = "persona",
            settings = DeveloperUtilitySettingsSnapshot(StructuredDataFormat.JSON, true, 200),
            input = input,
        ),
    )

    private fun succeed(
        id: DeveloperUtilityCommandId,
        text: String,
        fileName: String,
    ) = assertIs<DeveloperUtilityCommandResult.Success<DeveloperUtilityCommandOutput>>(
        run(id, DeveloperUtilityCommandInput(text, fileName)),
    ).value

    private fun fail(
        id: DeveloperUtilityCommandId,
        input: DeveloperUtilityCommandInput?,
    ) = assertIs<DeveloperUtilityCommandResult.Failure>(run(id, input)).error

    private fun convert(file: GeneratedDocument): GeneratedDocument =
        assertNotNull(succeed(DeveloperUtilityCommandId.CONVERT_STRUCTURED_DATA, file.content, file.fileName).document)

    @Test
    fun `backend developer converts a nested config to YAML and back`() {
        val original =
            GeneratedDocument(
                "service.json",
                """
                {
                  "service" : {
                    "name" : "orders",
                    "version" : "1.10",
                    "country" : "no",
                    "accountId" : 12345678901234567890,
                    "taxRate" : 0.10,
                    "enabled" : true,
                    "owner" : null
                  },
                  "database" : {
                    "url" : "jdbc:postgresql://db.example.com:5432/orders?ssl=true",
                    "zipCode" : "00123",
                    "greeting" : "line one\nline two # not a comment",
                    "options" : { }
                  }
                }

                """.trimIndent(),
            )

        val yaml = convert(original)

        assertEquals("service.yaml", yaml.fileName)
        assertContains(yaml.content, "  name: orders\n")
        assertContains(yaml.content, "  accountId: 12345678901234567890\n")
        assertEquals(original, convert(yaml))
    }

    @Test
    fun `DevOps engineer finds the mistake in a Kubernetes file`() {
        val validate = DeveloperUtilityCommandId.VALIDATE_STRUCTURED_DATA
        val manifest =
            """
            apiVersion: v1
            kind: ConfigMap
            metadata:
              name: orders
            ---
            apiVersion: apps/v1
            kind: Deployment
            spec:
              replicas: 2
              strategy: RollingUpdate
            ---
            apiVersion: v1
            kind: Service
            """.trimIndent()

        val valid = succeed(validate, manifest, "orders.yaml")
        assertEquals("Valid YAML.", valid.message)
        assertEquals("3 documents.", valid.details)

        val broken = manifest.replace("  strategy: RollingUpdate", "  replicas: 3")
        assertEquals(
            "Line 10, column 3: Duplicate key 'replicas'.",
            fail(validate, DeveloperUtilityCommandInput(broken, "orders.yaml")).message,
        )

        // The same mistake, with only the Deployment selected in the editor.
        val selection = broken.split("---\n")[1]
        assertEquals(
            "Line 10, column 3: Duplicate key 'replicas'.",
            fail(validate, DeveloperUtilityCommandInput(selection, "orders.yaml", firstLine = 6)).message,
        )
    }

    @Test
    fun `support engineer summarizes a large log with stack traces`() {
        val requests = 2_000
        val log =
            (1..requests).joinToString("\n") { id ->
                val time = "2026-01-02 10:%02d:%02d".format(id / 60, id % 60)
                """
                $time INFO  Request $id started
                $time ERROR Request $id failed after ${id * 3} ms
                java.net.SocketTimeoutException: Read timed out
                    at com.example.orders.Client.send(Client.java:41)
                    at com.example.orders.ErrorHandler.handle(ErrorHandler.java:12)
                Caused by: java.io.IOException: Connection reset
                """.trimIndent()
            }

        val output = succeed(DeveloperUtilityCommandId.ANALYZE_LOGS, log, "orders.log")

        assertEquals("Analyzed 12000 lines.", output.message)
        assertEquals("2000 ERROR, 2000 INFO", output.details)
        val report = assertNotNull(output.document).content
        assertContains(report, "First timestamp: 2026-01-02 10:00:01\n")
        assertContains(report, "Last timestamp:  2026-01-02 10:33:20\n")
        assertContains(report, "2000x  java.net.SocketTimeoutException  (first on line 3)")
        assertContains(report, "2000x  java.io.IOException  (first on line 6)")
        assertContains(report, "2000x  ERROR Request # failed after # ms  (first on line 2)")
    }

    @Test
    fun `first-time user gets help instead of a crash`() {
        DeveloperUtilityCommandId.values().forEach { id ->
            listOf(null, DeveloperUtilityCommandInput(""), DeveloperUtilityCommandInput(" \n\t")).forEach { input ->
                val error = fail(id, input)
                assertEquals("There is no text to work on.", error.message)
                assertContains(assertNotNull(error.details), "Open a file or select some text")
            }
        }

        val notALog = succeed(DeveloperUtilityCommandId.ANALYZE_LOGS, "Buy milk\nCall Sam", "notes.txt")
        assertEquals("No log levels found.", notALog.details)

        val wrongFiles = mapOf("Main.kt" to "fun main() {\n    println(\"hi\")\n}\n", "notes.txt" to "Buy milk\nCall Sam\n")
        val dataCommands =
            listOf(DeveloperUtilityCommandId.VALIDATE_STRUCTURED_DATA, DeveloperUtilityCommandId.CONVERT_STRUCTURED_DATA)
        wrongFiles.forEach { (name, text) ->
            dataCommands.forEach { id ->
                assertEquals("This doesn't look like JSON or YAML.", fail(id, DeveloperUtilityCommandInput(text, name)).message)
            }
        }
        // Real data in a file with another extension, and a lone string in a YAML file, still work.
        dataCommands.forEach { id ->
            succeed(id, "name: orders\n", "notes.txt")
            succeed(id, "- milk\n- bread\n", "notes.txt")
            succeed(id, "just a string\n", "value.yaml")
        }

        val unfinished = DeveloperUtilityCommandInput("{\n  \"name\": \n}", "settings.json")
        assertContains(fail(DeveloperUtilityCommandId.CONVERT_STRUCTURED_DATA, unfinished).message, "Line 3, column")
    }
}
