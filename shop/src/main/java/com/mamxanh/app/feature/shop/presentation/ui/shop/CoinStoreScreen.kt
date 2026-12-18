package com.mamxanh.app.feature.shop.presentation.ui.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import com.mamxanh.app.core.components.design.AppColors
import com.mamxanh.app.core.components.design.AppDimensions
import com.mamxanh.app.core.components.design.AppIcons
import com.mamxanh.app.core.components.design.AppOpacity
import com.mamxanh.app.core.components.design.AppRadii
import com.mamxanh.app.core.components.design.AppSpacing
import com.mamxanh.app.core.components.design.AppTypography
import com.mamxanh.app.core.components.design.Bi
import com.mamxanh.app.core.components.design.BioButton
import com.mamxanh.app.core.components.design.BioCard
import com.mamxanh.app.core.components.design.BioCoinAmount
import com.mamxanh.app.core.components.design.BioGrid
import com.mamxanh.app.core.components.design.BioIconButton
import com.mamxanh.app.core.components.design.BioShopItemArtwork
import com.mamxanh.app.core.components.design.BioTag
import com.mamxanh.app.core.components.design.Bt
import com.mamxanh.app.core.components.design.bioShape
import com.mamxanh.app.core.components.design.bp
import com.mamxanh.app.core.components.design.formatCompactCoins
import com.mamxanh.shared.localization.AppLanguage
import com.mamxanh.shared.localization.AppText

private data class CoinStoreBundle(
    val id: String,
    val titleEn: String,
    val titleVi: String,
    val coins: Int,
    val priceUsd: String,
    val badgeEn: String = "",
    val badgeVi: String = "",
)

private val COIN_STORE_BUNDLES =
    listOf(
        CoinStoreBundle(
            id = "coin_pack_1",
            titleEn = "Handful of Coins",
            titleVi = "Nắm xu nhỏ",
            coins = 500,
            priceUsd = "$0.99",
        ),
        CoinStoreBundle(
            id = "coin_pack_2",
            titleEn = "Pouch of Coins",
            titleVi = "Túi xu đầy",
            coins = 1800,
            priceUsd = "$2.99",
            badgeEn = "Popular",
            badgeVi = "Phổ biến",
        ),
        CoinStoreBundle(
            id = "coin_pack_3",
            titleEn = "Basket of Coins",
            titleVi = "Giỏ xu vườn",
            coins = 4500,
            priceUsd = "$5.99",
        ),
        CoinStoreBundle(
            id = "coin_pack_4",
            titleEn = "Treasure Chest",
            titleVi = "Rương kho báu",
            coins = 12000,
            priceUsd = "$12.99",
            badgeEn = "Best Value",
            badgeVi = "Tiết kiệm nhất",
        ),
    )

private const val FREE_AD_COINS = 50
private const val FREE_AD_MAX = 3

