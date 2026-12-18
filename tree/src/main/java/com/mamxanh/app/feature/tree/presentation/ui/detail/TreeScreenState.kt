package com.mamxanh.app.feature.tree.presentation.ui.detail

import com.mamxanh.shared.model.LiveTreeGrowthAnchor

data class TreeScreenFertilizer(
    val id: String,
    val name: String,
    val rate: String,
    val hours: Int,
    val quantity: Int,
    val stackable: Boolean = false,
    val requiresWater: Boolean = true,
    val subtitleOverride: String = "",
)

data class TreeScreenState(
    val growth: String,
    val watered: Boolean,
    val fertilizerNoteAllowed: Boolean,
    val canFertilize: Boolean,
    val busy: Boolean,
    val hasDecoration: Boolean,
    val decorationName: String,
    val speciesName: String,
    val stage: Int,
    val stages: Int,
    val progress: Int,
    val planted: String,
    val description: String,
    val fertilizers: List<TreeScreenFertilizer>,
    val wateredUntil: Long = 0L,
    val fertilizerEndsAt: Long = 0L,
    val activeFertilizerLabel: String = "",
    val activeBoosterCount: Int = 0,
    val boosterEndsAt: Long = 0L,
    val activeBoosterExpiries: List<Long> = emptyList(),
    val baseGrowthRateMillis: Long = 1000L,
    val growthMultiplierLabel: String = "",
    val liveGrowth: LiveTreeGrowthAnchor? = null,
) {
    val canWater: Boolean get() = !watered && growth != "dead"

    fun canApplyFertilizer(fertilizer: TreeScreenFertilizer): Boolean {
        if (fertilizer.quantity <= 0 || growth != "growing" || busy) return false
        if (fertilizer.stackable) {
            return !fertilizer.requiresWater || watered
        }
        return canFertilize
    }
}
