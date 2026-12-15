package com.mamxanh.app.core.components.design

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private enum class PlantMotionCategory {
    STATIC,
    SUCCULENT,
    GRASS,
    BROADLEAF,
    WOODY,
}

private data class WindProfile(
    val breezeMinDeg: Float,
    val breezeMaxDeg: Float,
    val breezePeriodMs: Int,
    val gustAmpDeg: Float,
    val gustPeriodMs: Int,
    val breatheScaleMax: Float,
    val pokeImpulseDeg: Float,
)

private const val BREATHE_DURATION_MS = 4000
private const val HINGE_PIVOT_Y = 0.92f
private const val GUST_SHARPNESS = 4.0
private const val SPROUT_AMPLITUDE_SCALE = 0.72f
private const val SAPLING_AMPLITUDE_SCALE = 0.88f
private const val MATURE_AMPLITUDE_SCALE = 1.0f
private const val SPROUT_RATIO_LIMIT = 0.34f
private const val SAPLING_RATIO_LIMIT = 0.67f

private fun motionCategoryFor(species: String): PlantMotionCategory =
    when (species) {
        "cactus" -> PlantMotionCategory.STATIC
        "aloe", "snake", "succulent" -> PlantMotionCategory.SUCCULENT
        "lavender" -> PlantMotionCategory.GRASS
        "pilea", "monstera", "ficus" -> PlantMotionCategory.BROADLEAF
        else -> PlantMotionCategory.WOODY
    }

private fun windProfileFor(category: PlantMotionCategory): WindProfile? =
    when (category) {
        PlantMotionCategory.STATIC -> null
        PlantMotionCategory.SUCCULENT -> WindProfile(0f, 0f, 4000, 0f, 9000, 1.015f, 2.5f)
        PlantMotionCategory.GRASS -> WindProfile(-1.4f, 2.8f, 2600, 2.2f, 7500, 1.010f, 6.5f)
        PlantMotionCategory.BROADLEAF -> WindProfile(-1.0f, 2.0f, 3000, 1.5f, 8200, 1.012f, 5.5f)
        PlantMotionCategory.WOODY -> WindProfile(-0.9f, 1.8f, 3400, 1.4f, 8800, 1.010f, 5.0f)
    }

private fun growthPhaseScale(
    stage: Int,
    stages: Int,
): Float {
    if (stage <= 0 || stages <= 1) return MATURE_AMPLITUDE_SCALE
    val ratio = (stage.toFloat() / stages.toFloat()).coerceIn(0f, 1f)
    return when {
        ratio <= SPROUT_RATIO_LIMIT -> SPROUT_AMPLITUDE_SCALE
        ratio <= SAPLING_RATIO_LIMIT -> SAPLING_AMPLITUDE_SCALE
        else -> MATURE_AMPLITUDE_SCALE
    }
}

fun Modifier.plantGrowthMotion(
    species: String,
    dead: Boolean,
    interactive: Boolean,
    stage: Int = 0,
    stages: Int = 0,
): Modifier =
    composed {
        val profile = windProfileFor(motionCategoryFor(species))
        val context = LocalContext.current
        val reducedMotion =
            remember(context) {
                runCatching {
                    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                }.getOrDefault(false)
            }
        if (dead || profile == null || reducedMotion || LocalInspectionMode.current) {
            return@composed this
        }
        val phaseScale = growthPhaseScale(stage, stages)
        val transition = rememberInfiniteTransition(label = "plant-wind")
        val breezeAngle by transition.animateFloat(
            initialValue = profile.breezeMinDeg * phaseScale,
            targetValue = profile.breezeMaxDeg * phaseScale,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(profile.breezePeriodMs, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "breeze-angle",
        )
        val gustPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(profile.gustPeriodMs, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "gust-phase",
        )
        val gustAngle =
            if (profile.gustAmpDeg > 0f) {
                val wave = sin(gustPhase * PI).coerceAtLeast(0.0).pow(GUST_SHARPNESS)
                (wave * profile.gustAmpDeg * phaseScale).toFloat()
            } else {
                0f
            }
        val breatheScale by transition.animateFloat(
            initialValue = 1f,
            targetValue = profile.breatheScaleMax,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(BREATHE_DURATION_MS, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "breathe-scale",
        )
        this.graphicsLayer {
            transformOrigin = TransformOrigin(0.5f, HINGE_PIVOT_Y)
            rotationZ = breezeAngle + gustAngle
            scaleY = breatheScale
        }
    }

@Preview(showBackground = true)
@Composable
private fun PlantGrowthMotionPreview() {
    Box(Modifier.size(AppDimensions.Dp48).plantGrowthMotion(species = "cherry", dead = false, interactive = true, stage = 5, stages = 9))
}
