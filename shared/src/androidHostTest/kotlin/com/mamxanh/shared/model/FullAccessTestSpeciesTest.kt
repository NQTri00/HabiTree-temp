package com.mamxanh.shared.model

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FullAccessTestSpeciesTest {
    @AfterTest
    fun resetFlag() {
        fullAccessTestSpeciesEnabled = false
    }

    @Test
    fun productionCatalogExcludesUnanimatedSpeciesAndTestAnchor() {
        fullAccessTestSpeciesEnabled = false
        val ids = catalog.map { it.id }.toSet()
        val profileIds = lifecycleProfiles.map { it.id }.toSet()

        assertFalse("monstera" in ids)
        assertFalse("ficus" in ids)
        assertFalse(FULL_ACCESS_TEST_SPECIES_ID in ids)
        assertFalse("monstera" in profileIds)
        assertFalse("ficus" in profileIds)
        assertFalse(FULL_ACCESS_TEST_SPECIES_ID in profileIds)
        assertFalse("ferrovine" in ids)
        assertFalse("ferrovine" in profileIds)
        assertEquals(11, catalog.size)
        assertEquals(11, lifecycleProfiles.size)
    }

    @Test
    fun fullAccessTestAnchorHasZeroPriceOneStageAndFiveMinuteGrowth() {
        fullAccessTestSpeciesEnabled = true
        val species = catalog.firstOrNull { it.id == FULL_ACCESS_TEST_SPECIES_ID }
        val profile = lifecycleProfile(FULL_ACCESS_TEST_SPECIES_ID)

        assertTrue(species != null)
        assertEquals(0, species.price)
        assertEquals(0, profile.seedPrice)
        assertEquals(1, profile.stageCount)
        assertEquals(5 * 60_000L, profile.minimumAgeMillis)

        val start = 1_700_000_000_000L
        val planted =
            TreeSimulation(
                plantedAt = start,
                zone = "UTC",
                at = start,
                wateredUntil = start + 8 * HOUR_MS,
                lastWateredAt = start,
            )

        val halfway = simulateTree(planted, profile, start + 150_000L).value
        val halfwayStatus = treeStatus(halfway, profile, freeStarter = false)
        assertEquals(TreeGrowthState.GROWING, halfwayStatus.state)
        assertEquals(0, halfwayStatus.stageIndex)
        assertEquals(1, halfwayStatus.stageCount)
        assertEquals(50, halfwayStatus.percentage)

        val matured = simulateTree(halfway, profile, start + 300_000L).value
        val matureStatus = treeStatus(matured, profile, freeStarter = false)
        assertEquals(TreeGrowthState.MATURE, matureStatus.state)
        assertEquals(0, matureStatus.stageIndex)
        assertEquals(100, matureStatus.percentage)
    }
}
