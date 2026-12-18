package com.mamxanh.app.feature.tree.presentation.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.app.core.components.design.*
import com.mamxanh.app.feature.tree.presentation.ui.detail.component.rememberEffectCountdownText
import com.mamxanh.app.feature.tree.presentation.ui.detail.component.rememberLiveDewStackState
import com.mamxanh.core.ui.R
import com.mamxanh.shared.localization.AppLanguage
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.model.SUNLIGHT_DEW_RATE_ADD
import com.mamxanh.shared.model.formatGrowthMultiplier
import com.mamxanh.shared.model.sunlightDewLabel

@Composable
fun BioTreeScreen(
    state: TreeScreenState?,
    tab: String,
    onTab: (String) -> Unit,
    onAction: (TreeScreenAction) -> Unit,
    hero: @Composable () -> Unit,
    accessories: @Composable () -> Unit,
    isLoading: Boolean = false,
) {
    val t = state
    if (t ==
        null
    ) {
        if (isLoading) {
            BioCard(Modifier.fillMaxWidth().height(AppDimensions.TreeHeroArtworkHeight), bp.soft, radius = AppRadii.VALUE_26) {}
        } else {
            BioEmpty(
                stringResource(
                    R.string.copy_cay_da_roi_vuon_a1f818,
                ),
                stringResource(
                    R.string.copy_ban_van_co_the_xem_lich_su_trong_bach_thao_92d81b,
                ),
                action = stringResource(R.string.copy_bach_thao_f2ed64),
                onClick = {
                    onAction(TreeScreenAction.Encyclopedia)
                },
            )
        }
        return
    }
    hero()
    BioTabs(
        listOf(
            "care" to stringResource(R.string.copy_cham_soc_7b7df6),
            "info" to stringResource(R.string.copy_thong_tin_4aa16c),
        ),
        if (tab == "info") "info" else "care",
        onTab,
    )
    when (if (tab == "info") "info" else "care") {
        "care" -> {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Bt(
                        if (t.growth ==
                            "dead"
                        ) {
                            stringResource(R.string.copy_cay_da_kho_heo_9c0717)
                        } else {
                            stringResource(R.string.copy_mot_chut_nuoc_nhe_30fe89)
                        },
                        size = AppTypography.SIZE_17,
                        bold = true,
                    )
                    val waterCountdown =
                        if (t.growth != "dead" && t.watered) rememberEffectCountdownText(t.wateredUntil) else null
                    val wateredLabel = stringResource(R.string.copy_da_tuoi_de2042)
                    Bt(
                        if (t.watered) {
                            if (waterCountdown != null) "$wateredLabel · $waterCountdown" else wateredLabel
                        } else {
                            stringResource(R.string.copy_can_tuoi_a0957f)
                        },
                        size = AppTypography.SIZE_12,
                        tint = bp.muted,
                    )
                    Bt(
                        if (t.growth ==
                            "dead"
                        ) {
                            stringResource(R.string.copy_khong_the_hoi_phuc_086975)
                        } else {
                            stringResource(R.string.copy_tuoi_mien_phi_khong_cong_don_de3e6a)
                        },
                        size = AppTypography.SIZE_11,
                        tint = bp.muted,
                    )
                }
                ;BioButton(
                    stringResource(R.string.copy_tuoi_617613),
                    { onAction(TreeScreenAction.Water) },
                    icon = "water",
                    enabled = t.canWater,
                )
            }
            if (t.growth !=
                "dead"
            ) {
                Bt(stringResource(R.string.copy_dinh_duong_3c8978), size = AppTypography.SIZE_17, bold = true)
                Bt(
                    if (t.growth ==
                        "mature"
                    ) {
                        stringResource(R.string.copy_cay_da_truong_thanh_khong_can_bon_them_eeed14)
                    } else if (!t.watered) {
                        stringResource(R.string.copy_tuoi_cay_truoc_khi_bon_phan_cfd0cb)
                    } else if (!t.fertilizerNoteAllowed) {
                        stringResource(R.string.copy_cay_dang_duoc_bon_cho_het_thoi_gian_truoc_khi_dung_t_72bbf2)
                    } else {
                        stringResource(R.string.copy_chon_phan_dang_co_de_bon_cho_cay_540e72)
                    },
                    size = AppTypography.SIZE_12,
                    tint = bp.muted,
                )
                val fertilizerCountdown = rememberEffectCountdownText(t.fertilizerEndsAt)
                val liveDew = rememberLiveDewStackState(t.activeBoosterExpiries, t.activeBoosterCount, t.boosterEndsAt)
                val liveBaseRate = if (fertilizerCountdown != null) t.baseGrowthRateMillis else 1000L
                val liveTotalRate = liveBaseRate + liveDew.activeCount * SUNLIGHT_DEW_RATE_ADD
                val liveMultiplierLabel = if (liveTotalRate > 1000L) formatGrowthMultiplier(liveTotalRate) else ""
                if (liveMultiplierLabel.isNotBlank() || fertilizerCountdown != null || liveDew.activeCount > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp6)) {
                        if (liveMultiplierLabel.isNotBlank()) {
                            val speedLabel =
                                if (AppText.language == AppLanguage.English) {
                                    "Growth speed · $liveMultiplierLabel"
                                } else {
                                    "Tốc độ lớn · $liveMultiplierLabel"
                                }
                            BioTag(speedLabel, "fertilizer", tabularNums = true)
                        }
                        if (fertilizerCountdown != null) {
                            BioTag(
                                if (t.activeFertilizerLabel.isNotBlank()) {
                                    "${t.activeFertilizerLabel} · $fertilizerCountdown"
                                } else {
                                    fertilizerCountdown
                                },
                                "fertilizer",
                                tabularNums = true,
                            )
                        }
                        if (liveDew.activeCount > 0) {
                            val dewLabel = "${sunlightDewLabel()} ×${liveDew.activeCount}"
                            val suffix =
                                liveDew.nextExpiryCountdown?.let { nextText ->
                                    if (liveDew.activeCount > 1) {
                                        if (AppText.language == AppLanguage.English) {
                                            " · Next −1 in $nextText"
                                        } else {
                                            " · Giảm 1 sau $nextText"
                                        }
                                    } else {
                                        " · $nextText"
                                    }
                                }.orEmpty()
                            BioTag("$dewLabel$suffix", "sun", tabularNums = true)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp12)) {
                    t.fertilizers.forEach { p ->
                        BioCard(Modifier.fillMaxWidth(), padding = AppSpacing.VALUE_12, radius = AppRadii.VALUE_18) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp12),
                            ) {
                                Box(
                                    Modifier.size(AppDimensions.Dp32).background(bp.soft, bioShape(AppRadii.VALUE_10)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BioShopItemArtwork(p.id, Modifier.size(AppDimensions.Dp24))
                                }
                                Column(Modifier.weight(1f)) {
                                    Bt(p.name, size = AppTypography.SIZE_12, semi = true)
                                    Bt(
                                        p.subtitleOverride.ifBlank {
                                            stringResource(R.string.copy_0_1_gio_con_2_52cf45, p.rate, p.hours, p.quantity)
                                        },
                                        size = AppTypography.SIZE_11,
                                        tint = bp.muted,
                                    )
                                }
                                BioButton(
                                    if (p.quantity ==
                                        0
                                    ) {
                                        stringResource(R.string.copy_het_a89ea0)
                                    } else {
                                        stringResource(R.string.copy_bon_4fd741)
                                    },
                                    { onAction(TreeScreenAction.Fertilize(p.id)) },
                                    enabled = t.canApplyFertilizer(p),
                                )
                            }
                        }
                    }
                }
                BioTextAction(stringResource(R.string.copy_bo_sung_vat_pham_a4c18c), {
                    onAction(TreeScreenAction.BuyFertilizer)
                }, "next", modifier = Modifier.fillMaxWidth())
            }
        }
        else -> {
            val liveGrowth =
                rememberLiveTreeGrowth(
                    anchor = t.liveGrowth,
                    fallbackStage = t.stage,
                    fallbackStages = t.stages,
                    fallbackProgress = t.progress,
                    fallbackDead = t.growth == "dead",
                    fallbackWatered = t.watered,
                    fallbackMature = t.growth == "mature",
                )
            BioCard(Modifier.fillMaxWidth()) {
                BioFacts(
                    listOf(
                        stringResource(R.string.copy_loai_d0aa6d) to t.speciesName,
                        stringResource(R.string.copy_giai_doan_aa70a1) to "${liveGrowth.stage} / ${liveGrowth.stageCount}",
                        stringResource(R.string.copy_phat_trien_2d33cb) to "${liveGrowth.percentage}%",
                        stringResource(R.string.copy_ngay_trong_2eb870) to t.planted,
                    ),
                )
                Spacer(Modifier.height(AppDimensions.Dp12))
                Bt(t.description, size = AppTypography.SIZE_12, tint = bp.muted)
            }
            BioLink(stringResource(R.string.copy_ho_so_loai_cfff22), "book", { onAction(TreeScreenAction.Species) })
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        if (t.growth ==
            "mature"
        ) {
            BioTextAction(stringResource(R.string.copy_ban_cay_5210c7), { onAction(TreeScreenAction.Sell) })
        }
        ;BioTextAction(stringResource(R.string.copy_don_cay_e3d410), {
            onAction(TreeScreenAction.Remove)
        }, "trash", AppColors.Danger, iconFirst = true)
    }
}

@Preview(showBackground = true, widthDp = 375)
@Composable
private fun BioTreeScreenPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp18)) {
        BioTreeScreen(null, "care", {}, {}, {}, {})
    }
}
