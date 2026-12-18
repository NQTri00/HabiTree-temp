package com.mamxanh.shared.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LiveGrowthProjectionTest {
    private val fastProfile =
        SpeciesLifecycleProfile(
            id = "test_fast",
            tier = "STARTER",
            seedPrice = 0,
            stageCount = 2,
            minimumAgeDays = 0,
            requiredGrowthDays = 0,
            salePrice = 0,
            customFinalUnits = 300_000L * 1000L, // 5 minutes at 1x -> 1% every 3 seconds
            customMinimumAgeMillis = 0L,
        )

    private fun baseAnchor(
        speciesId: String = fastProfile.id,
        now: Long = 1_700_000_000_000L,
        growthUnits: Long = 0L,
        dayUnits: Long = 0L,
        state: TreeGrowthState = TreeGrowthState.GROWING,
        wateredUntil: Long = now + 4 * HOUR_MS,
        fertilizerId: String = "",
        fertilizerEndsAt: Long = 0L,
        boosterEndsAt: List<Long> = emptyList(),
        stageCount: Int = 2,
    ) = LiveTreeGrowthAnchor(
        speciesId = speciesId,
        sampledAt = now,
        growthUnits = growthUnits,
        dayUnits = dayUnits,
        creditedDays = 0,
        plantedAt = now,
        zone = "UTC",
        day = "2023-11-14",
        state = state,
        wateredUntil = wateredUntil,
        fertilizerId = fertilizerId,
        fertilizerEndsAt = fertilizerEndsAt,
        boosterEndsAt = boosterEndsAt,
        stageIndex = 0,
        stageCount = stageCount,
        stageProgress = 0f,
    )

    @Test
    fun fastTreeTicksPercentageAndSchedulesSmartWakeDelay() {
        val t0 = 1_700_000_000_000L
        val anchor = baseAnchor(now = t0)

        val at0 = projectLiveTreeGrowth(anchor, t0, fastProfile)
        assertEquals(0, at0.percentage)
        assertEquals(1, at0.stage)
        val delay = assertNotNull(at0.nextUpdateDelayMillis)
        // 1% of 5 min = 3,000 ms (+50ms cushion)
        assertTrue(delay in 3_000L..3_200L, "Expected ~3050ms wake delay, got $delay")

        // Advance by the scheduled delay -> percentage strictly increments to 1%!
        val atNext = projectLiveTreeGrowth(anchor, t0 + delay, fastProfile)
        assertEquals(1, atNext.percentage)
    }

    @Test
    fun slowProductionTreeSchedulesMinutesBetweenWakeups() {
        val t0 = 1_700_000_000_000L
        val cherry = lifecycleProfile("cherry")
        val anchor = baseAnchor(speciesId = "cherry", now = t0, stageCount = cherry.stageCount)

        val at0 = projectLiveTreeGrowth(anchor, t0)
        assertEquals(0, at0.percentage)
        val delay = assertNotNull(at0.nextUpdateDelayMillis)
        // Stage 1 is ~36,836,719,778 units (~10.23h) -> 1% is ~368 seconds (~6.1 min)!
        assertTrue(delay > 300_000L, "Expected >5 min sleep for slow tree, got $delay ms")

        // Simulate screen-off for 2 hours -> returning to screen jumps directly to ~19%
        val afterTwoHours = projectLiveTreeGrowth(anchor, t0 + 2 * HOUR_MS)
        assertEquals(19, afterTwoHours.percentage)
        assertTrue(afterTwoHours.percentage > at0.percentage)
    }

    @Test
    fun staticTreesScheduleZeroWakeups() {
        val t0 = 1_700_000_000_000L
        val thirsty = projectLiveTreeGrowth(baseAnchor(now = t0, wateredUntil = t0 - 1_000L), t0, fastProfile)
        assertNull(thirsty.nextUpdateDelayMillis)
        assertFalse(thirsty.watered)

        val mature = projectLiveTreeGrowth(baseAnchor(now = t0, state = TreeGrowthState.MATURE, growthUnits = fastProfile.finalUnits), t0, fastProfile)
        assertNull(mature.nextUpdateDelayMillis)
        assertTrue(mature.mature)
        assertEquals(100, mature.percentage)

        val dead = projectLiveTreeGrowth(baseAnchor(now = t0, state = TreeGrowthState.DEAD), t0, fastProfile)
        assertNull(dead.nextUpdateDelayMillis)
        assertTrue(dead.dead)
    }

    @Test
    fun fertilizerAndDewBoostLiveGrowthRateAndRespectExpiry() {
        val t0 = 1_700_000_000_000L
        // Premium fertilizer (1.35x) + 2 Sunlight Dews (+0.2x) = 1.55x!
        val anchor =
            baseAnchor(
                now = t0,
                fertilizerId = FertilizerTier.PREMIUM.itemId,
                fertilizerEndsAt = t0 + 60_000L,
                boosterEndsAt = listOf(t0 + 60_000L, t0 + 60_000L),
            )
        // After 60 seconds at 1.55x = 93 effective seconds out of 300s = 31%
        val at60s = projectLiveTreeGrowth(anchor, t0 + 60_000L, fastProfile)
        assertEquals(31, at60s.percentage)
    }

    @Test
    fun clockBackwardNeverProducesNegativeProgress() {
        val t0 = 1_700_000_000_000L
        val anchor = baseAnchor(now = t0, growthUnits = 150_000L * 1000L) // 50%
        val backwards = projectLiveTreeGrowth(anchor, t0 - 60_000L, fastProfile)
        assertEquals(50, backwards.percentage)
    }

    @Test
    fun heavyDewBoostContinuesPastDailyUnitsThresholdWithoutFreezing() {
        val t0 = 1_700_000_000_000L
        val snake = lifecycleProfile("snake")
        val stage2Start = snake.stageThresholds[1]
        val anchor =
            baseAnchor(
                speciesId = "snake",
                now = t0,
                growthUnits = stage2Start,
                dayUnits = GROWTH_DAY_UNITS, // Already past 8h daily credit threshold!
                fertilizerId = FertilizerTier.PREMIUM.itemId,
                fertilizerEndsAt = t0 + 8 * HOUR_MS,
                boosterEndsAt = List(520) { t0 + SUNLIGHT_DEW_HOURS * HOUR_MS },
                stageCount = snake.stageCount,
            )
        val at0 = projectLiveTreeGrowth(anchor, t0)
        assertNotNull(at0.nextUpdateDelayMillis)
        val after10m = projectLiveTreeGrowth(anchor, t0 + 10 * 60_000L)
        assertTrue(after10m.percentage > 50, "Expected >50% after 10m at 53.35x, got ${after10m.percentage}%")
        val after20m = projectLiveTreeGrowth(anchor, t0 + 20 * 60_000L)
        assertEquals(3, after20m.stage) // Crossed from Stage 2 into Stage 3!
    }
}
