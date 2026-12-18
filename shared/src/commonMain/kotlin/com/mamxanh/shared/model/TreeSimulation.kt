package com.mamxanh.shared.model

import com.mamxanh.shared.time.treeDateAt
import com.mamxanh.shared.time.treeMidnightAfter

/** Internal persistence/simulation state. Never copy neglect units into screen state. */
data class TreeSimulation(
    val plantedAt: Long,
    val zone: String,
    val at: Long,
    val growthUnits: Long = 0,
    val creditedDays: Int = 0,
    val day: String = "",
    val dayUnits: Long = 0,
    val wateredUntil: Long = 0,
    val lastWateredAt: Long = 0,
    val fertilizerId: String = "",
    val fertilizerEndsAt: Long = 0,
    val lastFertilizedAt: Long = 0,
    val neglectMillis: Long = 0,
    val state: TreeGrowthState = TreeGrowthState.GROWING,
    val maturedAt: Long = 0,
    val deathAt: Long = 0,
    val boosterEndsAt: List<Long> = emptyList(),
)

data class DailyTreeGrowth(
    val date: String,
    val units: Long,
    val credited: Boolean,
)

data class TreeSimulationResult(
    val value: TreeSimulation,
    val days: List<DailyTreeGrowth>,
)

fun simulateTree(
    input: TreeSimulation,
    profile: SpeciesLifecycleProfile,
    now: Long,
): TreeSimulationResult {
    if (now <= input.at || input.state == TreeGrowthState.DEAD)return TreeSimulationResult(input, emptyList())
    var s = input
    val days = linkedMapOf<String, DailyTreeGrowth>()

    fun matureIfReady() {
        if (s.state == TreeGrowthState.GROWING && s.growthUnits >= profile.finalUnits) {
            s = s.copy(state = TreeGrowthState.MATURE, maturedAt = s.at, growthUnits = profile.finalUnits)
        }
    }
    while (s.at < now && s.state != TreeGrowthState.DEAD) {
        val date = treeDateAt(s.at, s.zone)
        if (s.day != date)s = s.copy(day = date, dayUnits = 0)
        matureIfReady()
        val wet = s.at < s.wateredUntil
        val tier = FertilizerTier.fromId(s.fertilizerId)
        val activeBoosters = s.boosterEndsAt.count { it > s.at }
        val baseRate =
            if (tier != null && s.at < s.fertilizerEndsAt) {
                tier.rate.toLong()
            } else {
                1000L
            }
        val rate =
            if (wet && s.state == TreeGrowthState.GROWING) {
                baseRate + activeBoosters * SUNLIGHT_DEW_RATE_ADD
            } else {
                0L
            }
        var end = minOf(now, treeMidnightAfter(s.at, s.zone))
        if (wet)end = minOf(end, s.wateredUntil)
        if (s.fertilizerEndsAt > s.at)end = minOf(end, s.fertilizerEndsAt)
        s.boosterEndsAt.filter { it > s.at }.minOrNull()?.let { end = minOf(end, it) }
        if (!wet)end = minOf(end, s.at + (30 * DAY_MS - s.neglectMillis).coerceAtLeast(0))
        if (rate > 0) {
            fun crossing(units: Long) = s.at + (units + rate - 1) / rate
            if (s.dayUnits < GROWTH_DAY_UNITS) {
                end = minOf(end, crossing(GROWTH_DAY_UNITS - s.dayUnits))
            }
            val next = profile.stageThresholds.firstOrNull { it > s.growthUnits }
            if (next != null)end = minOf(end, crossing(next - s.growthUnits))
        }
        if (end <= s.at) {
            s = s.copy(state = TreeGrowthState.DEAD, deathAt = s.at, neglectMillis = 30 * DAY_MS)
            break
        }
        val elapsed = end - s.at
        val remainingToFinal = (profile.finalUnits - s.growthUnits).coerceAtLeast(0L)
        val added = minOf(elapsed * rate, remainingToFinal)
        val dayUnits = s.dayUnits + added
        val credit = if (s.dayUnits < GROWTH_DAY_UNITS && dayUnits >= GROWTH_DAY_UNITS)1 else 0
        s =
            s.copy(
                at = end,
                growthUnits = minOf(profile.finalUnits, s.growthUnits + added),
                dayUnits = dayUnits,
                creditedDays = s.creditedDays + credit,
                neglectMillis = if (wet)s.neglectMillis else minOf(30 * DAY_MS, s.neglectMillis + elapsed),
                boosterEndsAt = s.boosterEndsAt.filter { it > end },
            )
        if (added > 0)days[date] = DailyTreeGrowth(date, s.dayUnits, s.dayUnits >= GROWTH_DAY_UNITS)
        if (s.neglectMillis >= 30 * DAY_MS) {
            s = s.copy(state = TreeGrowthState.DEAD, deathAt = end)
        } else {
            matureIfReady()
        }
    }
    return TreeSimulationResult(s, days.values.toList())
}

