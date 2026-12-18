package com.mamxanh.shared.model

import com.mamxanh.shared.time.treeMidnightAfter
import kotlin.math.ceil

const val MIN_LIVE_GROWTH_WAKE_MS = 1_000L

/**
 * Lightweight immutable snapshot of a tree's simulation anchor, enabling pure-math
 * real-time growth projection on screen with zero SQLite queries.
 */
data class LiveTreeGrowthAnchor(
    val speciesId: String,
    val sampledAt: Long,
    val growthUnits: Long,
    val dayUnits: Long,
    val creditedDays: Int,
    val plantedAt: Long,
    val zone: String,
    val day: String,
    val state: TreeGrowthState,
    val wateredUntil: Long,
    val fertilizerId: String,
    val fertilizerEndsAt: Long,
    val boosterEndsAt: List<Long>,
    val stageIndex: Int,
    val stageCount: Int,
    val stageProgress: Float,
    val maturedAt: Long = 0L,
    val deathAt: Long = 0L,
) {
    fun toSimulation(): TreeSimulation =
        TreeSimulation(
            plantedAt = plantedAt,
            zone = zone,
            at = sampledAt,
            growthUnits = growthUnits,
            creditedDays = creditedDays,
            day = day,
            dayUnits = dayUnits,
            wateredUntil = wateredUntil,
            fertilizerId = fertilizerId,
            fertilizerEndsAt = fertilizerEndsAt,
            state = state,
            maturedAt = maturedAt,
            deathAt = deathAt,
            boosterEndsAt = boosterEndsAt,
        )
}

/**
 * Projected display state for a tree at a specific wall-clock instant.
 * [nextUpdateDelayMillis] is null when the tree is not actively growing (mature, dead,
 * thirsty, or capped for the day without water past midnight), so callers schedule zero wakeups.
 */
data class LiveTreeGrowthDisplay(
    val stage: Int,
    val stageCount: Int,
    val stageProgress: Float,
    val percentage: Int,
    val mature: Boolean,
    val dead: Boolean,
    val watered: Boolean,
    val nextUpdateDelayMillis: Long?,
)

fun projectLiveTreeGrowth(
    anchor: LiveTreeGrowthAnchor,
    nowMillis: Long,
    profileOverride: SpeciesLifecycleProfile? = null,
): LiveTreeGrowthDisplay {
    val profile = profileOverride ?: lifecycleProfileOrNull(anchor.speciesId)
    if (profile == null) {
        return LiveTreeGrowthDisplay(
            stage = anchor.stageIndex + 1,
            stageCount = anchor.stageCount,
            stageProgress = anchor.stageProgress.coerceIn(0f, 1f),
            percentage = (anchor.stageProgress.coerceIn(0f, 1f) * 100f).toInt(),
            mature = anchor.state == TreeGrowthState.MATURE || anchor.maturedAt > 0L,
            dead = anchor.state == TreeGrowthState.DEAD,
            watered = anchor.state != TreeGrowthState.DEAD && anchor.wateredUntil > nowMillis,
            nextUpdateDelayMillis = null,
        )
    }

    val simInput = anchor.toSimulation()
    val simNow = if (nowMillis > simInput.at) simulateTree(simInput, profile, nowMillis).value else simInput
    val statusNow = treeStatus(simNow, profile, freeStarter = false)
    val mature = simNow.state == TreeGrowthState.MATURE || simNow.maturedAt > 0L
    val dead = simNow.state == TreeGrowthState.DEAD
    val tNow = maxOf(nowMillis, simNow.at)
    val watered = !dead && simNow.wateredUntil > tNow

    val nextDelay =
        computeNextGrowthWakeDelayMillis(
            simNow = simNow,
            profile = profile,
            stageIndex = statusNow.stageIndex,
            percentage = statusNow.percentage,
            nowMillis = tNow,
        )

    return LiveTreeGrowthDisplay(
        stage = statusNow.stageIndex + 1,
        stageCount = statusNow.stageCount,
        stageProgress = statusNow.stageProgress,
        percentage = statusNow.percentage,
        mature = mature,
        dead = dead,
        watered = watered,
        nextUpdateDelayMillis = nextDelay,
    )
}

fun earliestWakeDelayMillis(displays: Collection<LiveTreeGrowthDisplay>): Long? {
    var earliest: Long? = null
    for (display in displays) {
        val delay = display.nextUpdateDelayMillis ?: continue
        earliest = if (earliest == null || delay < earliest) delay else earliest
    }
    return earliest?.coerceAtLeast(MIN_LIVE_GROWTH_WAKE_MS)
}

private fun computeNextGrowthWakeDelayMillis(
    simNow: TreeSimulation,
    profile: SpeciesLifecycleProfile,
    stageIndex: Int,
    percentage: Int,
    nowMillis: Long,
): Long? {
    if (simNow.state != TreeGrowthState.GROWING) return null
    if (nowMillis >= simNow.wateredUntil) return null

    val midnight = treeMidnightAfter(nowMillis, simNow.zone)
    val tier = FertilizerTier.fromId(simNow.fertilizerId)
    val baseRate =
        if (tier != null && nowMillis < simNow.fertilizerEndsAt) {
            tier.rate.toLong()
        } else {
            1000L
        }
    val activeBoosters = simNow.boosterEndsAt.count { it > nowMillis }
    val rate = baseRate + activeBoosters * SUNLIGHT_DEW_RATE_ADD
    if (rate <= 0L) return null

    var nextWakeMs: Long = Long.MAX_VALUE

    val thresholds = profile.stageThresholds
    if (stageIndex + 1 < thresholds.size && thresholds[stageIndex + 1] > thresholds[stageIndex]) {
        val t0 = thresholds[stageIndex]
        val t1 = thresholds[stageIndex + 1]
        val span = t1 - t0
        val nextPct = (percentage + 1).coerceAtMost(100)
        val rawTarget = t0 + ceil((span.toDouble() * nextPct) / 100.0).toLong()
        val targetUnits = minOf(t1, rawTarget)
        val deltaUnits = (targetUnits - simNow.growthUnits).coerceAtLeast(1L)
        val msToNextPct = ((deltaUnits + rate - 1L) / rate) + 50L
        nextWakeMs = minOf(nextWakeMs, msToNextPct)
    }

    // Also wake at relevant state/rate transition boundaries so rate changes or maturity take effect promptly.
    fun considerBoundary(atMillis: Long) {
        if (atMillis > nowMillis) {
            nextWakeMs = minOf(nextWakeMs, atMillis - nowMillis + 50L)
        }
    }
    considerBoundary(simNow.wateredUntil)
    if (simNow.fertilizerEndsAt > nowMillis) considerBoundary(simNow.fertilizerEndsAt)
    simNow.boosterEndsAt.filter { it > nowMillis }.minOrNull()?.let(::considerBoundary)
    considerBoundary(midnight)

    return if (nextWakeMs == Long.MAX_VALUE) null else nextWakeMs.coerceAtLeast(MIN_LIVE_GROWTH_WAKE_MS)
}
