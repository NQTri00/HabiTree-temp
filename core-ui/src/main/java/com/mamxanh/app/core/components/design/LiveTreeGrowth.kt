package com.mamxanh.app.core.components.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.mamxanh.shared.model.LiveTreeGrowthAnchor
import com.mamxanh.shared.model.LiveTreeGrowthDisplay
import com.mamxanh.shared.model.earliestWakeDelayMillis
import com.mamxanh.shared.model.projectLiveTreeGrowth
import kotlinx.coroutines.delay

/**
 * Lightweight, lifecycle-aware real-time growth projection for a single tree.
 * - Runs ONLY while composed AND the host lifecycle is at least STARTED (on-screen).
 * - Immediately updates to the exact current % when returning from off-screen/background.
 * - Sleeps until the exact next 1% increment (min 1s) and exits immediately for static trees.
 */
@Composable
fun rememberLiveTreeGrowth(
    anchor: LiveTreeGrowthAnchor?,
    fallbackStage: Int,
    fallbackStages: Int,
    fallbackProgress: Int,
    fallbackDead: Boolean,
    fallbackWatered: Boolean,
    fallbackMature: Boolean = false,
): LiveTreeGrowthDisplay {
    val fallback =
        remember(fallbackStage, fallbackStages, fallbackProgress, fallbackDead, fallbackWatered, fallbackMature) {
            LiveTreeGrowthDisplay(
                stage = fallbackStage,
                stageCount = fallbackStages,
                stageProgress = (fallbackProgress.coerceIn(0, 100)) / 100f,
                percentage = fallbackProgress.coerceIn(0, 100),
                mature = fallbackMature,
                dead = fallbackDead,
                watered = fallbackWatered,
                nextUpdateDelayMillis = null,
            )
        }
    if (anchor == null || LocalInspectionMode.current) return fallback

    var display by remember(anchor) {
        mutableStateOf(projectLiveTreeGrowth(anchor, System.currentTimeMillis()))
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(anchor, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val next = projectLiveTreeGrowth(anchor, System.currentTimeMillis())
                display = next
                val waitMs = next.nextUpdateDelayMillis ?: break
                delay(waitMs)
            }
        }
    }
    return display
}

/**
 * Single-coroutine, lifecycle-aware real-time growth projection for all trees on the Garden screen.
 * Wakes only at the earliest next 1% increment across all actively growing trees,
 * stops immediately when off-screen/backgrounded, and snaps to current % on resume.
 */
@Composable
fun rememberLiveGardenGrowth(
    anchorsById: Map<Long, LiveTreeGrowthAnchor?>,
): Map<Long, LiveTreeGrowthDisplay> {
    if (anchorsById.isEmpty() || LocalInspectionMode.current) return emptyMap()

    val validAnchors =
        remember(anchorsById) {
            anchorsById.mapNotNull { (id, anchor) -> anchor?.let { id to it } }.toMap()
        }
    if (validAnchors.isEmpty()) return emptyMap()

    var displays by remember(validAnchors) {
        val now = System.currentTimeMillis()
        mutableStateOf(validAnchors.mapValues { (_, anchor) -> projectLiveTreeGrowth(anchor, now) })
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(validAnchors, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = System.currentTimeMillis()
                val projected = validAnchors.mapValues { (_, anchor) -> projectLiveTreeGrowth(anchor, now) }
                displays = projected
                val waitMs = earliestWakeDelayMillis(projected.values) ?: break
                delay(waitMs)
            }
        }
    }
    return displays
}
