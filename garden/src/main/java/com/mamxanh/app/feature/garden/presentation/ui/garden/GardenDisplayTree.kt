package com.mamxanh.app.feature.garden.presentation.ui.garden

import com.mamxanh.shared.model.LiveTreeGrowthAnchor

data class GardenDisplayTree(
    val id: String,
    val species: String,
    val name: String,
    val progress: Int,
    val stageLabel: String,
    val dead: Boolean,
    val watered: Boolean,
    val fertilized: Boolean = false,
    val activeBoosterCount: Int = 0,
    val growthMultiplierLabel: String = "",
    val stage: Int = 0,
    val stages: Int = 0,
    val liveGrowth: LiveTreeGrowthAnchor? = null,
)
