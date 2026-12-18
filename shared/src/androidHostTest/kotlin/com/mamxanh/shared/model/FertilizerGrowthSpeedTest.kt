package com.mamxanh.shared.model

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FertilizerGrowthSpeedTest {
    @AfterTest
    fun resetFlag() {
        fullAccessTestSpeciesEnabled = false
    }

    @Test
    fun allFertilizerTiersIncreaseGrowthSpeedProportionallyWhileWatered() {
        val profile = lifecycleProfile("snake")
        val start = 1_700_000_000_000L // UTC 2023-11-14 22:13:20 -> use midnight-aligned UTC start
        val dayStart = 1_700_006_400_000L // 2023-11-15 00:00:00 UTC

        fun runFor(
            hours: Long,
            tier: FertilizerTier?,
        ): TreeSimulation {
            val initial =
                TreeSimulation(
                    plantedAt = dayStart,
                    zone = "UTC",
                    at = dayStart,
                    day = "2023-11-15",
                    wateredUntil = dayStart + 24 * HOUR_MS,
                    lastWateredAt = dayStart,
                    fertilizerId = tier?.itemId.orEmpty(),
                    fertilizerEndsAt = if (tier != null) dayStart + tier.hours * HOUR_MS else 0L,
                    lastFertilizedAt = if (tier != null) dayStart else 0L,
                )
            return simulateTree(initial, profile, dayStart + hours * HOUR_MS).value
        }

        // Over 4 hours (all 3 tiers active for the full window, well below 8h daily cap):
        val base4h = runFor(4, null)
        val basic4h = runFor(4, FertilizerTier.BASIC) // 1.1x for 4h
        val rich4h = runFor(4, FertilizerTier.RICH) // 1.2x for 6h
        val premium4h = runFor(4, FertilizerTier.PREMIUM) // 1.35x for 8h

        assertEquals(4 * HOUR_MS * 1000L, base4h.growthUnits)
        assertEquals(4 * HOUR_MS * 1100L, basic4h.growthUnits)
        assertEquals(4 * HOUR_MS * 1200L, rich4h.growthUnits)
        assertEquals(4 * HOUR_MS * 1350L, premium4h.growthUnits)

        assertTrue(basic4h.growthUnits > base4h.growthUnits)
        assertTrue(rich4h.growthUnits > basic4h.growthUnits)
        assertTrue(premium4h.growthUnits > rich4h.growthUnits)

        // Stage progress also increases proportionally
        val baseStatus = treeStatus(base4h, profile, freeStarter = false)
        val premiumStatus = treeStatus(premium4h, profile, freeStarter = false)
        assertTrue(premiumStatus.stageProgress > baseStatus.stageProgress)
        assertEquals(1.35, premiumStatus.stageProgress.toDouble() / baseStatus.stageProgress.toDouble(), 0.001)
    }

    @Test
    fun fertilizerReachesDailyCapFasterAndDoesNotExceedDailyCap() {
        val profile = lifecycleProfile("snake")
        val dayStart = 1_700_006_400_000L // 2023-11-15 00:00:00 UTC

        val unfertilized =
            TreeSimulation(
                plantedAt = dayStart,
                zone = "UTC",
                at = dayStart,
                day = "2023-11-15",
                wateredUntil = dayStart + 24 * HOUR_MS,
                lastWateredAt = dayStart,
            )
        val premium =
            unfertilized.copy(
                fertilizerId = FertilizerTier.PREMIUM.itemId,
                fertilizerEndsAt = dayStart + FertilizerTier.PREMIUM.hours * HOUR_MS,
                lastFertilizedAt = dayStart,
            )

        // At 6 hours: Premium (1.35x) already hits the 8h daily cap (8 / 1.35 = 5.926h) and earns 1 credited day,
        // while unfertilized is only at 6h (75% of daily cap, 0 credited days).
        val base6h = simulateTree(unfertilized, profile, dayStart + 6 * HOUR_MS).value
        val prem6h = simulateTree(premium, profile, dayStart + 6 * HOUR_MS).value

        assertEquals(6 * HOUR_MS * 1000L, base6h.growthUnits)
        assertEquals(0, base6h.creditedDays)

        assertEquals(GROWTH_DAY_UNITS, prem6h.growthUnits)
        assertEquals(1, prem6h.creditedDays)

        // At 8 hours: both are capped at GROWTH_DAY_UNITS for the calendar day.
        val base8h = simulateTree(unfertilized, profile, dayStart + 8 * HOUR_MS).value
        val prem8h = simulateTree(premium, profile, dayStart + 8 * HOUR_MS).value
        assertEquals(GROWTH_DAY_UNITS, base8h.growthUnits)
        assertEquals(GROWTH_DAY_UNITS, prem8h.growthUnits)
    }

    @Test
    fun fertilizerWithoutWaterDoesNotGrow() {
        val profile = lifecycleProfile("snake")
        val dayStart = 1_700_006_400_000L
        val dryFertilized =
            TreeSimulation(
                plantedAt = dayStart,
                zone = "UTC",
                at = dayStart,
                day = "2023-11-15",
                wateredUntil = 0L,
                fertilizerId = FertilizerTier.PREMIUM.itemId,
                fertilizerEndsAt = dayStart + 8 * HOUR_MS,
                lastFertilizedAt = dayStart,
            )
        val after = simulateTree(dryFertilized, profile, dayStart + 4 * HOUR_MS).value
        assertEquals(0L, after.growthUnits)
    }

    @Test
    fun fullAccessFiveMinutePlantProgressesFasterWithFertilizerButAgeFloorStillHoldsMaturity() {
        fullAccessTestSpeciesEnabled = true
        val profile = lifecycleProfile(FULL_ACCESS_TEST_SPECIES_ID)
        val dayStart = 1_700_006_400_000L
        val base =
            TreeSimulation(
                plantedAt = dayStart,
                zone = "UTC",
                at = dayStart,
                day = "2023-11-15",
                wateredUntil = dayStart + 8 * HOUR_MS,
                lastWateredAt = dayStart,
            )
        val prem =
            base.copy(
                fertilizerId = FertilizerTier.PREMIUM.itemId,
                fertilizerEndsAt = dayStart + 8 * HOUR_MS,
                lastFertilizedAt = dayStart,
            )

        // At 3 minutes (180s): unfertilized is 60%, Premium is 81% (1.35x faster)
        val base3m = treeStatus(simulateTree(base, profile, dayStart + 180_000L).value, profile, false)
        val prem3m = treeStatus(simulateTree(prem, profile, dayStart + 180_000L).value, profile, false)
        assertEquals(60, base3m.percentage)
        assertEquals(81, prem3m.percentage)

        // At 4 minutes (240s): Premium has reached 100% growthUnits (240 * 1.35 = 324s > 300s),
        // but customMinimumAgeMillis = 5 min still keeps state = GROWING until 5m!
        val prem4m = simulateTree(prem, profile, dayStart + 240_000L).value
        assertEquals(profile.finalUnits, prem4m.growthUnits)
        assertEquals(TreeGrowthState.GROWING, prem4m.state)

        // At 5 minutes (300s): matures
        val prem5m = simulateTree(prem, profile, dayStart + 300_000L).value
        assertEquals(TreeGrowthState.MATURE, prem5m.state)
    }

    @Test
    fun fertilizerIsReusableOnceActiveDurationExpiresWithout24hCooldown() {
        val profile = lifecycleProfile("snake")
        val dayStart = 1_700_006_400_000L
        val fertilized =
            TreeSimulation(
                plantedAt = dayStart,
                zone = "UTC",
                at = dayStart,
                day = "2023-11-15",
                wateredUntil = dayStart + 12 * HOUR_MS,
                lastWateredAt = dayStart,
                fertilizerId = FertilizerTier.BASIC.itemId,
                fertilizerEndsAt = dayStart + FertilizerTier.BASIC.hours * HOUR_MS, // +4h
                lastFertilizedAt = dayStart,
            )

        // At +3h (active duration still running): cannot fertilize yet
        val at3h = simulateTree(fertilized, profile, dayStart + 3 * HOUR_MS).value
        val status3h = treeStatus(at3h, profile, freeStarter = false)
        assertEquals(false, status3h.canFertilize)

        // At +4h (active duration expired, well before 24h): immediately reusable!
        val at4h = simulateTree(fertilized, profile, dayStart + 4 * HOUR_MS).value
        val status4h = treeStatus(at4h, profile, freeStarter = false)
        assertEquals(true, status4h.canFertilize)
    }

    @Test
    fun sunlightDewStacksAdditivelyWithPremiumFertilizerAndReducesGrowthTime() {
        val profile = lifecycleProfile("snake")
        val dayStart = 1_700_006_400_000L
        val dewEnd1 = dayStart + 4 * HOUR_MS
        val dewEnd2 = dayStart + SUNLIGHT_DEW_HOURS * HOUR_MS
        val soloDew =
            TreeSimulation(
                plantedAt = dayStart,
                zone = "UTC",
                at = dayStart,
                day = "2023-11-15",
                wateredUntil = dayStart + 12 * HOUR_MS,
                lastWateredAt = dayStart,
                boosterEndsAt = listOf(dewEnd2), // 1.0x + 0.1x = 1.1x (1100)
            )
        val soloStatus = treeStatus(soloDew, profile, freeStarter = false)
        assertEquals(1100L, soloStatus.growthRateMillis)
        assertEquals("1.1×", soloStatus.growthMultiplierLabel)

        val stacked =
            TreeSimulation(
                plantedAt = dayStart,
                zone = "UTC",
                at = dayStart,
                day = "2023-11-15",
                wateredUntil = dayStart + 12 * HOUR_MS,
                lastWateredAt = dayStart,
                fertilizerId = FertilizerTier.PREMIUM.itemId, // 1.35x (1350)
                fertilizerEndsAt = dayStart + FertilizerTier.PREMIUM.hours * HOUR_MS,
                lastFertilizedAt = dayStart,
                boosterEndsAt = listOf(dewEnd2, dewEnd1), // 1.35x + 0.1x + 0.1x => 1.55x (1550)
            )

        // Over 1 hour: rate = 1350 + 100 + 100 = 1550 (1.55x normal speed)
        val after1h = simulateTree(stacked, profile, dayStart + HOUR_MS).value
        assertEquals(HOUR_MS * 1550L, after1h.growthUnits)

        val stackedStatus = treeStatus(stacked, profile, freeStarter = false)
        assertEquals(2, stackedStatus.activeBoosterCount)
        assertEquals(dewEnd1, stackedStatus.boosterEndsAt) // Option 2: soonest expiry first
        assertEquals(listOf(dewEnd1, dewEnd2), stackedStatus.activeBoosterExpiries)
        assertEquals(1550L, stackedStatus.growthRateMillis)
        assertEquals("1.55×", stackedStatus.growthMultiplierLabel)

        // After 4h, dewEnd1 expires -> drops cleanly to 1 stack (1.45x) and next expiry advances to dewEnd2
        val after4h = simulateTree(stacked, profile, dewEnd1).value
        val status4h = treeStatus(after4h, profile, freeStarter = false)
        assertEquals(1, status4h.activeBoosterCount)
        assertEquals(dewEnd2, status4h.boosterEndsAt)
        assertEquals(1450L, status4h.growthRateMillis)
        assertEquals("1.45×", status4h.growthMultiplierLabel)

        // Reaches full 8h daily cap (GROWTH_DAY_UNITS) in < 5h 18m (4h @ 1.55x + 1h15m @ 1.45x > 8h)
        val after5h18m = simulateTree(stacked, profile, dayStart + 5 * HOUR_MS + 18 * 60_000L).value
        assertEquals(GROWTH_DAY_UNITS, after5h18m.growthUnits)
        assertEquals(1, after5h18m.creditedDays)

        assertEquals("1.1×", formatGrowthMultiplier(1100L))
        assertEquals("1.35×", formatGrowthMultiplier(1350L))
        assertEquals("1.45×", formatGrowthMultiplier(1450L))
        assertEquals("1.55×", formatGrowthMultiplier(1550L))
        assertEquals("2×", formatGrowthMultiplier(2000L))
    }
}
