package com.mamxanh.app

import com.mamxanh.app.core.components.design.commerceProducts
import com.mamxanh.app.core.components.design.rigs.crucGlowEnvelope
import com.mamxanh.shared.data.sql.liveFocusSeconds
import com.mamxanh.shared.model.PlantRenderType
import com.mamxanh.shared.model.lifecycleProfile
import com.mamxanh.shared.model.lifecycleProfiles
import com.mamxanh.shared.model.plantSaleValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantDataDrivenThemeAndGlowTest {
    @Test
    fun allCatalogSpeciesCarryThemeDataAndValidRenderType() {
        val type2Ids = setOf("bamboo", "tideweaver", "crucible", "phoenix", "willow", "ferrovine", "pitcher", "parasol")
        val succulentBg = lifecycleProfile("succulent").theme.bgArgb
        for (profile in lifecycleProfiles) {
            assertTrue("Stage count positive for ${profile.id}", profile.stageCount > 0)
            assertNotEquals("Accent ARGB set for ${profile.id}", 0L, profile.theme.accentArgb)
            assertNotEquals("Deep ARGB set for ${profile.id}", 0L, profile.theme.deepArgb)
            if (profile.id in type2Ids) {
                assertEquals(PlantRenderType.MODULAR_SPRITE_RIG, profile.renderType)
                assertNotNull("Type 2 species ${profile.id} must have rigAssetDir", profile.rigAssetDir)
                assertNotEquals("New species ${profile.id} must have distinct theme bg", succulentBg, profile.theme.bgArgb)
            } else {
                assertEquals(PlantRenderType.MATTED_LAYERS, profile.renderType)
            }
        }
        assertEquals(12, lifecycleProfile("phoenix").stageCount)
        assertEquals(9, lifecycleProfile("willow").stageCount)
        assertEquals(9, lifecycleProfile("ferrovine").stageCount)
        assertEquals(6, lifecycleProfile("pitcher").stageCount)
        assertEquals(6, lifecycleProfile("parasol").stageCount)
    }

    @Test
    fun crucibleGlowEnvelopeSlowlyGlowsAndFadesOver3SecondsThenRests2Seconds() {
        // Starts faded at t = 0.0s
        assertEquals(0f, crucGlowEnvelope(0.0f), 1e-4f)
        // Smoothly rises at t = 0.75s to 0.5
        assertEquals(0.5f, crucGlowEnvelope(0.75f), 1e-3f)
        // Peaks smoothly at t = 1.5s
        assertEquals(1.0f, crucGlowEnvelope(1.5f), 1e-4f)
        // Smoothly fades at t = 2.25s to 0.5
        assertEquals(0.5f, crucGlowEnvelope(2.25f), 1e-3f)
        // Completely faded at t = 3.0s and stays faded for the full 2.0s rest gap (3.0s..5.0s)
        assertEquals(0f, crucGlowEnvelope(3.0f), 1e-4f)
        assertEquals(0f, crucGlowEnvelope(3.5f), 1e-4f)
        assertEquals(0f, crucGlowEnvelope(4.5f), 1e-4f)
        assertEquals(0f, crucGlowEnvelope(4.99f), 1e-4f)
        // Next cycle begins at t = 5.0s and peaks again at t = 6.5s
        assertEquals(0f, crucGlowEnvelope(5.0f), 1e-4f)
        assertEquals(1.0f, crucGlowEnvelope(6.5f), 1e-4f)
    }

    @Test
    fun shopSeedsAreSortedByPriceLowToHigh() {
        val prices = commerceProducts("seeds").map { it.price }
        assertTrue("Shop seeds should not be empty", prices.isNotEmpty())
        assertEquals("Shop seeds must be sorted by price low to high", prices.sorted(), prices)
    }

    @Test
    fun plantSaleValueIsQuarterBuyPriceTimesStage() {
        assertEquals(300, plantSaleValue(200, 6))
        assertEquals(2025, plantSaleValue(900, 9))
        assertEquals(13500, plantSaleValue(4500, 12))
        assertEquals(150, plantSaleValue(200, 3))
        assertEquals(0, plantSaleValue(0, 1))
    }

    @Test
    fun liveFocusSecondsTracksElapsedWithoutJumpingBackward() {
        // Running for 4s without DB TICK still reports exact live seconds (never stale 0s)
        assertEquals(4L, liveFocusSeconds(storedSeconds = 0L, target = 900L, state = "RUNNING", tick = 10_000L, elapsedNow = 14_200L))
        // Screen off for 15s while RUNNING advances full 15s (not clamped to 2s)
        assertEquals(25L, liveFocusSeconds(storedSeconds = 10L, target = 900L, state = "RUNNING", tick = 20_000L, elapsedNow = 35_500L))
        // Paused session stays frozen regardless of elapsed time
        assertEquals(25L, liveFocusSeconds(storedSeconds = 25L, target = 900L, state = "PAUSED", tick = 0L, elapsedNow = 95_000L))
        // Clamped cleanly at target
        assertEquals(900L, liveFocusSeconds(storedSeconds = 890L, target = 900L, state = "RUNNING", tick = 10_000L, elapsedNow = 50_000L))
    }
}
