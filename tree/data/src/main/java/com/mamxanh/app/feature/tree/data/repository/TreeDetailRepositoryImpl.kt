package com.mamxanh.app.feature.tree.data.repository

import com.mamxanh.app.feature.tree.domain.repository.TreeDetailRecord
import com.mamxanh.app.feature.tree.domain.repository.TreeDetailRepository
import com.mamxanh.shared.data.GameStorage
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.model.gardenCosmetics

internal class TreeDetailRepositoryImpl(
    private val storage: GameStorage,
) : TreeDetailRepository {
    override fun load(id: Long): TreeDetailRecord? = loadAll()[id]

    override fun loadAll(): Map<Long, TreeDetailRecord> {
        val garden = storage.garden()
        if (garden.trees.isEmpty()) return emptyMap()
        val collection = storage.livingGarden()
        val treeIds = garden.trees.map { it.id }
        val decorationsByTreeId =
            collection.placements
                .filter { it.sku in treeAccessories }
                .associate { it.treeId to it.sku }
        return garden.trees.associate { tree ->
            val decoration = decorationsByTreeId[tree.id].orEmpty()
            tree.id to
                TreeDetailRecord(
                    id = tree.id,
                    speciesId = tree.speciesId,
                    name = AppText.plantName(tree.speciesId, tree.name),
                    growth =
                        tree.status.state.name
                            .lowercase(),
                    stage = tree.status.stageIndex + 1,
                    progress = tree.status.percentage,
                    watered = tree.status.waterActive,
                    canFertilize = tree.status.canFertilize,
                    planted = tree.planted,
                    decoration = decoration,
                    accessoryOwned = (collection.owned[decoration] ?: 0) > 0,
                    quantities = garden.inventory,
                    treeIds = treeIds,
                    wateredUntil = tree.status.wateredUntil,
                    fertilizerEndsAt = tree.status.fertilizerEndsAt,
                    activeFertilizerLabel = tree.status.fertilizerLabel,
                    activeBoosterCount = tree.status.activeBoosterCount,
                    boosterEndsAt = tree.status.boosterEndsAt,
                    activeBoosterExpiries = tree.status.activeBoosterExpiries,
                    baseGrowthRateMillis = tree.status.baseGrowthRateMillis,
                    growthMultiplierLabel = tree.status.growthMultiplierLabel,
                    sampledAt = tree.status.sampledAt,
                    growthUnits = tree.status.liveGrowth?.growthUnits ?: 0L,
                    dayUnits = tree.status.liveGrowth?.dayUnits ?: 0L,
                    creditedDays = tree.status.growthDays,
                    plantedAt = tree.status.plantedAt,
                    zone = tree.status.liveGrowth?.zone.orEmpty(),
                    day = tree.status.liveGrowth?.day.orEmpty(),
                    fertilizerId = tree.status.fertilizerId,
                    stageCount = tree.status.stageCount,
                    stageProgress = tree.status.stageProgress,
                    maturedAt = tree.status.maturedAt,
                    deathAt = tree.status.deathAt,
                )
        }
    }

    private companion object {
        val treeAccessories = gardenCosmetics.filter { it.slot == "TREE" }.map { it.id }.toSet()
    }
}
