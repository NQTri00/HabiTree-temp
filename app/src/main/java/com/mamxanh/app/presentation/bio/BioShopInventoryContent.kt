package com.mamxanh.app.presentation.bio

import com.mamxanh.app.feature.inventory.presentation.navigation.InventoryRouteContent
import com.mamxanh.app.feature.inventory.presentation.navigation.liveInventoryContent
import com.mamxanh.app.feature.shop.presentation.navigation.ShopRouteContent
import com.mamxanh.app.feature.shop.presentation.navigation.liveShopContent
import com.mamxanh.app.feature.shop.presentation.ui.shop.ShopTreeContext
import com.mamxanh.app.feature.tree.domain.repository.AccessorySnapshot
import org.json.JSONObject

private fun catalogProducts(
    world: BioWorld,
    tab: String,
): List<JSONObject> =
    when (tab) {
        "care" -> world.products
        "accessories" -> world.accessories
        else -> world.species.sortedBy { it.i("price") }
    }

internal fun previewInventoryRouteContent(
    world: BioWorld,
    ui: BioController,
): InventoryRouteContent {
    val tab = ui.preview.shopSelection.inventoryTab
    val items = catalogProducts(world, tab).filter { world.inventoryCount(it.s("id"), accessory = tab == "accessories") > 0 }
    val openShop = {
        ui.preview.shopSelection.shopTab = tab
        ui.go("shop")
    }
    return InventoryRouteContent(
        tab = tab,
        itemCount = items.size,
        onTab = { ui.preview.shopSelection.inventoryTab = it },
        onShop = openShop,
        onBuy = openShop,
        item = { index, modifier ->
            val target =
                ui.preview.shopSelection.targetTree
                    .ifBlank { ui.selectedHomeTreeId }
            BioProduct(world, ui, items[index], modifier, inventory = true, target = target)
        },
    )
}

internal fun inventoryRouteContent(
    ui: BioController,
    live: LiveInventory,
    accessoryCatalog: AccessorySnapshot?,
): InventoryRouteContent {
    val target = ui.accessoryTargetArgument.ifBlank { ui.selectedHomeTreeId }
    return liveInventoryContent(
        state = live.state,
        onTab = live::selectTab,
        onShop = live::openShop,
        equippedAccessory = { accessoryCatalog?.equipped(it) == true },
        onUse = { id -> live.use(id, target) },
    )
}

internal fun previewShopRouteContent(
    world: BioWorld,
    ui: BioController,
    argument: String,
): ShopRouteContent {
    val tab = ui.preview.shopSelection.shopTab
    val items = catalogProducts(world, tab).filterNot { tab == "care" && it.s("id") == "can_basic" }
    val target =
        ui.preview.shopSelection.targetTree
            .ifBlank { ui.selectedHomeTreeId }
    return ShopRouteContent(
        tab = tab,
        shoppingTree = world.tree(argument)?.let { ShopTreeContext(it.s("id"), it.s("name"), it.s("species")) },
        itemCount = items.size,
        onTab = { ui.preview.shopSelection.shopTab = it },
        onInventory = { ui.go("inventory") },
        onTree = { ui.go("tree", it) },
        onShop = { ui.go("shop") },
        item = { index, modifier -> BioProduct(world, ui, items[index], modifier, target = target) },
    )
}

internal fun liveShopRouteContent(
    ui: BioController,
    argument: String,
    live: LiveShop,
    accessoryCatalog: AccessorySnapshot?,
): ShopRouteContent {
    val target = argument.ifBlank { ui.accessoryTargetArgument }.ifBlank { ui.selectedHomeTreeId }
    val selected = accessoryCatalog?.trees?.firstOrNull { it.id == argument }

    fun active() = ui.route == "shop" && ui.param == argument && ui.modal.isBlank()
    return liveShopContent(
        state = live.state,
        shoppingTree = selected?.let { ShopTreeContext(it.id, it.name, it.speciesId) },
        ownsAccessory = { accessoryCatalog?.owns(it) == true },
        equippedAccessory = { accessoryCatalog?.equipped(it) == true },
        onTab = { if (active()) live.selectTab(it) },
        onInventory = { if (active()) ui.go("inventory") },
        onTree = { if (active()) ui.go("tree", it) },
        onShop = { if (active()) ui.go("shop") },
        onProduct = { id, accessory ->
            if (active()) live.selectProduct(id, target.takeIf { accessory })
        },
    )
}
