package com.eonvault.developerutility.commands.impl

import com.eonvault.developerutility.commands.DeveloperUtilityCommandCategory
import com.eonvault.developerutility.commands.DeveloperUtilityCommandContext
import com.eonvault.developerutility.commands.DeveloperUtilityCommandDefinition
import com.eonvault.developerutility.commands.DeveloperUtilityCommandId
import com.eonvault.developerutility.commands.DeveloperUtilityCommandInput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandOutput
import com.eonvault.developerutility.data.StructuredData

class ValidateStructuredDataCommand : TextInputCommand(
    definition =
        DeveloperUtilityCommandDefinition(
            id = DeveloperUtilityCommandId.VALIDATE_STRUCTURED_DATA,
            displayName = "Validate Structured Data",
            description = "Validate JSON or YAML documents before use.",
            category = DeveloperUtilityCommandCategory.STRUCTURED_DATA,
        ),
) {
    override fun run(
        input: DeveloperUtilityCommandInput,
        context: DeveloperUtilityCommandContext,
    ): DeveloperUtilityCommandOutput {
        val format = StructuredData.detectFormat(input.text, input.fileName)
        val documents = StructuredData.parse(input.text, format, allowCustomTags = true)
        StructuredData.rejectPlainText(documents, format, input.fileName)
        return DeveloperUtilityCommandOutput(
            title = definition.displayName,
            message = "Valid $format.",
            details = if (documents.size > 1) "${documents.size} documents." else null,
        )
    }
}
