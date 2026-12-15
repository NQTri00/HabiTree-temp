package com.mamxanh.app.core.components.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.mamxanh.app.core.components.Cream
import com.mamxanh.app.core.components.design.AppDimensions
import com.mamxanh.app.core.components.design.AppTypography
import com.mamxanh.core.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

private val artworkBounds = ConcurrentHashMap<Int, IntArray>()

/** Ignore transparent export margins and isolated antialiasing pixels. */
internal fun sourceArtworkBounds(
    resource: Int,
    bitmap: ImageBitmap,
): IntArray =
    artworkBounds.getOrPut(resource) {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.readPixels(pixels)
        val rows = IntArray(bitmap.height)
        val columns = IntArray(bitmap.width)
        for (y in rows.indices) {
            for (x in columns.indices) {
                if ((pixels[y * bitmap.width + x] ushr 24) > 96) {
                    rows[y]++
                    columns[x]++
                }
            }
        }
        val left = columns.indexOfFirst { it > bitmap.height * .02f }.coerceAtLeast(0)
        val right = columns.indexOfLast { it > bitmap.height * .02f }.let { if (it < left) bitmap.width else it + 1 }
        val top = rows.indexOfFirst { it > bitmap.width * .02f }.coerceAtLeast(0)
        val bottom = rows.indexOfLast { it > bitmap.width * .02f }.let { if (it < top) bitmap.height else it + 1 }
        intArrayOf(left, top, right, bottom)
    }

internal data class SourceArtwork(
    val bitmap: ImageBitmap,
    val bounds: IntArray,
)

/** Decode and inspect sprites on a worker; composition must never read their pixels. */
@Composable
internal fun rememberSourceArtwork(resource: Int): SourceArtwork? {
    val resources = LocalContext.current.resources
    val configuration = LocalConfiguration.current
    if (LocalInspectionMode.current) {
        return remember(resource, resources, configuration) {
            val bitmap = ImageBitmap.imageResource(resources, resource)
            SourceArtwork(bitmap, sourceArtworkBounds(resource, bitmap))
        }
    }
    return produceState<SourceArtwork?>(null, resource, resources, configuration) {
        value = null
        value =
            withContext(Dispatchers.IO) {
                val bitmap = ImageBitmap.imageResource(resources, resource)
                SourceArtwork(bitmap, sourceArtworkBounds(resource, bitmap))
            }
    }.value
}

/** A decorative source sprite fitted by its visible artwork rather than export canvas. */
@Composable
fun GardenSourceImage(
    resource: Int,
    modifier: Modifier = Modifier,
) {
    val artwork = rememberSourceArtwork(resource)
    Canvas(modifier) {
        val bitmap = artwork?.bitmap ?: return@Canvas
        val bounds = artwork.bounds
        val width = bounds[2] - bounds[0]
        val height = bounds[3] - bounds[1]
        val scale = minOf(size.width / width, size.height / height)
        val target = IntSize((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
        drawImage(
            bitmap,
            srcOffset = IntOffset(bounds[0], bounds[1]),
            srcSize = IntSize(width, height),
            dstOffset = IntOffset(((size.width - target.width) / 2).roundToInt(), ((size.height - target.height) / 2).roundToInt()),
            dstSize = target,
        )
    }
}

@Preview(name = "Mandarin source artwork", showBackground = true)
@Composable
private fun GardenSourceImagePreview() {
    GardenSourceImage(R.drawable.simple_mandarin, Modifier.size(AppDimensions.Dp120))
}

class DesignAssetPages : PreviewParameterProvider<Int> {
    override val values = (0..3).asSequence()
}

@Preview(name = "Source-derived artwork audit", widthDp = 360, heightDp = 680)
@Composable
fun DesignAssetPreview(
    @PreviewParameter(DesignAssetPages::class) page: Int,
) {
    val assets =
        listOf(
            "cherry" to R.drawable.design_cherry,
            "pine" to R.drawable.design_pine,
            "succulent" to R.drawable.design_succulent,
            "mandarin" to R.drawable.design_mandarin,
            "panel" to R.drawable.design_panel,
            "journal" to R.drawable.design_journal,
            "nav_tile" to R.drawable.design_nav_tile,
            "nav_selected" to R.drawable.design_nav_selected,
            "nav_sprout" to R.drawable.design_nav_sprout,
            "nav_tasks" to R.drawable.design_nav_tasks,
            "nav_tree" to R.drawable.design_nav_tree,
            "nav_shop" to R.drawable.design_nav_shop,
            "nav_journal" to R.drawable.design_nav_journal,
            "water_can" to R.drawable.design_water_can,
            "fertilizer" to R.drawable.design_fertilizer,
            "pump" to R.drawable.design_pump,
            "primary" to R.drawable.design_primary,
            "secondary" to R.drawable.design_secondary,
            "wood_title" to R.drawable.design_wood_title,
            "name_plate" to R.drawable.design_name_plate,
            "care_tray" to R.drawable.design_care_tray,
            "basket" to R.drawable.design_basket,
            "book" to R.drawable.design_book,
            "glass" to R.drawable.design_glass,
            "boots" to R.drawable.design_boots,
            "sprouted_seed" to R.drawable.design_sprouted_seed,
            "home_scene" to R.drawable.design_home_scene,
            "garden_scene" to R.drawable.design_garden_scene,
            "tree_scene" to R.drawable.design_tree_scene,
            "shop_scene" to R.drawable.design_shop_scene,
            "shop_shelf" to R.drawable.design_shop_shelf,
            "task_panel" to R.drawable.design_task_panel,
            "plant_panel" to R.drawable.design_plant_panel,
            "progress_plate" to R.drawable.design_progress_plate,
            "price_badge" to R.drawable.design_price_badge,
            "check_empty" to R.drawable.design_check_empty,
            "check_done" to R.drawable.design_check_done,
            "vine_stem" to R.drawable.design_vine_stem,
            "progress_sprout" to R.drawable.design_progress_sprout,
            "progress_outline" to R.drawable.design_progress_outline,
            "reward" to R.drawable.design_reward,
            "category_icon" to R.drawable.design_category_icon,
            "calendar_icon" to R.drawable.design_calendar_icon,
            "coin_icon" to R.drawable.design_coin_icon,
            "pencil_icon" to R.drawable.design_pencil_icon,
            "task_house" to R.drawable.design_task_house,
            "seed_stall" to R.drawable.design_seed_stall,
            "input" to R.drawable.design_input,
            "counter_badge" to R.drawable.design_counter_badge,
            "hint" to R.drawable.design_hint,
            "seed_packet" to R.drawable.design_seed_packet,
            "empty_basket" to R.drawable.design_empty_basket,
        )
    Column(Modifier.fillMaxSize().background(Cream)) {
        assets.drop(page * 15).take(15).chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (name, resource) ->
                    Column(Modifier.weight(1f).padding(AppDimensions.Dp4), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painterResource(resource),
                            null,
                            Modifier.fillMaxWidth().height(AppDimensions.Dp108),
                            contentScale = ContentScale.Fit,
                        )
                        Text(name, fontSize = AppTypography.Sp10, lineHeight = AppTypography.Sp11, maxLines = 2)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
