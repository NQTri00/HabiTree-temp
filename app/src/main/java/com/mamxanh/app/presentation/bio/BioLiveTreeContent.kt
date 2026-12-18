package com.mamxanh.app.presentation.bio

import com.mamxanh.app.core.components.design.BioAccessoryCard
import com.mamxanh.app.core.components.design.BioGrid
import com.mamxanh.app.core.components.design.accessoryIcon
import com.mamxanh.app.feature.tree.domain.repository.AccessorySnapshot
import com.mamxanh.app.feature.tree.presentation.navigation.TreeRouteContent
import com.mamxanh.app.feature.tree.presentation.ui.detail.TreeAction
import com.mamxanh.app.feature.tree.presentation.ui.detail.TreeScreenAction
import com.mamxanh.app.feature.tree.presentation.ui.detail.TreeScreenFertilizer
import com.mamxanh.app.feature.tree.presentation.ui.detail.TreeScreenState
import com.mamxanh.app.feature.tree.presentation.ui.detail.component.TreeHero
import com.mamxanh.app.feature.tree.presentation.ui.detail.component.TreeHeroAction
import com.mamxanh.app.feature.tree.presentation.ui.detail.component.TreeHeroState
import com.mamxanh.shared.localization.AppLanguage
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey
import com.mamxanh.shared.model.FertilizerTier
import com.mamxanh.shared.model.GROWTH_ELIXIR_ID
import com.mamxanh.shared.model.SUNLIGHT_DEW_HOURS
import com.mamxanh.shared.model.SUNLIGHT_DEW_ID
import com.mamxanh.shared.model.catalog
import com.mamxanh.shared.model.gardenCosmetics
import com.mamxanh.shared.model.growthElixirLabel
import com.mamxanh.shared.model.sunlightDewLabel

