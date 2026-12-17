package com.mamxanh.app.feature.catalog.presentation.ui.species

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.app.core.components.design.*
import com.mamxanh.app.feature.catalog.presentation.model.SpeciesDisplay
import com.mamxanh.core.ui.R

private const val LARGE_TEXT_FACT_VALUE_WEIGHT = 1.25f

@Composable
fun SpeciesScreen(
    state: SpeciesDisplay,
    onTree: (String) -> Unit,
    onShop: () -> Unit,
) {
    val largeText = LocalDensity.current.fontScale > AppThemeEffects.LARGE_FONT_SCALE
    BioCard(Modifier.fillMaxWidth(), bp.soft, padding = AppSpacing.VALUE_18, radius = AppRadii.VALUE_26) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            BioTag(
                state.tier + " · " + state.status,
            )
            val unlocked = state.discovered || state.owned > 0 || state.highest > 0
            if (unlocked) {
                Spacer(Modifier.height(AppDimensions.Dp2))
                BioPlant(
                    species = state.id,
                    modifier = Modifier.fillMaxWidth().height(AppDimensions.TreeHeroArtworkHeight),
                    stage = state.highest.coerceAtLeast(1),
                    stages = state.stages,
                    animated = true,
                )
            } else {
                Spacer(Modifier.height(AppDimensions.Dp2))
                BioPlant(
                    species = state.id,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(AppDimensions.TreeHeroArtworkHeight)
                            .blur(AppDimensions.Dp6, BlurredEdgeTreatment.Unbounded),
                    stage = 0,
                    stages = 0,
                    tint = bp.deep.copy(alpha = AppOpacity.VALUE_14),
                )
            }
            Bt(state.name, size = AppTypography.SIZE_27, bold = true, spacing = AppTypography.TRACKING_MINUS_1, align = TextAlign.Center)
            Bt(state.description, size = AppTypography.SIZE_12, tint = bp.muted, align = TextAlign.Center)
        }
    }
    BioSection(stringResource(R.string.copy_cac_giai_doan_0_1_bee217, state.highest, state.stages))
    BioGrid(state.stages, if (largeText) 2 else 3) { index, modifier ->
        val reached = index < state.highest
        val status = stringResource(if (reached) R.string.copy_da_dat_1b9e88 else R.string.copy_chua_dat_f4aa8f)
        Column(
            modifier
                .background(if (reached) bp.soft else bp.surface.copy(alpha = AppOpacity.VALUE_3), RoundedCornerShape(AppDimensions.Dp12))
                .semantics(mergeDescendants = true) { stateDescription = status }
                .padding(vertical = AppDimensions.Dp8),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp5),
        ) {
            Box(Modifier.fillMaxWidth().height(AppDimensions.SpeciesStageArtworkHeight), contentAlignment = Alignment.Center) {
                if (reached) {
                    BioPlant(state.id, Modifier.fillMaxSize().padding(AppDimensions.Dp4), stage = index + 1, stages = state.stages)
                } else {
                    BioPlant(
                        species = state.id,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(AppDimensions.Dp4)
                                .blur(AppDimensions.Dp4, BlurredEdgeTreatment.Unbounded),
                        stage = index + 1,
                        stages = state.stages,
                        tint = bp.deep.copy(alpha = AppOpacity.VALUE_12),
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(AppDimensions.Dp4)
                            .background(AppColors.White.copy(alpha = AppOpacity.VALUE_8), RoundedCornerShape(AppDimensions.Dp12))
                            .padding(AppDimensions.Dp3),
                        contentAlignment = Alignment.Center,
                    ) {
                        Bi("lock", size = AppIcons.SIZE_12, tint = bp.deep)
                    }
                }
            }
            Bt("${index + 1}/${state.stages}", size = AppTypography.SIZE_11, mono = true, tint = if (reached) bp.deep else bp.muted)
        }
    }
    BioCard(Modifier.fillMaxWidth()) {
        BioFacts(
            listOf(
                stringResource(R.string.copy_da_trong_42fa2b) to state.planted.toString(),
                stringResource(R.string.copy_trong_tui_905deb) to state.owned.toString(),
                stringResource(R.string.copy_dang_song_e3573d) to state.living.toString(),
                stringResource(R.string.copy_trong_dau_tien_2e1aed) to bioDisplayDate(state.firstPlanted),
                stringResource(R.string.copy_truong_thanh_dau_dd677a) to bioDisplayDate(state.firstMatured),
                stringResource(R.string.copy_cay_cao_nhat_dang_song_7d778f) to
                    (state.highestTree?.let { "$it/${state.stages}" } ?: stringResource(R.string.copy_chua_co_bc2b97)),
            ),
            maxValueWeight = if (largeText) LARGE_TEXT_FACT_VALUE_WEIGHT else 1f,
        )
    }
    BioDetails(stringResource(R.string.copy_cham_soc_loai_f520bc)) {
        Bt(
            stringResource(R.string.copy_binh_tuoi_8_12_18_24_gio_bon_phan_khi_cay_dang_lon_v_cf24d9),
            size = AppTypography.SIZE_12,
            tint = bp.muted,
        )
    }
    state.trees.forEach { BioLink(it.name, "garden", { onTree(it.id) }) }
    BioButton(stringResource(R.string.copy_tim_hat_a56320), onShop, Modifier.fillMaxWidth(), "shop")
}

@Preview(showBackground = true, widthDp = 375)
@Composable
private fun SpeciesScreenPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp18)) {
        SpeciesScreen(
            SpeciesDisplay("cherry", "Spring cherry", "", "Rare", "Undiscovered", false, 0, 9, 0, 0, 0, "", "", null, emptyList()),
            {},
            {},
        )
    }
}
