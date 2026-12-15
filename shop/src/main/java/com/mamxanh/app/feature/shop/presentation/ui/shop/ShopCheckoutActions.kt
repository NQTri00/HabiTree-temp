package com.mamxanh.app.feature.shop.presentation.ui.shop

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.app.core.components.design.BioButton
import com.mamxanh.app.core.components.design.syncBioPreviewLanguage
import com.mamxanh.core.ui.R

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

    BioButton(
        stringResource(if (permanent && !owned) R.string.copy_de_sau_9be0a7 else R.string.copy_huy_74fcd3),
        dismiss,
        Modifier.weight(1f),
        secondary = true,
        enabled = canDismiss,
    )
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
