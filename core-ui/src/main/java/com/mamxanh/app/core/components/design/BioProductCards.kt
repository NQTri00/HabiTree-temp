package com.mamxanh.app.core.components.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.core.ui.R
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey
import com.mamxanh.shared.model.careProducts
import com.mamxanh.shared.model.catalog
import com.mamxanh.shared.model.gardenCosmetics

private const val SEED_SAPLING_FILL = 0.76f

@Composable
fun BioSeedPreviewArtwork(
    species: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        BioPlant(
            species = species,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(AppDimensions.Dp4),
            stage = 0,
            stages = 0,
            tint = bp.deep.copy(alpha = AppOpacity.VALUE_12),
            blurred = true,
        )
        BioPlant(
            species = species,
            modifier =
                Modifier
                    .fillMaxSize(SEED_SAPLING_FILL)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = AppDimensions.Dp4),
            stage = 1,
            stages = 0,
        )
    }
}

data class BioProductDisplay(
    val id: String,
    val name: String,
    val price: Int,
    val seed: Boolean = false,
    val permanent: Boolean = false,
    val tier: String = "",
)

@Composable
fun BioProductCard(
    item: BioProductDisplay,
    modifier: Modifier,
    quantity: Int,
    equippedCan: String,
    inventory: Boolean = false,
    catalogStatus: String? = null,
    known: Boolean = true,
    stage: Int = 0,
    stages: Int = 0,
    onClick: (() -> Unit)? = null,
) {
    val encyclopedia = catalogStatus != null
    val id = item.id
    val seed = item.seed
    BioCard(modifier, padding = AppSpacing.VALUE_12, onClick = onClick) {
        val backdrop =
            Brush.linearGradient(
                listOf(AppColors.SwatchFFFAFAF8, bp.soft),
            )
        Box(
            Modifier
                .fillMaxWidth()
                .height(
                    if (LocalConfiguration.current.screenWidthDp <
                        AppThemeEffects.COMPACT_WIDTH
                    ) {
                        AppDimensions.Dp95
                    } else {
                        AppDimensions.Dp120
                    },
                ).background(backdrop, bioShape(AppRadii.VALUE_15)),
            contentAlignment = Alignment.Center,
        ) {
            if (seed && !encyclopedia) {
                BioSeedPreviewArtwork(id, Modifier.fillMaxSize())
            } else if (seed && known) {
                BioPlant(
                    species = id,
                    modifier = Modifier.fillMaxSize().padding(AppDimensions.Dp6),
                    stage = stage.coerceAtLeast(1),
                    stages = stages,
                )
            } else if (seed) {
                BioPlant(
                    species = id,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(AppDimensions.Dp6),
                    stage = 0,
                    stages = 0,
                    tint = bp.deep.copy(alpha = AppOpacity.VALUE_14),
                    blurred = true,
                )
            } else if (hasCustomShopItemArtwork(id)) {
                BioShopItemArtwork(id, Modifier.fillMaxSize().padding(AppDimensions.Dp6))
            } else {
                Bi(
                    if (item.permanent) "water" else "fertilizer",
                    size = AppIcons.PRODUCT_ARTWORK_SIZE,
                )
            }
        }
        Spacer(Modifier.height(AppDimensions.Dp10))
        Bt(
            item.name,
            Modifier.heightIn(min = AppDimensions.Dp36),
            size = AppTypography.SIZE_13,
            line = AppTypography.LINE_HEIGHT_18_85,
            semi = true,
        )
        Spacer(Modifier.height(AppDimensions.Dp10))
        if (encyclopedia) {
            Bt(
                catalogStatus.orEmpty(),
                size = AppTypography.SIZE_11,
                tint = bp.muted,
                line = AppTypography.LINE_HEIGHT_15_4,
            )
        } else {
            val statusLabel =
                when {
                    inventory && item.permanent ->
                        if (equippedCan == id) {
                            stringResource(R.string.copy_dang_dung_275ca2)
                        } else {
                            stringResource(R.string.copy_trang_bi_9e8e12)
                        }
                    inventory -> "×$quantity"
                    item.permanent && quantity > 0 ->
                        if (equippedCan == id) {
                            stringResource(R.string.copy_dang_dung_275ca2)
                        } else {
                            stringResource(R.string.copy_da_so_huu_822625)
                        }
                    else -> null
                }
            if (statusLabel != null) {
                Bt(
                    statusLabel,
                    size = AppTypography.SIZE_13,
                    tint = bp.deep,
                    line = AppTypography.PRODUCT_PRICE_LINE_HEIGHT,
                )
            } else {
                BioCoinAmount(
                    amount = item.price,
                    textSize = AppTypography.SIZE_13,
                    iconSize = AppIcons.SIZE_14,
                    textColor = bp.deep,
                    mono = true,
                )
            }
            if (seed &&
                !inventory
            ) {
                Bt(bioTier(item.tier), size = AppTypography.SIZE_11, line = AppTypography.LINE_HEIGHT_15_4, tint = bp.muted)
            }
        }
    }
}

