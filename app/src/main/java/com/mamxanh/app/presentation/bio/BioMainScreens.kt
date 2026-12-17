package com.mamxanh.app.presentation.bio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.mamxanh.app.core.components.design.*
import com.mamxanh.app.feature.home.presentation.ui.home.HomeReward
import com.mamxanh.core.ui.R
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey
import org.json.JSONObject

internal fun treeState(t: JSONObject) =
    when (t.s("state")) {
        "dead" -> AppText.text(TextKey.CopyDaKhoHeoA9c1b9)
        "mature" -> AppText.text(TextKey.CopyTruongThanh8c14d7)
        else -> AppText.text(TextKey.CopyDangLon40daab)
    }

internal fun taskReward(t: JSONObject) =
    if (t.s("verification") == "TIMER") {
        when {
            t.i("minutes") >= 45 -> 20
            t.i("minutes") >= 20 -> 15
            else -> 10
        }
    } else {
        8
    }

internal fun growthCaption(t: JSONObject) =
    when (t.s("state")) {
        "dead" -> AppText.text(TextKey.CopyMamXanhDaDungLai6dabc6)
        "mature" -> AppText.text(TextKey.CopyDaTruongThanh54f165)
        else -> AppText.text(TextKey.CopyDangLonCungBan6913c2)
    }

@Composable
internal fun BioReward(
    world: BioWorld,
    ui: BioController,
    claim: () -> Unit = { Unit },
) {
    HomeReward(world.state.b("claimed"), world.data.o("phase").b("canClaim"), claim)
}

@Composable internal fun BioProduct(
    world: BioWorld,
    ui: BioController,
    item: JSONObject,
    modifier: Modifier = Modifier,
    inventory: Boolean = false,
    target: String = "",
    encyclopedia: Boolean = false,
) {
    val id = item.s("id")
    val seed = world.species.any { it.s("id") == id }
    val accessory =
        item.s("category") == "TREE"
    if (accessory && !encyclopedia) {
        val owned =
            if (inventory) {
                world.inventoryCount(id, accessory = true) > 0
            } else {
                world.owned(id) > 0
            }
        val equipped = world.trees.any { it.s("decor") == id }
        BioAccessoryCard(id, item.s("name"), item.i("price"), owned, equipped, modifier) {
            ui.openAccessory(id, target)
        }
        return
    }
    val quantity = world.inventoryCount(id, accessory)
    val record = world.record(id)
    val known =
        !encyclopedia || record.b("discovered") || record.i("planted") > 0 || world.count(id) > 0 || record.i("highest") > 0
    val action = {
        if (encyclopedia) {
            ui.go("species", id)
        } else if (inventory) {
            if (seed) {
                ui.show("plant", id)
            } else if (item.b("permanent")) {
                Unit
            } else {
                ui.show("fertilizer-help")
            }
        } else {
            ui.show("purchase", id)
        }
    }
    val status =
        if (encyclopedia) {
            world.record(id).s("status", stringResource(R.string.copy_chua_kham_pha_c0b0cb))
        } else {
            null
        }
    BioProductCard(
        BioProductDisplay(id, item.s("name"), item.i("price"), seed, item.b("permanent"), item.s("tier")),
        modifier,
        quantity,
        world.state.s("equipped"),
        inventory,
        status,
        known,
        stage = if (encyclopedia && known) record.i("highest").coerceAtLeast(1) else 0,
        stages = if (encyclopedia && known) item.i("stages") else 0,
        onClick = action,
    )
}

@Preview(name = "Shop products", widthDp = 335, showBackground = true, locale = "vi")
@Composable
private fun BioProductPreview() {
    val world = rememberBioPreviewWorld()
    val ui = remember { BioController() }
    BioTheme(world, "1") {
        Column {
            BioReward(world, ui)
            BioProduct(world, ui, world.products.first())
            BioTaskRow(world.tasks.first(), ui)
        }
    }
}
