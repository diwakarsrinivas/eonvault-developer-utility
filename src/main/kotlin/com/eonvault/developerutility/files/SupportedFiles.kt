package com.eonvault.developerutility.files

/** The files that Open File offers. The commands also work on any other file that is already open. */
object SupportedFiles {
    private val extensions = setOf("json", "yaml", "yml", "log")

    fun isSupported(fileName: String): Boolean = fileName.substringAfterLast('.', "").lowercase() in extensions
}
