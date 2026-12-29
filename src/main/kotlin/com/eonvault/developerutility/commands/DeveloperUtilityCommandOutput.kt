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
) {
    /** Adds a number to the name if it is in [taken]: `a.yaml`, then `a-2.yaml`, then `a-3.yaml`. */
    fun withUniqueName(taken: Set<String>): GeneratedDocument {
        if (fileName !in taken) return this
        val extension = fileName.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
        val baseName = fileName.removeSuffix(extension)
        val name = generateSequence(2) { it + 1 }.map { "$baseName-$it$extension" }.first { it !in taken }
        return copy(fileName = name)
    }
}
