package com.mamxanh.app.feature.tree.domain.repository

data class TreeDetailRecord(
    val id: Long,
    val speciesId: String,
    val name: String,
    val growth: String,
    val stage: Int,
    val progress: Int,
    val watered: Boolean,
    val canFertilize: Boolean,
    val planted: String,
    val decoration: String,
    val accessoryOwned: Boolean,
    val quantities: Map<String, Int>,
    val treeIds: List<Long>,
    val wateredUntil: Long = 0L,
    val fertilizerEndsAt: Long = 0L,
    val activeFertilizerLabel: String = "",
    val activeBoosterCount: Int = 0,
    val boosterEndsAt: Long = 0L,
    val activeBoosterExpiries: List<Long> = emptyList(),
    val baseGrowthRateMillis: Long = 1000L,
    val growthMultiplierLabel: String = "",
    val sampledAt: Long = 0L,
    val growthUnits: Long = 0L,
    val dayUnits: Long = 0L,
    val creditedDays: Int = 0,
    val plantedAt: Long = 0L,
    val zone: String = "",
    val day: String = "",
    val fertilizerId: String = "",
    val stageCount: Int = 6,
    val stageProgress: Float = 0f,
    val maturedAt: Long = 0L,
    val deathAt: Long = 0L,
)

fun interface TreeDetailRepository {
    fun load(id: Long): TreeDetailRecord?

    fun loadAll(): Map<Long, TreeDetailRecord> = emptyMap()
}
