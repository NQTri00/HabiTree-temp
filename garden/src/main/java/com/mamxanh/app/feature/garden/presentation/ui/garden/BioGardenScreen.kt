package com.mamxanh.app.feature.garden.presentation.ui.garden
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.app.core.components.design.*
import com.mamxanh.core.ui.R

private object GardenTokens {
    val CareActionGap = AppDimensions.Dp10
    val PlotNumberBottomGap = AppDimensions.Dp6
    val PlotArtworkHeight = AppDimensions.Dp120
    val PlotOutlineRadius = AppDimensions.Dp14
    val PlotOutlineWidth = AppDimensions.Dp1
    val PlotOutlineDash = AppDimensions.Dp3
    val PlotOutlineGap = AppDimensions.Dp3
    val PlotNameTopGap = AppDimensions.Dp10
    val PlotProgressTopGap = AppDimensions.Dp6
    const val EMPTY_PLOT_ALPHA = AppOpacity.VALUE_5
    const val PLOT_CARD_PADDING = AppSpacing.VALUE_12
    const val PLOT_ARTWORK_RADIUS = AppRadii.VALUE_14
    const val EMPTY_PLOT_ICON_SIZE = AppIcons.SIZE_28
    const val PLOT_NAME_SIZE = AppTypography.SIZE_13
    const val PLOT_NUMBER_SIZE = AppTypography.SIZE_10
    const val PLOT_METADATA_SIZE = AppTypography.SIZE_10
}

