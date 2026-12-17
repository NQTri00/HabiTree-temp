package com.mamxanh.app.core.components.design

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.mamxanh.app.core.components.GardenFontFamily
import com.mamxanh.core.ui.R

@Composable fun Bt(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = AppTypography.SIZE_14,
    tint: Color = bp.ink,
    bold: Boolean = false,
    semi: Boolean = false,
    mono: Boolean = false,
    line: Float =
        size *
            (
                if (size >=
                    AppThemeEffects.LARGE_TEXT_THRESHOLD
                ) {
                    AppThemeEffects.LARGE_LINE_HEIGHT
                } else {
                    AppThemeEffects.BODY_LINE_HEIGHT
                }
            ),
    spacing: Float = AppTypography.TRACKING_0,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    tabularNums: Boolean = false,
) {
    val monoFont = LocalBioMonoFont.current
    Text(
        text,
        modifier,
        color = tint,
        fontSize = size.sp,
        lineHeight = line.sp,
        fontFamily = if (mono)monoFont.family else GardenFontFamily,
        fontWeight =
            if (bold) {
                FontWeight.Bold
            } else if (semi) {
                FontWeight.SemiBold
            } else {
                FontWeight.Normal
            },
        letterSpacing =
            (
                spacing -
                    if (mono &&
                        !monoFont.exact
                    ) {
                        size * AppThemeEffects.MONOSPACE_TRACKING_CORRECTION
                    } else {
                        0f
                    }
            ).sp,
        textAlign = align,
        maxLines = maxLines,
        overflow =
            if (maxLines <
                Int.MAX_VALUE
            ) {
                TextOverflow.Ellipsis
            } else {
                TextOverflow.Clip
            },
        style =
            LocalTextStyle.current.copy(
                fontFeatureSettings = if (tabularNums) "tnum" else null,
                platformStyle =
                    androidx.compose.ui.text
                        .PlatformTextStyle(includeFontPadding = false),
            ),
    )
}

@Composable fun Bi(
    name: String,
    modifier: Modifier = Modifier,
    tint: Color = bp.deep,
    size: Int = AppIcons.SIZE_20,
) {
    val context = LocalContext.current
    val resource = remember(name) { context.resources.getIdentifier("bio_icon_$name", "drawable", context.packageName) }
    if (resource != 0)Icon(painterResource(resource), null, modifier.size(size.dp), tint = tint)
}

@Composable fun BioPlant(
    species: String,
    modifier: Modifier = Modifier,
    dead: Boolean = false,
    tint: Color? = null,
    stage: Int = 0,
    stages: Int = 0,
    careCue: String = "HEALTHY",
    animated: Boolean = false,
    interactive: Boolean = false,
    windScale: Float = 1f,
    blurred: Boolean = false,
) {
    if (mattedStageCountFor(species) > 0) {
        MattedGrowthPlantArtwork(
            species = species,
            stage = stage,
            stages = stages,
            modifier = modifier,
            dead = dead,
            tint = tint,
            careCue = careCue,
            animated = animated,
            interactive = interactive,
            windScale = windScale,
            blurred = blurred,
        )
    } else {
        val motionModifier =
            if (animated) {
                modifier.plantGrowthMotion(
                    species = species,
                    dead = dead,
                    interactive = interactive,
                    stage = stage,
                    stages = stages,
                )
            } else {
                modifier
            }
        BioFallbackPlant(species, motionModifier, dead, tint)
    }
}

@Composable
internal fun BioFallbackPlant(
    species: String,
    modifier: Modifier = Modifier,
    dead: Boolean = false,
    tint: Color? = null,
) {
    val context = LocalContext.current
    val resource = remember(species) { context.resources.getIdentifier("bio_plant_$species", "drawable", context.packageName) }
    if (resource != 0) {
        val filter =
            when {
                tint != null -> ColorFilter.tint(tint)
                dead -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                else -> null
            }
        Image(
            painterResource(resource),
            contentDescription = null,
            modifier = modifier.alpha(if (dead) AppOpacity.VALUE_55 else AppOpacity.VALUE_1),
            contentScale = ContentScale.Fit,
            colorFilter = filter,
        )
    }
}

@Preview(name = "Typography, icon and tree", widthDp = 335, showBackground = true)
@Composable
private fun BioContentPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp12)) {
        Bt(stringResource(R.string.copy_vuon_9e4c10), size = AppTypography.SIZE_27, bold = true)
        Bi("water")
        BioPlant("cherry", Modifier.size(AppDimensions.Dp100))
    }
}
