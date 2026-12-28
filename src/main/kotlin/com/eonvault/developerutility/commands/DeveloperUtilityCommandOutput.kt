package com.eonvault.developerutility.commands

data class DeveloperUtilityCommandOutput(
    val title: String,
    val message: String,
    val details: String? = null,
    val document: GeneratedDocument? = null,
)

/** Text that opens in a new editor tab. */
data class GeneratedDocument(
    val fileName: String,
    val content: String,
)
