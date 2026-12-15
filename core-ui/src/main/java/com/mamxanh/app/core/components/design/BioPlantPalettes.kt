package com.mamxanh.app.core.components.design

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.model.FULL_ACCESS_TEST_SPECIES_ID
import com.mamxanh.shared.model.SpeciesThemeSpec
import com.mamxanh.shared.model.lifecycleProfileOrNull

fun bioPaletteForSpecies(species: String): BioPalette {
    val theme =
        lifecycleProfileOrNull(species)?.theme
            ?: requireNotNull(lifecycleProfileOrNull(FULL_ACCESS_TEST_SPECIES_ID)).theme
    return theme.toBioPalette()
}

fun bioPaletteNameForSpecies(species: String): String =
    lifecycleProfileOrNull(species)
        ?.theme
        ?.nameKey
        ?.let { AppText.text(it) }
        .orEmpty()

private fun SpeciesThemeSpec.toBioPalette(): BioPalette {
    val line = Color(ColorUtils.HSLToColor(floatArrayOf(hue, AppThemeEffects.OUTLINE_SATURATION, AppThemeEffects.OUTLINE_LIGHTNESS)))
    return BioPalette(
        accent = Color(accentArgb),
        soft = Color(softArgb),
        bg = Color(bgArgb),
        deep = Color(deepArgb),
        muted = Color(mutedArgb),
        line = line,
    )
}
