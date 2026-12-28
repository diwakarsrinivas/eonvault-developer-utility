package com.eonvault.developerutility.commands.impl

import com.eonvault.developerutility.commands.DeveloperUtilityCommand
import com.eonvault.developerutility.commands.DeveloperUtilityCommandContext
import com.eonvault.developerutility.commands.DeveloperUtilityCommandDefinition
import com.eonvault.developerutility.commands.DeveloperUtilityCommandInput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandOutput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandResult
import com.eonvault.developerutility.commands.ValidationError
import com.eonvault.developerutility.data.StructuredDataException

abstract class TextInputCommand(
    final override val definition: DeveloperUtilityCommandDefinition,
) : DeveloperUtilityCommand {
    final override fun execute(context: DeveloperUtilityCommandContext): DeveloperUtilityCommandResult<DeveloperUtilityCommandOutput> {
        val input = context.input
        if (input == null || input.text.isBlank()) {
            return DeveloperUtilityCommandResult.Failure(
                ValidationError(
                    message = "There is no text to work on.",
                    details = "Open a file or select some text, then run ${definition.displayName} again.",
                ),
            )
        }
        return try {
            DeveloperUtilityCommandResult.Success(run(input, context))
        } catch (e: StructuredDataException) {
            DeveloperUtilityCommandResult.Failure(ValidationError(message = describe(e, input)))
        }
    }

    protected abstract fun run(
        input: DeveloperUtilityCommandInput,
        context: DeveloperUtilityCommandContext,
    ): DeveloperUtilityCommandOutput

    private fun describe(
        problem: StructuredDataException,
        input: DeveloperUtilityCommandInput,
    ): String {
        val line = problem.line ?: return problem.reason
        return "Line ${line + input.firstLine - 1}, column ${problem.column}: ${problem.reason}"
    }
}
