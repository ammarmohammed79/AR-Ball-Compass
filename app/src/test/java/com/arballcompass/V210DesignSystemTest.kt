package com.arballcompass

import com.arballcompass.data.CompassBackupSerializer
import com.arballcompass.model.CompassSettings
import com.arballcompass.ui.theme.M3ExpressiveConfig
import com.arballcompass.ui.theme.M3ExpressiveMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V210DesignSystemTest {

    @Test
    fun concentricCornerMathRespectsOuterMinusPaddingAndFallback() {
        // 28dp outer dock with 8dp padding -> 20dp inner radius
        assertEquals(20f, M3ExpressiveMath.computeConcentricRadiusDp(28f, 8f, concentricEnabled = true), 0.01f)
        // Clamped to minInnerDp (8dp)
        assertEquals(8f, M3ExpressiveMath.computeConcentricRadiusDp(12f, 10f, concentricEnabled = true), 0.01f)
        // When optional #8 Concentric Corners is OFF -> uniform 12dp fallback
        assertEquals(12f, M3ExpressiveMath.computeConcentricRadiusDp(28f, 8f, concentricEnabled = false), 0.01f)
    }

    @Test
    fun eightPointGridSnapping() {
        assertEquals(4, M3ExpressiveMath.snapTo8ptGrid(2))
        assertEquals(8, M3ExpressiveMath.snapTo8ptGrid(7))
        assertEquals(16, M3ExpressiveMath.snapTo8ptGrid(14))
        assertEquals(24, M3ExpressiveMath.snapTo8ptGrid(22))
    }

    @Test
    fun expressiveConfigMapsAllSevenOptionalPrinciplesFromSettings() {
        val custom = CompassSettings(
            concentricCornersEnabled = false,
            expressiveSpringMotion = false,
            tabularNumbersEnabled = false,
            adaptiveEdgeScrim = false,
            progressiveDisclosureMode = true,
            edgeToEdgeThumbZone = false,
            microHapticsEnabled = false
        )
        val cfg = M3ExpressiveConfig.fromSettings(custom)
        assertFalse(cfg.concentricCorners)
        assertFalse(cfg.springMotion)
        assertFalse(cfg.tabularNumbers)
        assertNull(cfg.numericFeatureSettings)
        assertFalse(cfg.adaptiveEdgeScrim)
        assertTrue(cfg.progressiveDisclosure)
        assertFalse(cfg.edgeToEdgeThumbZone)
        assertFalse(cfg.microHaptics)

        val defaultCfg = M3ExpressiveConfig.fromSettings(CompassSettings())
        assertEquals("tnum", defaultCfg.numericFeatureSettings)
        assertTrue(defaultCfg.concentricCorners)
        assertTrue(defaultCfg.springMotion)
    }

    @Test
    fun backupSerializerPreservesOptionalPrinciples8Through14() {
        val settings = CompassSettings(
            concentricCornersEnabled = false,
            expressiveSpringMotion = false,
            tabularNumbersEnabled = true,
            adaptiveEdgeScrim = false,
            progressiveDisclosureMode = true,
            edgeToEdgeThumbZone = false,
            microHapticsEnabled = true
        )
        val json = CompassBackupSerializer.exportToJson(settings, "2.1.0")
        val restored = CompassBackupSerializer.importFromJson(json).getOrThrow().settings
        assertFalse(restored.concentricCornersEnabled)
        assertFalse(restored.expressiveSpringMotion)
        assertTrue(restored.tabularNumbersEnabled)
        assertFalse(restored.adaptiveEdgeScrim)
        assertTrue(restored.progressiveDisclosureMode)
        assertFalse(restored.edgeToEdgeThumbZone)
        assertTrue(restored.microHapticsEnabled)
    }
}
