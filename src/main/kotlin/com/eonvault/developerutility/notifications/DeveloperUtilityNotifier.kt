package com.eonvault.developerutility.notifications

import com.eonvault.developerutility.commands.DeveloperUtilityCommandOutput
import com.eonvault.developerutility.commands.DeveloperUtilityCommandResult
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.StringUtil

object DeveloperUtilityNotifier {
    private const val NOTIFICATION_GROUP_ID = "eonvault.developer.utility.notifications"

    /** [commandName] is the title when the command fails. A result brings its own. */
    fun notify(
        project: Project?,
        commandName: String,
        result: DeveloperUtilityCommandResult<DeveloperUtilityCommandOutput>,
    ) {
        val notification =
            when (result) {
                is DeveloperUtilityCommandResult.Success ->
                    createNotification(
                        title = result.value.title,
                        message =
                            toHtml(result.value.message, result.value.details),
                        type = NotificationType.INFORMATION,
                    )

                is DeveloperUtilityCommandResult.Failure ->
                    createNotification(
                        title = commandName,
                        message =
                            toHtml(result.error.message, result.error.details),
                        type =
                            if (result.error.recoverable) {
                                NotificationType.WARNING
                            } else {
                                NotificationType.ERROR
                            },
                    )
            }

        notification.notify(project)
    }

    /** Notifications render HTML, so the text is escaped and needs `<br>` for a line break. */
    internal fun toHtml(
        message: String,
        details: String?,
    ): String =
        listOfNotNull(message, details)
            .joinToString("\n")
            .let(StringUtil::escapeXmlEntities)
            .replace("\n", "<br>")

    private fun createNotification(
        title: String,
        message: String,
        type: NotificationType,
    ) = NotificationGroupManager.getInstance()
        .getNotificationGroup(NOTIFICATION_GROUP_ID)
        .createNotification(title, message, type)
}
