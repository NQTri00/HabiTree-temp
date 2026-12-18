package com.mamxanh.app.feature.tree.presentation.ui.detail.component

import com.mamxanh.shared.model.LiveTreeGrowthAnchor

data class TreeHeroState(
    val species: String,
    val name: String,
    val stageLabel: String,
    val growthCaption: String,
    val stage: Int,
    val stages: Int,
    val progress: Int,
    val home: Boolean,
    val compact: Boolean,
    val dead: Boolean,
    val watered: Boolean,
    val busy: Boolean,
    val selectedOnHome: Boolean,
    val canBrowseTrees: Boolean,
    val accessoryIcon: String?,
    val wateredUntil: Long = 0L,
    val fertilizerEndsAt: Long = 0L,
    val activeFertilizerLabel: String = "",
    val activeBoosterCount: Int = 0,
    val boosterEndsAt: Long = 0L,
    val activeBoosterExpiries: List<Long> = emptyList(),
    val baseGrowthRateMillis: Long = 1000L,
    val growthMultiplierLabel: String = "",
    val liveGrowth: LiveTreeGrowthAnchor? = null,
)
