package com.mamxanh.app.presentation.bio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import com.mamxanh.app.core.components.design.*
import com.mamxanh.app.feature.catalog.presentation.model.SpeciesTreeDisplay
import com.mamxanh.app.feature.catalog.presentation.model.speciesDisplay
import com.mamxanh.app.feature.catalog.presentation.navigation.EncyclopediaRouteContent
import com.mamxanh.app.feature.catalog.presentation.navigation.SpeciesRouteContent
import com.mamxanh.app.feature.catalog.presentation.ui.encyclopedia.CollectionGoalDisplay
import com.mamxanh.app.feature.catalog.presentation.ui.encyclopedia.toEncyclopediaGoals
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey
import com.mamxanh.shared.model.catalog
import java.text.SimpleDateFormat
import java.util.*

internal fun previewEncyclopediaRouteContent(
    world: BioWorld,
    ui: BioController,
): EncyclopediaRouteContent {
    val sortedSpecies = world.species.sortedBy { it.i("price") }
    return EncyclopediaRouteContent(
        discovered = world.records.count { it.b("discovered") },
        speciesCount = sortedSpecies.size,
        goals =
            world.data.a("goals").objects().filter { it.s("id") !in listOf("expansion", "section") }.map {
                CollectionGoalDisplay(it.s("title"), it.i("n"), it.i("target", 1), it.s("reward"))
            },
        item = { index, modifier -> BioProduct(world, ui, sortedSpecies[index], modifier, encyclopedia = true) },
    )
}

internal fun liveEncyclopediaRouteContent(live: LiveCatalog): EncyclopediaRouteContent {
    val collection = live.state.collection
    val sortedCatalog = catalog.sortedBy { it.price }
    return EncyclopediaRouteContent(
        discovered = collection?.species?.count { it.discovered } ?: 0,
        speciesCount = sortedCatalog.size,
        goals = collection?.milestones?.toEncyclopediaGoals().orEmpty(),
        item = { index, modifier ->
            val item = sortedCatalog[index]
            val entry = live.state.species(item.id)
            val known = entry != null && (entry.discovered || entry.planted > 0 || entry.ownedSeeds > 0 || entry.highestStage > 0)
            BioProductCard(
                BioProductDisplay(item.id, item.name, item.price, seed = true, tier = item.tier),
                modifier,
                quantity = 0,
                equippedCan = "",
                catalogStatus = entry?.status ?: AppText.text(TextKey.CopyChuaKhamPhaC0b0cb),
                known = known,
                stage = if (known) entry.highestStage.coerceAtLeast(1) else 0,
                stages = if (known) item.formCount else 0,
            ) { live.openSpecies(item.id) }
        },
    )
}

internal fun previewSpeciesRouteContent(
    world: BioWorld,
    ui: BioController,
    argument: String,
): SpeciesRouteContent {
    val reference = world.species(argument)
    val id = reference.s("id")
    val record = world.record(id)
    val noRecord = AppText.text(TextKey.CopyChuaGhiNhanF7654d)
    val trees =
        world.trees.filter { it.s("species") == id }.map {
            SpeciesTreeDisplay(it.s("id"), it.s("name"), living = it.s("state") != "dead", stage = it.i("stage"))
        }
    return SpeciesRouteContent(
        state =
            speciesDisplay(
                id = id,
                name = reference.s("name"),
                description = reference.s("description"),
                tier = bioTier(reference.s("tier")),
                status = record.s("status", AppText.text(TextKey.CopyChuaKhamPhaC0b0cb)),
                discovered = record.b("discovered"),
                highest = record.i("highest"),
                stages = reference.i("stages"),
                planted = record.i("planted"),
                owned = world.count(id),
                firstPlanted = record.s("firstPlanted", noRecord),
                firstMatured = record.s("firstMatured", noRecord),
                trees = trees,
                collection = null,
            ),
        onTree = { ui.go("tree", it) },
        onShop = {
            ui.preview.shopSelection.shopTab = "seeds"
            ui.go("shop")
        },
    )
}

internal fun liveSpeciesRouteContent(
    argument: String,
    live: LiveCatalog,
): SpeciesRouteContent {
    val species = catalog.firstOrNull { it.id == argument } ?: catalog.first()
    val collected = live.state.species(species.id)
    val trees =
        (
            live.state.treesBySpecies[species.id] ?: live.state.trees
                .takeIf { live.state.treeSpeciesId == species.id }
                .orEmpty()
        ).map {
            SpeciesTreeDisplay(it.id.toString(), it.name, living = it.living, stage = it.stage)
        }
    val noRecord = AppText.text(TextKey.CopyChuaGhiNhanF7654d)

    fun recordDate(timestamp: Long?): String =
        timestamp
            ?.takeIf { it > 0 }
            ?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it)) } ?: noRecord
    return SpeciesRouteContent(
        state =
            speciesDisplay(
                id = species.id,
                name = species.name,
                description = species.description,
                tier = bioTier(species.tier),
                status = AppText.text(TextKey.CopyChuaKhamPhaC0b0cb),
                discovered = false,
                highest = 0,
                stages = species.formCount,
                planted = 0,
                owned = collected?.ownedSeeds ?: 0,
                firstPlanted = recordDate(collected?.firstPlanted),
                firstMatured = recordDate(collected?.firstMatured),
                trees = trees,
                collection = collected,
            ),
        onTree = { live.openTree(argument, it) },
        onShop = { live.openSeeds(argument) },
    )
}
