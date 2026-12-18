package com.mamxanh.app.feature.shop.presentation.ui.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.app.core.components.design.AppColors
import com.mamxanh.app.core.components.design.AppDimensions
import com.mamxanh.app.core.components.design.AppIcons
import com.mamxanh.app.core.components.design.AppOpacity
import com.mamxanh.app.core.components.design.AppRadii
import com.mamxanh.app.core.components.design.AppTypography
import com.mamxanh.app.core.components.design.Bi
import com.mamxanh.app.core.components.design.BioButton
import com.mamxanh.app.core.components.design.Bt
import com.mamxanh.app.core.components.design.bp
import com.mamxanh.app.core.components.design.syncBioPreviewLanguage
import com.mamxanh.core.ui.R
import com.mamxanh.shared.localization.AppLanguage
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.model.SUNLIGHT_DEW_DAILY_ADS_MAX
import com.mamxanh.shared.model.SUNLIGHT_DEW_ID

@Composable
fun RowScope.ShopCheckoutActions(
    id: String,
    seed: Boolean,
    permanent: Boolean,
    owned: Boolean,
    full: Boolean,
    quantity: Int,
    equippedCan: String,
    pendingPurchase: ShopPendingAction?,
    canDismiss: Boolean,
    canSubmit: Boolean,
    dismiss: () -> Unit,
    confirmCheckout: ((ShopPendingAction) -> Unit)?,
    adRemaining: Int = SUNLIGHT_DEW_DAILY_ADS_MAX,
    adMax: Int = SUNLIGHT_DEW_DAILY_ADS_MAX,
    onWatchAd: () -> Unit = {},
) {
    if (seed) {
        val buyAndPlantLabel =
            when {
                pendingPurchase == ShopPendingAction.BuyAndPlant -> R.string.copy_dang_mua_c2f9ae
                quantity > 1 -> R.string.copy_mua_gieo_1_690d4f
                else -> R.string.copy_mua_gieo_754323
            }
        BioButton(
            stringResource(buyAndPlantLabel),
            {
                confirmCheckout?.invoke(ShopPendingAction.BuyAndPlant)
            },
            Modifier.weight(1f),
            secondary = true,
            enabled = !full && canSubmit,
        )
        val buyOnlyLabel =
            if (pendingPurchase == ShopPendingAction.Buy) {
                R.string.copy_dang_mua_c2f9ae
            } else {
                R.string.copy_mua_c86bcd
            }
        BioButton(
            stringResource(buyOnlyLabel),
            {
                confirmCheckout?.invoke(ShopPendingAction.Buy)
            },
            Modifier.weight(1f),
            enabled = canSubmit,
        )
        return
    }

    val supportsWatchAd = id == SUNLIGHT_DEW_ID
    if (supportsWatchAd) {
        val adAvailable = adRemaining > 0
        val adLabel =
            if (AppText.language == AppLanguage.English) {
                "Watch Ads ($adRemaining/$adMax)"
            } else {
                "Xem QC ($adRemaining/$adMax)"
            }
        val shape = RoundedCornerShape(AppRadii.VALUE_15)
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = AppDimensions.Dp44)
                .alpha(if (adAvailable) AppOpacity.VALUE_1 else AppOpacity.VALUE_45)
                .clip(shape)
                .background(if (adAvailable) AppColors.White else bp.soft, shape)
                .border(AppDimensions.Dp1, bp.line, shape)
                .clickable(enabled = adAvailable, onClick = onWatchAd)
                .padding(horizontal = AppDimensions.Dp10, vertical = AppDimensions.Dp10),
            horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp6, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Bi("play", size = AppIcons.SIZE_14, tint = bp.deep)
            Bt(adLabel, size = AppTypography.SIZE_12, semi = true, tint = bp.deep, maxLines = 1)
        }
    }
    val equipped = permanent && owned && equippedCan == id
    val label =
        when {
            pendingPurchase == ShopPendingAction.Buy || pendingPurchase == ShopPendingAction.BuyAndEquip ->
                R.string.copy_dang_mua_c2f9ae
            equipped -> R.string.copy_dang_dung_275ca2
            permanent && owned -> R.string.copy_trang_bi_9e8e12
            permanent -> R.string.copy_mua_trang_bi_33a520
            else -> R.string.copy_mua_c86bcd
        }
    val action =
        when {
            permanent && owned -> ShopPendingAction.Equip
            permanent -> ShopPendingAction.BuyAndEquip
            else -> ShopPendingAction.Buy
        }
    BioButton(
        stringResource(label),
        { confirmCheckout?.invoke(action) },
        Modifier.weight(1f),
        enabled = canSubmit && canDismiss && !equipped,
    )
}

@Preview(name = "Seed checkout actions", widthDp = 335, showBackground = true, locale = "en")
@Preview(name = "Seed checkout actions", widthDp = 335, showBackground = true, locale = "vi")
@Composable
private fun ShopCheckoutActionsPreview() {
    syncBioPreviewLanguage()
    Row {
        ShopCheckoutActions(
            id = "succulent",
            seed = true,
            permanent = false,
            owned = false,
            full = false,
            quantity = 2,
            equippedCan = "",
            pendingPurchase = null,
            canDismiss = true,
            canSubmit = true,
            dismiss = {},
            confirmCheckout = {},
        )
    }
}
