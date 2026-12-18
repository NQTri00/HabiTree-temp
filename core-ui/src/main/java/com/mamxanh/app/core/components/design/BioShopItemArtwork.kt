package com.mamxanh.app.core.components.design

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SHOP_ITEM_BITMAP_CACHE_CAPACITY = 24

private val shopItemBitmapCache = LruCache<String, ImageBitmap>(SHOP_ITEM_BITMAP_CACHE_CAPACITY)

private val SHOP_ITEM_IDS =
    setOf(
        "can_basic",
        "can_copper",
        "can_silver",
        "can_gold",
        "fertilizer",
        "fertilizer_rich",
        "fertilizer_premium",
        "growth_elixir",
        "sunlight_dew",
        "coin_pack_ads",
        "coin_pack_1",
        "coin_pack_2",
        "coin_pack_3",
        "coin_pack_4",
    )

/**
 * Hand-painted watercolor-botanical transparent PNG artwork (384x384, rarity-scaled complexity)
 * loaded from `assets/shop_items/<id>.png` with in-memory LRU caching.
 */
@Composable
fun BioShopItemArtwork(
    id: String,
    modifier: Modifier = Modifier,
) {
    if (!hasCustomShopItemArtwork(id)) {
        Bi(accessoryIcon(id), size = AppIcons.SIZE_32)
        return
    }
    val context = LocalContext.current
    val inspection = LocalInspectionMode.current
    val assetPath = "shop_items/$id.png"
    val bitmap =
        if (inspection) {
            decodeShopItemBitmap(context, assetPath)
        } else {
            produceState(initialValue = shopItemBitmapCache.get(assetPath), key1 = assetPath) {
                if (value == null) {
                    value = withContext(Dispatchers.IO) { decodeShopItemBitmap(context, assetPath) }
                }
            }.value
        }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Fit,
        )
    } else {
        Bi(accessoryIcon(id), size = AppIcons.SIZE_32)
    }
}

fun hasCustomShopItemArtwork(id: String): Boolean = id in SHOP_ITEM_IDS

private fun decodeShopItemBitmap(
    context: Context,
    assetPath: String,
): ImageBitmap? {
    shopItemBitmapCache.get(assetPath)?.let { return it }
    return runCatching {
        context.assets.open(assetPath).use { stream ->
            BitmapFactory.decodeStream(stream)?.asImageBitmap()?.also { decoded ->
                shopItemBitmapCache.put(assetPath, decoded)
            }
        }
    }.getOrNull()
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun BioShopItemArtworkPreview() {
    Column(
        Modifier.padding(AppDimensions.Dp12),
        verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp12),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp12)) {
            BioShopItemArtwork("can_basic", Modifier.size(AppDimensions.Dp76))
            BioShopItemArtwork("can_copper", Modifier.size(AppDimensions.Dp76))
            BioShopItemArtwork("can_silver", Modifier.size(AppDimensions.Dp76))
            BioShopItemArtwork("can_gold", Modifier.size(AppDimensions.Dp76))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp12)) {
            BioShopItemArtwork("fertilizer", Modifier.size(AppDimensions.Dp76))
            BioShopItemArtwork("fertilizer_rich", Modifier.size(AppDimensions.Dp76))
            BioShopItemArtwork("fertilizer_premium", Modifier.size(AppDimensions.Dp76))
        }
    }
}