@Composable
fun BioGardenScreen(
    state: GardenDisplayState,
    onAction: (GardenAction) -> Unit,
) {
    BioIntro(
        stringResource(
            R.string.copy_vuon_cua_ban_ad1c1b,
        ),
        stringResource(
            R.string.copy_tung_mam_dang_lon_4a30e9,
        ),
        stringResource(R.string.copy_0_cay_1_o_trong_964022, state.treeCount, state.emptyPlots),
        {
            BioIconButton("bag", { onAction(GardenAction.Inventory) })
        },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(GardenTokens.CareActionGap)) {
        BioButton(stringResource(R.string.copy_tuoi_tat_ca_3d814a), {
            onAction(GardenAction.WaterAll)
        }, Modifier.weight(1f), "water", enabled = state.canWater)
        BioButton(stringResource(R.string.copy_gieo_cay_31adde), { onAction(GardenAction.PickSeed) }, Modifier.weight(1f), "plus", true)
    }
    val filter = state.filter
    BioChips(
        listOf(
            "all" to stringResource(R.string.copy_tat_ca_49c73a),
            "thirsty" to stringResource(R.string.copy_can_tuoi_a0957f),
            "growing" to stringResource(R.string.copy_dang_lon_40daab),
            "mature" to stringResource(R.string.copy_truong_thanh_8c14d7),
        ),
        filter,
        labelSize = AppTypography.SIZE_12,
        topInset = AppDimensions.Dp0,
    ) { onAction(GardenAction.Filter(it)) }
    val plots = state.plots
    val liveAnchors =
        remember(plots) {
            plots.mapNotNull { entry ->
                val tree = entry.tree ?: return@mapNotNull null
                val id = tree.id.toLongOrNull() ?: return@mapNotNull null
                id to tree.liveGrowth
            }.toMap()
        }
    val liveGrowthById = rememberLiveGardenGrowth(liveAnchors)
    val plotLine = bp.line
    val lockedPlotLine = bp.control
    BioGrid(plots.size) { index, modifier ->
        val entry = plots[index]
        val plot = entry.number
        val t = entry.tree
        val live = t?.id?.toLongOrNull()?.let { liveGrowthById[it] }
        val displayProgress = live?.percentage ?: t?.progress ?: 0
        val displayFraction = live?.stageProgress ?: ((t?.progress ?: 0) / 100f)
        val displayStage = live?.stage ?: t?.stage ?: 0
        val displayDead = live?.dead ?: t?.dead ?: false
        val locked = entry.price != null
        val emptyPlot = t == null && !locked
        val growthLabel = t?.let { "$displayProgress% · ${it.stageLabel}" }.orEmpty()
        val plotModifier =
            when {
                locked ->
                    modifier.drawWithContent {
                        drawContent()
                        val stroke = GardenTokens.PlotOutlineWidth.toPx()
                        inset(stroke / 2) {
                            drawOutline(
                                outline = bioShape().createOutline(size, layoutDirection, this),
                                color = lockedPlotLine,
                                style =
                                    Stroke(
                                        stroke,
                                        pathEffect =
                                            PathEffect.dashPathEffect(
                                                floatArrayOf(GardenTokens.PlotOutlineDash.toPx(), GardenTokens.PlotOutlineGap.toPx()),
                                            ),
                                    ),
                            )
                        }
                    }
                t == null -> modifier
                else -> modifier.semantics { stateDescription = growthLabel }
            }
        BioCard(
            plotModifier,
            tint = if (emptyPlot) AppColors.White.copy(alpha = GardenTokens.EMPTY_PLOT_ALPHA) else bp.surface,
            padding = GardenTokens.PLOT_CARD_PADDING,
            onClick = { onAction(GardenAction.Plot(entry)) },
        ) {
            Column {
                Bt(
                    if (locked) " " else String.format("%02d", plot),
                    size = GardenTokens.PLOT_NUMBER_SIZE,
                    tint = bp.muted,
                    mono = true,
                )
                Spacer(Modifier.height(GardenTokens.PlotNumberBottomGap))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(GardenTokens.PlotArtworkHeight)
                        .background(if (locked) AppColors.Transparent else bp.soft, bioShape(GardenTokens.PLOT_ARTWORK_RADIUS)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (t != null) {
                        BioPlant(
                            species = t.species,
                            modifier = Modifier.fillMaxSize().padding(AppDimensions.Dp6),
                            dead = displayDead,
                            stage = displayStage,
                            stages = t.stages,
                            animated = false,
                        )
                        if (!t.dead && t.growthMultiplierLabel.isNotBlank()) {
                            Box(
                                Modifier
                                    .align(Alignment.TopStart)
                                    .padding(AppDimensions.Dp6)
                                    .background(AppColors.White.copy(alpha = AppOpacity.VALUE_9), bioShape(AppRadii.VALUE_10))
                                    .border(AppDimensions.Dp1, AppColors.White, bioShape(AppRadii.VALUE_10))
                                    .padding(horizontal = AppDimensions.Dp6, vertical = AppDimensions.Dp2),
                                contentAlignment = Alignment.Center,
                            ) {
                                Bt(t.growthMultiplierLabel, size = AppTypography.SIZE_10, tint = bp.deep, semi = true, mono = true)
                            }
                        }
                        if (!t.dead && (t.watered || t.fertilized || t.activeBoosterCount > 0)) {
                            Column(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(AppDimensions.Dp6),
                                verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp4),
                            ) {
                                if (t.watered) {
                                    Box(
                                        Modifier
                                            .size(AppDimensions.Dp24)
                                            .background(AppColors.White.copy(alpha = AppOpacity.VALUE_9), CircleShape)
                                            .border(AppDimensions.Dp1, AppColors.White, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Bi("water", size = AppIcons.SIZE_14, tint = bp.deep)
                                    }
                                }
                                if (t.fertilized || t.activeBoosterCount > 0) {
                                    Box(
                                        Modifier
                                            .size(AppDimensions.Dp24)
                                            .background(bp.accent.copy(alpha = AppOpacity.VALUE_75), CircleShape)
                                            .border(AppDimensions.Dp1, AppColors.White, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Bi(
                                            if (t.activeBoosterCount > 0 && !t.fertilized) "sun" else "fertilizer",
                                            size = AppIcons.SIZE_14,
                                            tint = bp.deep,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Bi("plus", size = GardenTokens.EMPTY_PLOT_ICON_SIZE)
                    }
                    if (emptyPlot) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRoundRect(
                                plotLine,
                                cornerRadius = CornerRadius(GardenTokens.PlotOutlineRadius.toPx()),
                                style =
                                    Stroke(
                                        GardenTokens.PlotOutlineWidth.toPx(),
                                        pathEffect =
                                            PathEffect.dashPathEffect(
                                                floatArrayOf(GardenTokens.PlotOutlineDash.toPx(), GardenTokens.PlotOutlineGap.toPx()),
                                            ),
                                    ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(GardenTokens.PlotNameTopGap))
                val name =
                    when {
                        t != null -> t.name
                        locked -> stringResource(R.string.copy_them_o_trong_9979ac)
                        else -> stringResource(R.string.copy_gieo_cay_31adde)
                    }
                Bt(name, size = GardenTokens.PLOT_NAME_SIZE, semi = true, maxLines = 1)
                Spacer(Modifier.height(GardenTokens.PlotProgressTopGap))
                if (t != null) {
                    BioProgress(displayFraction, Modifier.clearAndSetSemantics { })
                    Spacer(Modifier.height(AppDimensions.Dp4))
                    Bt(growthLabel, Modifier.clearAndSetSemantics { }, size = GardenTokens.PLOT_METADATA_SIZE, tint = bp.muted)
                } else {
                    Bt(
                        if (locked) {
                            stringResource(
                                R.string.copy_0_xu_251e68,
                                entry.price ?: 0,
                            )
                        } else {
                            stringResource(R.string.copy_mot_khoi_dau_moi_280995)
                        },
                        size = GardenTokens.PLOT_METADATA_SIZE,
                        tint = bp.muted,
                    )
                }
            }
        }
    }
    if (plots.isEmpty() && !state.isLoading) {
        BioEmpty(
            stringResource(R.string.copy_chua_co_cay_o_day_1f9b1f),
            stringResource(R.string.copy_chon_bo_loc_khac_de_xem_6bf49e),
        )
    }
    BioLink(stringResource(R.string.copy_bach_thao_f2ed64), "book", {
        onAction(GardenAction.Encyclopedia)
    }, stringResource(R.string.copy_0_loai_cay_921e87, state.speciesCount))
}

@Preview(showBackground = true, widthDp = 375)
@Composable
private fun BioGardenScreenPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp18)) {
        BioGardenScreen(GardenDisplayState("all", 0, 2, 6, false, listOf(GardenDisplayPlot(1), GardenDisplayPlot(2))), {})
    }
}
