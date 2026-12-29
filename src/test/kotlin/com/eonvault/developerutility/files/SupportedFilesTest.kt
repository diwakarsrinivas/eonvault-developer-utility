package com.eonvault.developerutility.files

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SupportedFilesTest {
    @Test
    fun `offers only the files the commands are made for`() {
        listOf("config.json", "deploy.yaml", "deploy.yml", "server.log", "DATA.JSON", "app.2026-01-02.log").forEach {
            assertTrue(SupportedFiles.isSupported(it), it)
        }
        listOf("Main.kt", "photo.png", "notes.txt", "config.json.bak", "json", "Makefile", "").forEach {
            assertFalse(SupportedFiles.isSupported(it), it)
        }
    }
}
