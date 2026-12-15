package com.mamxanh.app.presentation.bio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.mamxanh.app.core.components.GardenTypography
import com.mamxanh.app.core.components.design.*
import com.mamxanh.app.core.components.design.AppColors
import com.mamxanh.app.core.components.design.AppDimensions
import com.mamxanh.app.core.components.design.AppOpacity
import com.mamxanh.app.core.components.design.AppRadii
import com.mamxanh.app.core.components.design.AppThemeEffects
import com.mamxanh.app.core.components.design.AppTypography
import com.mamxanh.core.ui.R

@Composable internal fun BioTheme(
    world: BioWorld,
    treeId: String,
    content: @Composable () -> Unit,
) {
    BioTheme(world.treeSpecies(treeId).orEmpty(), content)
}

private const val THEME_TRANSITION_MS = 1_000

@Composable internal fun BioTheme(
    speciesId: String,
    content: @Composable () -> Unit,
) {
    val target = bioPaletteForSpecies(speciesId)
    val inspection = LocalInspectionMode.current
    var fromPalette by remember { mutableStateOf(target) }
    var toPalette by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target, inspection) {
        if (inspection) {
            fromPalette = target
            toPalette = target
            progress.snapTo(1f)
        } else if (target != toPalette) {
            fromPalette = lerpBioPalette(fromPalette, toPalette, progress.value)
            toPalette = target
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = THEME_TRANSITION_MS, easing = FastOutSlowInEasing),
            )
        }
    }
    val palette = lerpBioPalette(fromPalette, toPalette, progress.value)
    val monoFont = rememberBioMonoFont()
    val colorScheme =
        lightColorScheme(
            primary = palette.deep,
            onPrimary = AppColors.White,
            primaryContainer = palette.accent,
            onPrimaryContainer = palette.ink,
            background = palette.bg,
            surface = palette.surface,
            onSurface = palette.ink,
            outline = palette.line,
        )
    CompositionLocalProvider(LocalBioPalette provides palette, LocalBioMonoFont provides monoFont) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GardenTypography,
        ) {
            val touchIndication = remember(target.deep) { BioTouchIndication(target.deep) }
            CompositionLocalProvider(LocalIndication provides touchIndication, content = content)
        }
    }
}

@Composable internal fun BioNav(
    route: String,
    onGo: (String) -> Unit,
) {
    val largeText = LocalDensity.current.fontScale > AppThemeEffects.LARGE_FONT_SCALE
    val parent =
        when (route) {
            "home", "tasks", "garden", "shop", "stats" -> route
            "task", "task-new", "focus", "templates", "insights" -> "tasks"
            "tree", "inventory", "species", "encyclopedia" -> "garden"
            else -> "stats"
        }
    Column(Modifier.fillMaxWidth().background(lerp(bp.bg, AppColors.White, .10f))) {
        HorizontalDivider(color = bp.line, thickness = AppDimensions.Dp1)
        Row(
            Modifier.fillMaxWidth().selectableGroup().height(if (largeText)AppDimensions.Dp110 else AppDimensions.Dp79).padding(
                horizontal =
                    if (LocalConfiguration.current.screenWidthDp <
                        AppThemeEffects.COMPACT_WIDTH
                    ) {
                        AppDimensions.Dp6
                    } else {
                        AppDimensions.Dp10
                    },
                vertical = AppDimensions.Dp10,
            ),
            horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp4),
        ) {
            listOf(
                Triple(
                    "home",
                    BioNavigationIcon.Home,
                    stringResource(R.string.copy_hom_nay_e6747a),
                ),
                Triple(
                    "tasks",
                    BioNavigationIcon.Tasks,
                    stringResource(R.string.copy_viec_818768),
                ),
                Triple(
                    "garden",
                    BioNavigationIcon.Garden,
                    stringResource(R.string.copy_vuon_9e4c10),
                ),
                Triple(
                    "shop",
                    BioNavigationIcon.Shop,
                    stringResource(R.string.copy_tiem_f1ee00),
                ),
                Triple(
                    "stats",
                    BioNavigationIcon.Book,
                    stringResource(R.string.copy_nhat_ky_1e6c3c),
                ),
            ).forEach { (r, icon, label) ->
                val active = parent == r
                val shape = bioShape(AppRadii.VALUE_15)
                val selectedSurface =
                    if (active) {
                        Modifier
                            .background(AppColors.White.copy(alpha = AppOpacity.VALUE_6), shape)
                            .border(AppDimensions.Dp1, AppColors.White.copy(alpha = AppOpacity.VALUE_75), shape)
                    } else {
                        Modifier
                    }
                Column(
                    Modifier
                        .weight(
                            1f,
                        ).fillMaxHeight()
                        .then(selectedSurface)
                        .selectable(selected = active, role = Role.Tab) { onGo(r) }
                        .semantics { contentDescription = label }
                        .padding(top = AppDimensions.Dp5, bottom = AppDimensions.Dp4),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp4),
                ) {
                    BioNavigationGlyph(icon, active)
                    Bt(
                        label,
                        Modifier.clearAndSetSemantics {},
                        size = AppTypography.SIZE_11,
                        line = AppTypography.LINE_HEIGHT_15_4,
                        tint = if (active)bp.deep else bp.muted,
                        semi = active,
                        maxLines = if (largeText)2 else 1,
                        align = TextAlign.Center,
                    )
                    Box(
                        Modifier
                            .width(
                                AppDimensions.Dp12,
                            ).height(
                                AppDimensions.Dp2,
                            ).background(if (active)bp.deep else AppColors.Transparent, RoundedCornerShape(AppDimensions.Dp2)),
                    )
                }
            }
        }
    }
}

@Preview(name = "Home bottom navigation", widthDp = 375, showBackground = true)
@Composable
private fun BioNavPreview() {
    BioNav(route = "home", onGo = {})
}