internal fun liveTreeContent(
    ui: BioController,
    id: String,
    compact: Boolean,
    live: LiveTree,
    accessoryCatalog: AccessorySnapshot?,
    selectHomeTree: (String) -> Unit,
): TreeRouteContent {
    val treeId = id.toLongOrNull()
    val tree = (treeId?.let { live.state.detailsById[it] } ?: live.state.detail?.takeIf { it.id.toString() == id })
    val isLoading = tree == null && treeId != null && (treeId !in live.state.loadedDetailIds || live.state.loadingDetailId == treeId)
    val cosmetics = gardenCosmetics
    val speciesCatalog = catalog
    val species = speciesCatalog.firstOrNull { it.id == tree?.speciesId } ?: speciesCatalog.first()
    val liveAnchor =
        tree?.takeIf { it.sampledAt > 0L }?.let {
            com.mamxanh.shared.model.LiveTreeGrowthAnchor(
                speciesId = it.speciesId,
                sampledAt = it.sampledAt,
                growthUnits = it.growthUnits,
                dayUnits = it.dayUnits,
                creditedDays = it.creditedDays,
                plantedAt = it.plantedAt,
                zone = it.zone,
                day = it.day,
                state =
                    when (it.growth) {
                        "dead" -> com.mamxanh.shared.model.TreeGrowthState.DEAD
                        "mature" -> com.mamxanh.shared.model.TreeGrowthState.MATURE
                        else -> com.mamxanh.shared.model.TreeGrowthState.GROWING
                    },
                wateredUntil = it.wateredUntil,
                fertilizerId = it.fertilizerId,
                fertilizerEndsAt = it.fertilizerEndsAt,
                boosterEndsAt = it.activeBoosterExpiries,
                stageIndex = (it.stage - 1).coerceAtLeast(0),
                stageCount = it.stageCount,
                stageProgress = it.stageProgress,
                maturedAt = it.maturedAt,
                deathAt = it.deathAt,
            )
        }
    val state =
        tree?.let {
            TreeScreenState(
                growth = it.growth,
                watered = it.watered,
                fertilizerNoteAllowed = it.canFertilize,
                canFertilize = it.canFertilize,
                busy = ui.busy || live.state.isLoading,
                hasDecoration = it.decoration.isNotBlank(),
                decorationName =
                    cosmetics
                        .firstOrNull { cosmetic -> cosmetic.id == it.decoration }
                        ?.name
                        .orEmpty()
                        .lowercase(),
                speciesName = species.name,
                stage = it.stage,
                stages = species.formCount,
                progress = it.progress,
                planted = it.planted,
                description = species.description,
                fertilizers =
                    FertilizerTier.entries.map { tier ->
                        TreeScreenFertilizer(
                            tier.itemId,
                            tier.label,
                            (tier.rate / 1000.0).toString(),
                            tier.hours,
                            it.quantities[tier.itemId] ?: 0,
                        )
                    } +
                        listOf(
                            TreeScreenFertilizer(
                                id = SUNLIGHT_DEW_ID,
                                name = sunlightDewLabel(),
                                rate = "+0.1",
                                hours = SUNLIGHT_DEW_HOURS,
                                quantity = it.quantities[SUNLIGHT_DEW_ID] ?: 0,
                                stackable = true,
                                requiresWater = true,
                                subtitleOverride =
                                    if (AppText.language == AppLanguage.English) {
                                        val activePrefix =
                                            if (it.activeBoosterCount > 0) "Active ×${it.activeBoosterCount} · " else ""
                                        "${activePrefix}+0.1× · ${SUNLIGHT_DEW_HOURS}h · Stackable · Left ${it.quantities[SUNLIGHT_DEW_ID] ?: 0}"
                                    } else {
                                        val activePrefix =
                                            if (it.activeBoosterCount > 0) "Đang dùng ×${it.activeBoosterCount} · " else ""
                                        "${activePrefix}+0.1× · $SUNLIGHT_DEW_HOURS giờ · Cộng dồn · Còn ${it.quantities[SUNLIGHT_DEW_ID] ?: 0}"
                                    },
                            ),
                            TreeScreenFertilizer(
                                id = GROWTH_ELIXIR_ID,
                                name = growthElixirLabel(),
                                rate = "+1",
                                hours = 0,
                                quantity = it.quantities[GROWTH_ELIXIR_ID] ?: 0,
                                stackable = true,
                                requiresWater = false,
                                subtitleOverride =
                                    if (AppText.language == AppLanguage.English) {
                                        "+1 Stage · Instant · Left ${it.quantities[GROWTH_ELIXIR_ID] ?: 0}"
                                    } else {
                                        "+1 giai đoạn · Tức thì · Còn ${it.quantities[GROWTH_ELIXIR_ID] ?: 0}"
                                    },
                            ),
                        ),
                wateredUntil = it.wateredUntil,
                fertilizerEndsAt = it.fertilizerEndsAt,
                activeFertilizerLabel = it.activeFertilizerLabel,
                activeBoosterCount = it.activeBoosterCount,
                boosterEndsAt = it.boosterEndsAt,
                activeBoosterExpiries = it.activeBoosterExpiries,
                baseGrowthRateMillis = it.baseGrowthRateMillis,
                growthMultiplierLabel = it.growthMultiplierLabel,
                liveGrowth = liveAnchor,
            )
        }
    return TreeRouteContent(
        state = state,
        tab = live.state.tab,
        onTab = { live.dispatch(TreeAction.SelectTab(it)) },
        onAction = { action ->
            when (action) {
                TreeScreenAction.Encyclopedia -> ui.go("encyclopedia")
                TreeScreenAction.Water -> live.water()
                is TreeScreenAction.Fertilize -> live.fertilize(action.id)
                TreeScreenAction.BuyFertilizer -> live.dispatch(TreeAction.OpenFertilizerShop)
                TreeScreenAction.Unequip -> live.unequip()
                TreeScreenAction.BuyAccessory -> live.dispatch(TreeAction.OpenAccessoryShop)
                TreeScreenAction.Species -> tree?.let { ui.go("species", it.speciesId) }
                TreeScreenAction.Sell -> live.askDisposition(true)
                TreeScreenAction.Remove -> live.askDisposition(false)
            }
        },
        hero = {
            if (tree != null) {
                val stageLabel =
                    when (tree.growth) {
                        "dead" -> TextKey.CopyDaKhoHeoA9c1b9
                        "mature" -> TextKey.CopyTruongThanh8c14d7
                        else -> TextKey.CopyDangLon40daab
                    }
                val caption =
                    when (tree.growth) {
                        "dead" -> TextKey.CopyMamXanhDaDungLai6dabc6
                        "mature" -> TextKey.CopyDaTruongThanh54f165
                        else -> TextKey.CopyDangLonCungBan6913c2
                    }
                TreeHero(
                    TreeHeroState(
                        species = tree.speciesId,
                        name = tree.name,
                        stageLabel = AppText.text(stageLabel),
                        growthCaption = AppText.text(caption),
                        stage = tree.stage,
                        stages = species.formCount,
                        progress = tree.progress,
                        home = false,
                        compact = compact,
                        dead = tree.growth == "dead",
                        watered = tree.watered,
                        busy = ui.busy || live.state.isLoading,
                        selectedOnHome = ui.selectedHomeTreeId == id,
                        canBrowseTrees = tree.treeIds.size > 1,
                        accessoryIcon = tree.decoration.takeIf { tree.accessoryOwned }?.let(::accessoryIcon),
                        wateredUntil = tree.wateredUntil,
                        fertilizerEndsAt = tree.fertilizerEndsAt,
                        activeFertilizerLabel = tree.activeFertilizerLabel,
                        activeBoosterCount = tree.activeBoosterCount,
                        boosterEndsAt = tree.boosterEndsAt,
                        activeBoosterExpiries = tree.activeBoosterExpiries,
                        baseGrowthRateMillis = tree.baseGrowthRateMillis,
                        growthMultiplierLabel = tree.growthMultiplierLabel,
                        liveGrowth = liveAnchor,
                    ),
                ) { action ->
                    when (action) {
                        TreeHeroAction.ChooseTree -> ui.show("tree-picker")
                        TreeHeroAction.PinTree -> selectHomeTree(id)
                        TreeHeroAction.OpenTree -> ui.go("tree", id)
                        TreeHeroAction.PreviousTree -> live.dispatch(TreeAction.Browse(tree.id, forward = false))
                        TreeHeroAction.NextTree -> live.dispatch(TreeAction.Browse(tree.id, forward = true))
                        TreeHeroAction.Water -> live.water()
                        TreeHeroAction.Decorate -> live.dispatch(TreeAction.SelectTab("decor"))
                    }
                }
            }
        },
        accessories = {
            val products = cosmetics.filter { it.category == "TREE" }
            BioGrid(products.size) { index, modifier ->
                val item = products[index]
                BioAccessoryCard(
                    item.id,
                    item.name,
                    item.price,
                    accessoryCatalog?.owns(item.id) == true,
                    accessoryCatalog?.equipped(item.id) == true,
                    modifier,
                ) { live.dispatch(TreeAction.OpenAccessory(item.id)) }
            }
        },
        isLoading = isLoading,
    )
}