@Composable
fun CoinStoreScreen(
    coins: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    adRemaining: Int = FREE_AD_MAX,
) {
    val isEn = AppText.language == AppLanguage.English
    Column(
        modifier
            .fillMaxSize()
            .background(bp.bg),
    ) {
        // Dedicated standalone header (no bottom navigation bar; close/back only)
        Row(
            Modifier
                .fillMaxWidth()
                .height(AppDimensions.Dp71)
                .padding(horizontal = AppDimensions.Dp16, vertical = AppDimensions.Dp10),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp8),
        ) {
            BioIconButton("back", onClose)
            Bt(
                if (isEn) "Coin Store" else "Cửa hàng xu",
                Modifier.weight(1f),
                size = AppTypography.SIZE_17,
                bold = true,
                maxLines = 1,
            )
            Row(
                Modifier
                    .heightIn(min = AppDimensions.Dp36)
                    .background(AppColors.SwatchFFFFFDF5, RoundedCornerShape(AppDimensions.Dp30))
                    .border(AppDimensions.Dp1, AppColors.SwatchFFD8D0BD, RoundedCornerShape(AppDimensions.Dp30))
                    .padding(horizontal = AppDimensions.Dp10, vertical = AppDimensions.Dp7),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp5),
            ) {
                Bi("coin", size = AppIcons.SIZE_15, tint = AppColors.SwatchFF765F27)
                Bt(formatCompactCoins(coins), size = AppTypography.SIZE_12, mono = true)
            }
            BioIconButton("close", onClose, tint = bp.muted)
        }
        Box(
            Modifier
                .padding(horizontal = AppDimensions.Dp24)
                .fillMaxWidth()
                .height(AppDimensions.Dp1)
                .background(Brush.horizontalGradient(listOf(bp.line, AppColors.Transparent))),
        )

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppDimensions.Dp20, vertical = AppDimensions.Dp16),
            verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp16),
        ) {
            Bt(
                if (isEn) "Free Daily Coins" else "Xu miễn phí mỗi ngày",
                size = AppTypography.SIZE_15,
                bold = true,
            )
            val adAvailable = adRemaining > 0
            BioCard(
                Modifier.fillMaxWidth(),
                padding = AppSpacing.VALUE_14,
                radius = AppRadii.VALUE_18,
                onClick = {},
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp14),
                ) {
                    Box(
                        Modifier
                            .size(AppDimensions.Dp76)
                            .background(
                                Brush.linearGradient(listOf(AppColors.SwatchFFFAFAF8, bp.soft)),
                                bioShape(AppRadii.VALUE_15),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        BioShopItemArtwork("coin_pack_ads", Modifier.fillMaxSize().padding(AppDimensions.Dp6))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppDimensions.Dp4)) {
                        Bt(
                            if (isEn) "Watch Ad" else "Xem QC",
                            size = AppTypography.SIZE_14,
                            semi = true,
                            maxLines = 1,
                        )
                        BioCoinAmount(
                            amount = FREE_AD_COINS,
                            textSize = AppTypography.SIZE_13,
                            iconSize = AppIcons.SIZE_14,
                            textColor = bp.deep,
                            mono = true,
                            semi = true,
                        )
                    }
                    val adShape = RoundedCornerShape(AppRadii.VALUE_15)
                    Row(
                        Modifier
                            .heightIn(min = AppDimensions.Dp40)
                            .alpha(if (adAvailable) AppOpacity.VALUE_1 else AppOpacity.VALUE_45)
                            .clip(adShape)
                            .background(if (adAvailable) AppColors.White else bp.soft, adShape)
                            .border(AppDimensions.Dp1, bp.line, adShape)
                            .clickable(enabled = adAvailable, onClick = {})
                            .padding(horizontal = AppDimensions.Dp12, vertical = AppDimensions.Dp8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp5),
                    ) {
                        Bi("play", size = AppIcons.SIZE_12, tint = bp.deep)
                        Bt(
                            if (isEn) "Watch ($adRemaining/$FREE_AD_MAX)" else "Xem ($adRemaining/$FREE_AD_MAX)",
                            size = AppTypography.SIZE_12,
                            semi = true,
                            tint = bp.deep,
                        )
                    }
                }
            }

            Bt(
                if (isEn) "Coin Bundles" else "Gói xu",
                size = AppTypography.SIZE_15,
                bold = true,
            )
            BioGrid(COIN_STORE_BUNDLES.size) { index, cardModifier ->
                val bundle = COIN_STORE_BUNDLES[index]
                val badge = if (isEn) bundle.badgeEn else bundle.badgeVi
                BioCard(
                    cardModifier,
                    padding = AppSpacing.VALUE_12,
                    radius = AppRadii.VALUE_18,
                    onClick = {},
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(AppDimensions.Dp110)
                            .background(
                                Brush.linearGradient(listOf(AppColors.SwatchFFFAFAF8, bp.soft)),
                                bioShape(AppRadii.VALUE_15),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        BioShopItemArtwork(bundle.id, Modifier.fillMaxSize().padding(AppDimensions.Dp6))
                        if (badge.isNotBlank()) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(AppDimensions.Dp6),
                            ) {
                                BioTag(badge)
                            }
                        }
                    }
                    Spacer(Modifier.height(AppDimensions.Dp10))
                    Bt(
                        if (isEn) bundle.titleEn else bundle.titleVi,
                        size = AppTypography.SIZE_13,
                        semi = true,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(AppDimensions.Dp4))
                    BioCoinAmount(
                        amount = bundle.coins,
                        textSize = AppTypography.SIZE_14,
                        iconSize = AppIcons.SIZE_15,
                        textColor = bp.deep,
                        mono = true,
                        bold = true,
                    )
                    Spacer(Modifier.height(AppDimensions.Dp10))
                    BioButton(
                        label = bundle.priceUsd,
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(AppDimensions.Dp16))
        }
    }
}
