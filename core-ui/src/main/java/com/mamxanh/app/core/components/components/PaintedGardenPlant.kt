@file:JvmName("SimplePlantComponents")

package com.mamxanh.app.core.components.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.app.core.components.design.AppDimensions
import com.mamxanh.app.core.components.design.AppTypography
import com.mamxanh.app.core.components.design.MattedGrowthPlantArtwork
import com.mamxanh.app.core.components.design.mattedStageCountFor

/** Static specimens inspired by mics; unidentified species remain neutral seed sacks. */
@Composable
fun PaintedGardenPlant(
    speciesId: String,
    modifier: Modifier = Modifier,
    potted: Boolean = false,
) {
    if (mattedStageCountFor(speciesId) > 0) {
        MattedGrowthPlantArtwork(
            species = speciesId,
            stage = 0,
            stages = 0,
            modifier = modifier,
        )
        return
    }
    if (speciesId == "tree") {
        GardenArtwork(GardenArt.TREE, modifier)
    } else {
        SimpleSpeciesPlant(speciesId, modifier, potted)
    }
}

@Preview(name = "Simple reference specimens", widthDp = 360, heightDp = 130)
@Composable
fun SimplePottedPlantsPreview() {
    Row {
        listOf("succulent", "pine", "cherry", "mandarin").forEach {
            PaintedGardenPlant(it, Modifier.weight(1f).height(AppDimensions.Dp120), potted = true)
        }
    }
}

@Preview(name = "All painted nursery species", widthDp = 360, heightDp = 440)
@Composable
fun PaintedGardenPlantPreview() {
    Column {
        val speciesIds = listOf("cherry", "pine", "succulent", "monstera", "ficus", "snake", "cactus", "aloe", "lavender", "pilea")
        speciesIds.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { species ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        PaintedGardenPlant(species, Modifier.fillMaxWidth().height(AppDimensions.Dp90))
                        Text(species, fontSize = AppTypography.Sp11)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
