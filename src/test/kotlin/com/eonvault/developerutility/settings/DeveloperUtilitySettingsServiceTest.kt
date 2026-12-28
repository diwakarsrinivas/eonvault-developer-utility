package com.eonvault.developerutility.settings

import com.intellij.openapi.util.JDOMUtil
import com.intellij.util.xmlb.XmlSerializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeveloperUtilitySettingsServiceTest {
    @Test
    fun `service exposes stable default settings`() {
        val service = DeveloperUtilitySettingsService()

        val settings = service.currentSettings()

        assertEquals(StructuredDataFormat.JSON, settings.defaultStructuredDataFormat)
        assertTrue(settings.persistLastCommandInput)
        assertEquals(200, settings.logAnalysisPreviewLineLimit)
    }

    @Test
    fun `service normalizes invalid persisted values`() {
        val service = DeveloperUtilitySettingsService()
        service.loadState(
            DeveloperUtilitySettingsState(
                defaultStructuredDataFormat = "INVALID",
                persistLastCommandInput = false,
                logAnalysisPreviewLineLimit = "0",
            ),
        )

        val settings = service.currentSettings()

        assertEquals(StructuredDataFormat.JSON, settings.defaultStructuredDataFormat)
        assertEquals(false, settings.persistLastCommandInput)
        assertEquals(1, settings.logAnalysisPreviewLineLimit)
    }

    @Test
    fun `one unreadable saved value keeps the others`() {
        val saved =
            """
            <DeveloperUtilitySettingsState>
              <option name="defaultStructuredDataFormat" value="YAML" />
              <option name="logAnalysisPreviewLineLimit" value="abc" />
            </DeveloperUtilitySettingsState>
            """.trimIndent()
        val service = DeveloperUtilitySettingsService()

        service.loadState(XmlSerializer.deserialize(JDOMUtil.load(saved), DeveloperUtilitySettingsState::class.java))

        assertEquals(StructuredDataFormat.YAML, service.currentSettings().defaultStructuredDataFormat)
        assertEquals(200, service.currentSettings().logAnalysisPreviewLineLimit)
    }

    @Test
    fun `settings survive being saved and loaded`() {
        val snapshot = DeveloperUtilitySettingsSnapshot(StructuredDataFormat.YAML, false, 25)
        val source = DeveloperUtilitySettingsService().apply { updateSettings(snapshot) }
        val target = DeveloperUtilitySettingsService()

        val xml = XmlSerializer.serialize(source.state)
        target.loadState(XmlSerializer.deserialize(xml, DeveloperUtilitySettingsState::class.java))

        assertEquals(snapshot, target.currentSettings())
    }
}
