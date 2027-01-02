package com.arballcompass

import com.arballcompass.data.CompassBackupSerializer
import com.arballcompass.model.AppLanguage
import com.arballcompass.model.CompassSettings
import com.arballcompass.model.DockStyle
import com.arballcompass.ui.AppLocalization
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V220DockStylesTest {

    @Test
    fun allTenDockStylesHaveUniqueCodesAndLabels() {
        val entries = DockStyle.entries
        assertEquals(10, entries.size)
        val expectedCodes = (1..10).map { "D$it" }
        assertEquals(expectedCodes, entries.map { it.code })
        assertEquals(10, entries.map { it.displayName }.toSet().size)
        assertEquals(10, entries.map { it.arabicName }.toSet().size)
        entries.forEach { style ->
            assertTrue(style.displayName.isNotBlank())
            assertTrue(style.arabicName.isNotBlank())
        }
    }

    @Test
    fun defaultDockStyleIsSplitIsland() {
        assertEquals(DockStyle.SPLIT_ISLAND, CompassSettings().dockStyle)
    }

    @Test
    fun backupSerializerPreservesEveryDockStyle() {
        for (style in DockStyle.entries) {
            val original = CompassSettings(dockStyle = style)
            val json = CompassBackupSerializer.exportToJson(original, "2.2.0")
            val restored = CompassBackupSerializer.importFromJson(json).getOrThrow().settings
            assertEquals("Round-trip failed for ${style.code}", style, restored.dockStyle)
        }
    }

    @Test
    fun dockStyleHeadersLocalizedAcrossAllLanguages() {
        for (lang in AppLanguage.entries) {
            if (lang == AppLanguage.ENGLISH || lang == AppLanguage.ARABIC) continue
            val dockHeader = AppLocalization.translate(lang, "QUICK DOCK DESIGN STYLE")
            val optHeader = AppLocalization.translate(lang, "EXPRESSIVE DESIGN OPTIONS")
            assertTrue("Missing dock header for ${lang.isoCode}", dockHeader.isNotBlank())
            assertTrue("Missing options header for ${lang.isoCode}", optHeader.isNotBlank())
        }
    }
}
