package com.eonvault.developerutility.commands.impl

import com.eonvault.developerutility.commands.DeveloperUtilityCommandCategory
import com.eonvault.developerutility.commands.DeveloperUtilityCommandContext
import com.eonvault.developerutility.commands.DeveloperUtilityCommandDefinition
import com.eonvault.developerutility.commands.DeveloperUtilityCommandId
import com.eonvault.developerutility.commands.DeveloperUtilityCommandInput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandOutput
import com.eonvault.developerutility.commands.GeneratedDocument
import com.eonvault.developerutility.data.StructuredData
import com.eonvault.developerutility.data.StructuredDataException
import com.eonvault.developerutility.settings.StructuredDataFormat

class ConvertStructuredDataCommand : TextInputCommand(
    definition =
        DeveloperUtilityCommandDefinition(
            id = DeveloperUtilityCommandId.CONVERT_STRUCTURED_DATA,
            displayName = "Convert Structured Data",
            description = "Convert developer data between JSON and YAML.",
            category = DeveloperUtilityCommandCategory.STRUCTURED_DATA,
        ),
) {
    override fun run(
        input: DeveloperUtilityCommandInput,
        context: DeveloperUtilityCommandContext,
    ): DeveloperUtilityCommandOutput {
        val source = StructuredData.detectFormat(input.text, input.fileName)
        val target =
            when (source) {
                StructuredDataFormat.JSON -> StructuredDataFormat.YAML
                StructuredDataFormat.YAML -> StructuredDataFormat.JSON
            }
        val documents = StructuredData.parse(input.text, source)
        StructuredData.rejectPlainText(documents, source, input.fileName)
        if (documents.size > 1) {
            throw StructuredDataException("Found ${documents.size} YAML documents. Select one of them to convert it.")
        }
        val baseName = input.fileName?.substringBeforeLast('.')?.ifEmpty { null } ?: "converted"
        return DeveloperUtilityCommandOutput(
            title = definition.displayName,
            message = "Converted $source to $target.",
            document =
                GeneratedDocument(
                    fileName = "$baseName.${target.name.lowercase()}",
                    content = StructuredData.write(documents.single(), target),
                ),
        )
    }
}