fun treeStatus(
    s: TreeSimulation,
    p: SpeciesLifecycleProfile,
    freeStarter: Boolean,
): TreeStatus {
    val mature = s.state == TreeGrowthState.MATURE || s.maturedAt > 0
    val thresholds = p.stageThresholds
    val computed = thresholds.indexOfLast { it <= s.growthUnits }.coerceAtLeast(0)
    val maxGrowingIndex = (thresholds.size - 2).coerceAtLeast(0)
    val index = if (mature) (p.stageCount - 1).coerceAtLeast(0) else computed.coerceAtMost(maxGrowingIndex)
    val fraction =
        if (mature) {
            1f
        } else if (index + 1 < thresholds.size && thresholds[index + 1] > thresholds[index]) {
            (
                (s.growthUnits - thresholds[index]).toDouble() /
                    (thresholds[index + 1] - thresholds[index])
            ).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
    val cue =
        when {
            s.state == TreeGrowthState.DEAD -> CareCue.DEAD
            s.neglectMillis >= 24 * DAY_MS -> CareCue.CRITICAL
            s.neglectMillis >= 14 * DAY_MS -> CareCue.WILTING
            s.at >= s.wateredUntil -> CareCue.THIRSTY
            else -> CareCue.HEALTHY
        }
    val activeExpiries = s.boosterEndsAt.filter { it > s.at }.sorted()
    return TreeStatus(
        s.state,
        index,
        p.stageCount,
        fraction,
        s.creditedDays,
        p.requiredGrowthDays,
        s.wateredUntil,
        s.lastWateredAt,
        s.fertilizerId,
        s.fertilizerEndsAt,
        s.fertilizerEndsAt,
        cue,
        s.plantedAt,
        s.maturedAt,
        s.deathAt,
        if (freeStarter) 0 else plantSaleValue(p.seedPrice, index + 1),
        s.at,
        if (mature || s.state == TreeGrowthState.DEAD)0 else ((thresholds[index + 1] - s.growthUnits).coerceAtLeast(0) + 999) / 1000,
        activeExpiries.size,
        activeExpiries.firstOrNull() ?: 0L,
        activeExpiries,
        LiveTreeGrowthAnchor(
            speciesId = p.id,
            sampledAt = s.at,
            growthUnits = s.growthUnits,
            dayUnits = s.dayUnits,
            creditedDays = s.creditedDays,
            plantedAt = s.plantedAt,
            zone = s.zone,
            day = s.day,
            state = s.state,
            wateredUntil = s.wateredUntil,
            fertilizerId = s.fertilizerId,
            fertilizerEndsAt = s.fertilizerEndsAt,
            boosterEndsAt = activeExpiries,
            stageIndex = index,
            stageCount = p.stageCount,
            stageProgress = fraction,
            maturedAt = s.maturedAt,
            deathAt = s.deathAt,
        ),
    )
}
