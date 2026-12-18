package com.mamxanh.app.core.components.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import java.util.Locale
import kotlin.math.abs

private const val COMPACT_COIN_THRESHOLD = 100_000L
private const val THOUSAND = 1_000.0
private const val MILLION = 1_000_000.0
private const val BILLION = 1_000_000_000.0
private const val TRILLION = 1_000_000_000_000.0

/**
 * Formats coin counts cleanly for compact pills and shop cards:
 * - Below 100,000: full integer ("0", "200", "99999")
 * - At/above threshold: x,xx with k / M / B / T suffix ("100,00k", "1,00M", "100,00M", "1,50B")
 */
fun formatCompactCoins(amount: Long): String {
    val sign = if (amount < 0L) "-" else ""
    val value = abs(amount)
    if (value < COMPACT_COIN_THRESHOLD) return "$sign$value"
    val (scaled, suffix) =
        when {
            value >= TRILLION -> value / TRILLION to "T"
            value >= BILLION -> value / BILLION to "B"
            value >= MILLION -> value / MILLION to "M"
            else -> value / THOUSAND to "k"
        }
    val formatted = String.format(Locale.US, "%.2f", scaled).replace('.', ',')
    return "$sign$formatted$suffix"
}

fun formatCompactCoins(amount: Int): String = formatCompactCoins(amount.toLong())

@Composable
fun BioCoinAmount(
    amount: Long,
    modifier: Modifier = Modifier,
    textSize: Int = AppTypography.SIZE_13,
    iconSize: Int = AppIcons.SIZE_14,
    textColor: Color = bp.deep,
    mono: Boolean = false,
    semi: Boolean = false,
    bold: Boolean = false,
    suffix: String = "",
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimensions.Dp4),
    ) {
        Bi("coin", size = iconSize, tint = AppColors.SwatchFF765F27)
        Bt(
            text = formatCompactCoins(amount) + suffix,
            size = textSize,
            tint = textColor,
            mono = mono,
            semi = semi,
            bold = bold,
            maxLines = 1,
        )
    }
}

@Composable
fun BioCoinAmount(
    amount: Int,
    modifier: Modifier = Modifier,
    textSize: Int = AppTypography.SIZE_13,
    iconSize: Int = AppIcons.SIZE_14,
    textColor: Color = bp.deep,
    mono: Boolean = false,
    semi: Boolean = false,
    bold: Boolean = false,
    suffix: String = "",
) {
    BioCoinAmount(
        amount = amount.toLong(),
        modifier = modifier,
        textSize = textSize,
        iconSize = iconSize,
        textColor = textColor,
        mono = mono,
        semi = semi,
        bold = bold,
        suffix = suffix,
    )
}