@Composable
fun BioAccessoryCard(
    id: String,
    name: String,
    price: Int,
    owned: Boolean,
    equipped: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    BioCard(modifier, padding = AppSpacing.VALUE_12, onClick = onClick) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(
                    if (LocalConfiguration.current.screenWidthDp < AppThemeEffects.COMPACT_WIDTH) {
                        AppDimensions.Dp95
                    } else {
                        AppDimensions.Dp120
                    },
                ).background(Brush.linearGradient(listOf(AppColors.SwatchFFFAFAF8, bp.soft)), bioShape(AppRadii.VALUE_15)),
            contentAlignment = Alignment.Center,
        ) {
            BioShopItemArtwork(id, Modifier.fillMaxSize().padding(AppDimensions.Dp6))
        }
        Spacer(Modifier.height(AppDimensions.Dp10))
        Bt(
            name,
            Modifier.heightIn(min = AppDimensions.Dp36),
            size = AppTypography.SIZE_13,
            line = AppTypography.LINE_HEIGHT_18_85,
            semi = true,
        )
        Spacer(Modifier.height(AppDimensions.Dp10))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (equipped || owned) {
                Bt(
                    if (equipped) {
                        stringResource(R.string.copy_dang_dung_275ca2)
                    } else {
                        stringResource(R.string.copy_da_so_huu_822625)
                    },
                    Modifier.weight(1f),
                    size = AppTypography.SIZE_13,
                    tint = bp.deep,
                )
            } else {
                BioCoinAmount(
                    amount = price,
                    modifier = Modifier.weight(1f),
                    textSize = AppTypography.SIZE_13,
                    iconSize = AppIcons.SIZE_14,
                    textColor = bp.deep,
                    mono = true,
                )
            }
            Box(
                Modifier.size(AppDimensions.Dp27).border(AppDimensions.Dp1, bp.line, RoundedCornerShape(AppDimensions.Dp8)),
                contentAlignment = Alignment.Center,
            ) {
                Bi(
                    if (equipped) {
                        "check"
                    } else if (owned) {
                        "next"
                    } else {
                        "plus"
                    },
                    size = AppIcons.SIZE_14,
                )
            }
        }
    }
}

fun accessoryIcon(id: String) =
    when (id) {
        "tree_ribbon" -> "gift"
        "tree_lantern" -> "sun"
        else -> "spark"
    }

fun bioTier(value: String) =
    when (value.lowercase()) {
        "common" -> AppText.text(TextKey.CopyPhoBien961e77)
        "rare" -> AppText.text(TextKey.CopyHiem82557a)
        "legendary" -> AppText.text(TextKey.CopyHuyenThoai538bf1)
        else -> value
    }

fun commerceProducts(tab: String): List<BioProductDisplay> =
    when (tab) {
        "care" -> careProducts.map { BioProductDisplay(it.id, it.name, it.price, permanent = it.permanent) }
        "accessories" ->
            gardenCosmetics.filter { it.category == "TREE" }.map {
                BioProductDisplay(it.id, it.name, it.price, permanent = it.permanent)
            }
        else -> catalog.sortedBy { it.price }.map { BioProductDisplay(it.id, it.name, it.price, seed = true, tier = it.tier) }
    }

@Preview(name = "Commerce product cards", widthDp = 335, showBackground = true, locale = "en")
@Preview(name = "Commerce product cards", widthDp = 335, showBackground = true, locale = "vi")
@Composable
private fun BioProductCardsPreview() {
    syncBioPreviewLanguage()
    Column {
        BioProductCard(commerceProducts("seeds").first(), Modifier, 0, "") {}
        BioAccessoryCard("tree_ribbon", AppText.text(TextKey.CopyNoDiuDangE01645), 150, false, false, Modifier) {}
    }
}
