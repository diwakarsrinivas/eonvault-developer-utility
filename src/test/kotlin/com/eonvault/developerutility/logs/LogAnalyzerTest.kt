package com.eonvault.developerutility.logs

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class LogAnalyzerTest {
    private val log =
        """
        2026-01-02 10:00:00,123 INFO  Started in 512 ms
        2026-01-02 10:00:01,000 ERROR Request 41 failed
        java.lang.IllegalStateException: closed
            at com.acme.Service.run(Service.java:12)
            at com.acme.ErrorHandler.call(ErrorHandler.java:9)
        2026-01-02 10:00:02,000 ERROR Request 42 failed

        [warning] disk is almost full
        level=info msg="retry after ERROR"
        """.trimIndent()

    @Test
    fun `summarizes levels, times, exceptions and repeats`() {
        val summary = LogAnalyzer.analyze(log)

        assertEquals(8, summary.totalLines)
        assertEquals("2026-01-02 10:00:00,123", summary.firstTimestamp)
        assertEquals("2026-01-02 10:00:02,000", summary.lastTimestamp)
        assertEquals(listOf(LogPattern("java.lang.IllegalStateException", 1, 3)), summary.exceptions)
        assertEquals(LogPattern("ERROR Request # failed", 2, 2), summary.problems.first())
        assertEquals(listOf("ERROR Request # failed"), summary.repeated.map { it.text })
        assertEquals(mapOf(LogLevel.ERROR to 2, LogLevel.WARN to 1, LogLevel.INFO to 2), summary.levelCounts)
    }

    @Test
    fun `finds the errors in a Unity log and ignores fields named like a level`() {
        val summary =
            LogAnalyzer.analyze(
                """
                [Example::Channel] Connected to: "Client" at "2026-01-02T11:55:12.1590265Z"
                Player connection [100] * "[IP] 192.0.2.1 [Port] 0 [Debug] 1 [PackageName] Editor"
                [Example::Client] Error: Handshake reported an error:
                    ResponseCode: 505
                [Example::Module] Error: Failed to handshake
                Assets/Player.cs(12,5): error CS0103: The name 'x' does not exist
                Assets/Player.cs(14,9): warning CS0168: The variable 'y' is never used
                debug: false
                This text mentions an error: nothing more
                """.trimIndent(),
            )

        assertEquals(mapOf(LogLevel.ERROR to 3, LogLevel.WARN to 1), summary.levelCounts)
        assertEquals(mapOf(LogLevel.ERROR to 3, LogLevel.WARN to 7), summary.levelFirstLines)
        val report = LogReport.render(summary, 200)
        assertContains(report, "ERROR  3  (first on line 3)")
        assertContains(report, "Lines without a level: 5 of 9")
    }

    @Test
    fun `report respects the entry limit`() {
        val report = LogReport.render(LogAnalyzer.analyze(log), 1)

        assertContains(report, "2x  ERROR Request # failed  (first on line 2)")
        assertContains(report, "... and 1 more")
    }

    @Test
    fun `text without levels is not an error`() {
        assertContains(LogReport.render(LogAnalyzer.analyze("hello\nworld"), 5), "No log levels found.")
    }
}
