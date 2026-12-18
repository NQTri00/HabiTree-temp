package com.mamxanh.app.feature.shop.presentation.ui.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.mamxanh.app.core.components.design.*
import com.mamxanh.core.ui.R

private const val QUANTITY_BUTTON_SYMBOL_SIZE = 20
private const val MAX_QUANTITY_DIGITS = 2
private const val MIN_PURCHASE_QUANTITY = 1
private const val MAX_PURCHASE_QUANTITY = 99

fun parsePurchaseQuantityInput(raw: String): Int? {
    val digits = raw.filter(Char::isDigit)
    if (digits.isEmpty()) return null
    return digits.toIntOrNull()?.coerceIn(MIN_PURCHASE_QUANTITY, MAX_PURCHASE_QUANTITY)
}

@Composable
fun BioPurchaseBody(
    id: String,
    item: BioPurchaseDetails,
    seed: Boolean,
    permanent: Boolean,
    total: Int,
    full: Boolean,
    coins: Int,
    stock: Int,
    quantity: Int,
    quantityBusy: Boolean,
    onQuantity: (Int) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp16),
    ) {
        if (seed) {
            BioSeedPreviewArtwork(
                id,
                Modifier
                    .size(AppDimensions.Dp90)
                    .background(bp.soft, bioShape(AppRadii.VALUE_15)),
            )
        } else {
            Box(
                Modifier.size(AppDimensions.Dp90).background(bp.soft, bioShape(AppRadii.VALUE_15)),
                contentAlignment = Alignment.Center,
            ) {
                BioShopItemArtwork(id, Modifier.fillMaxSize().padding(AppDimensions.Dp6))
            }
        }
        Column(Modifier.weight(1f)) {
            Bt(item.name, size = AppTypography.SIZE_17, bold = true)
            BioCoinAmount(
                amount = item.price,
                textSize = AppTypography.SIZE_12,
                iconSize = AppIcons.SIZE_12,
                textColor = bp.muted,
                mono = true,
            )
            val inInventory = stringResource(R.string.copy_trong_tui_0_79a061, stock)
            Bt(inInventory, size = AppTypography.SIZE_12, tint = bp.muted)
        }
    }
    Bt(
        item.description.ifBlank {
            if (permanent) {
                stringResource(
                    R.string.copy_tuoi_trong_0_gio_dung_lau_dai_7c36d5,
                    item.hours,
                )
            } else {
                stringResource(
                    R.string.copy_0_trong_1_gio_dung_khi_cay_da_tuoi_mot_lan_moi_24_gi_acf259,
                    item.rate,
                    item.hours,
                )
            }
        },
        size = AppTypography.SIZE_12,
        tint = bp.muted,
    )
    if (seed) {
        BioTag(
            stringResource(R.string.copy_0_giai_doan_26f2b4, bioTier(item.tier), item.stages),
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (!permanent) {
        BioPurchaseQuantity(
            quantity = quantity,
            busy = quantityBusy,
            onQuantity = onQuantity,
        )
    }
    BioMetrics(
        listOf(
            stringResource(R.string.copy_tong_13fdba) to formatCompactCoins(total),
            stringResource(R.string.copy_vi_39a29f) to formatCompactCoins(coins),
            (
                if (coins <
                    total
                ) {
                    stringResource(R.string.copy_can_them_e011ae)
                } else {
                    stringResource(R.string.copy_con_lai_b3edb1)
                }
            ) to
                formatCompactCoins(kotlin.math.abs(coins - total)),
        ),
        compact = true,
    )
    if (coins <
        total
    ) {
        Bt(
            stringResource(
                R.string.copy_khoang_0_ngay_uoc_tinh_40_xu_ngay_8be6c6,
                kotlin.math
                    .ceil(
                        (total - coins) / 40.0,
                    ).toInt(),
            ),
            size = AppTypography.SIZE_12,
            tint = bp.muted,
        )
    }
    if (seed &&
        full
    ) {
        Bt(
            stringResource(R.string.copy_vuon_da_day_ban_van_co_the_mua_hat_vao_tui_e14bdf),
            size = AppTypography.SIZE_12,
            tint = bp.muted,
        )
    }
}

@Composable
fun BioPurchaseQuantity(
    quantity: Int,
    busy: Boolean,
    onQuantity: (Int) -> Unit,
) {
    var draft by remember { mutableStateOf(quantity.toString()) }
    var lastExternal by remember { mutableIntStateOf(quantity) }
    if (quantity != lastExternal) {
        draft = quantity.toString()
        lastExternal = quantity
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp25, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PurchaseQuantityButton(
            symbol = "\u2212",
            label = stringResource(R.string.shop_decrease_quantity),
            enabled = quantity > MIN_PURCHASE_QUANTITY && !busy,
            onClick = { onQuantity(quantity - 1) },
        )
        BioField(
            "",
            draft,
            { raw ->
                val digits = raw.filter(Char::isDigit).take(MAX_QUANTITY_DIGITS)
                draft = digits
                val parsed = parsePurchaseQuantityInput(digits)
                if (parsed != null) {
                    lastExternal = parsed
                    onQuantity(parsed)
                }
            },
            Modifier.width(AppDimensions.Dp65).onFocusChanged { focusState ->
                if (!focusState.isFocused && draft.isEmpty()) {
                    draft = quantity.toString()
                }
            },
            number = true,
            centered = true,
            accessibilityLabel = stringResource(R.string.shop_purchase_quantity),
            enabled = !busy,
        )
        PurchaseQuantityButton(
            symbol = "+",
            label = stringResource(R.string.shop_increase_quantity),
            enabled = quantity < MAX_PURCHASE_QUANTITY && !busy,
            onClick = { onQuantity(quantity + 1) },
        )
    }
}

@Composable
private fun PurchaseQuantityButton(
    symbol: String,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(AppDimensions.Dp14)
    Box(
        Modifier
            .size(width = AppDimensions.Dp48, height = AppDimensions.Dp52)
            .alpha(if (enabled) AppOpacity.VALUE_1 else AppOpacity.VALUE_45)
            .background(bp.surface, shape)
            .border(AppDimensions.Dp1, bp.line, shape)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Bt(symbol, size = QUANTITY_BUTTON_SYMBOL_SIZE)
    }
}

@Preview(name = "Shop seed checkout", widthDp = 335, showBackground = true, locale = "en")
@Preview(name = "Shop seed checkout", widthDp = 335, showBackground = true, locale = "vi")
@Composable
private fun ShopSeedCheckoutPreview() {
    syncBioPreviewLanguage()
    val id = "succulent"
    val item = checkNotNull(shopPurchaseProduct(id)).details
    Column {
        BioPurchaseBody(
            id = id,
            item = item,
            seed = true,
            permanent = false,
            total = item.price,
            full = false,
            coins = 620,
            stock = 1,
            quantity = 1,
            quantityBusy = false,
            onQuantity = {},
        )
    }
}
