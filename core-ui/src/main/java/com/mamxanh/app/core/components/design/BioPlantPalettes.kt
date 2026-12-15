package com.mamxanh.app.core.components.design

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey

private data class NamedPlantPalette(
    val name: TextKey,
    val colors: BioPalette,
)

private val plantPalettes =
    mapOf(
        "cherry" to
            namedPlantPalette(
                TextKey.CopySacAnhDaoB69c5c,
                hue = 339f,
                accent = AppColors.SwatchFFF4C7D8,
                soft = AppColors.SwatchFFF6E3EB,
                bg = AppColors.SwatchFFEEE8EB,
                deep = AppColors.SwatchFF71354F,
                muted = AppColors.SwatchFF705F68,
            ),
        "lavender" to
            namedPlantPalette(
                TextKey.CopySacOaiHuong3130e6,
                hue = 268f,
                accent = Color(0xFFDDD0F2),
                soft = Color(0xFFEEE7F7),
                bg = Color(0xFFECE8F0),
                deep = Color(0xFF56416F),
                muted = Color(0xFF685F73),
            ),
        "mandarin" to
            namedPlantPalette(
                TextKey.CopySacQuytNang246c71,
                hue = 30f,
                accent = Color(0xFFF5D0A6),
                soft = Color(0xFFFAE9D6),
                bg = Color(0xFFF0E9E0),
                deep = Color(0xFF724824),
                muted = Color(0xFF726454),
            ),
        "succulent" to
            namedPlantPalette(
                TextKey.CopySacSenDa745351,
                hue = 139f,
                accent = Color(0xFFCEE3C4),
                soft = Color(0xFFE7EFDF),
                bg = Color(0xFFE8EDE4),
                deep = Color(0xFF3E5C3C),
                muted = Color(0xFF606B5C),
            ),
        "pine" to
            namedPlantPalette(
                TextKey.CopySacRungThongC872b1,
                hue = 162f,
                accent = Color(0xFFC3E0D2),
                soft = Color(0xFFE1EEE7),
                bg = Color(0xFFE5EDE8),
                deep = Color(0xFF345B4A),
                muted = Color(0xFF5A6B62),
            ),
        "monstera" to
            namedPlantPalette(
                TextKey.CopySacLaMoi02821d,
                hue = 166f,
                accent = Color(0xFFBFE2D7),
                soft = Color(0xFFDFEEE8),
                bg = Color(0xFFE4EDE8),
                deep = Color(0xFF305C50),
                muted = Color(0xFF586C64),
            ),
        "ficus" to
            namedPlantPalette(
                TextKey.CopySacTanXanhEb901b,
                hue = 132f,
                accent = Color(0xFFD0E1C0),
                soft = Color(0xFFE9EFDF),
                bg = Color(0xFFE9EDE4),
                deep = Color(0xFF405B35),
                muted = Color(0xFF626C59),
            ),
        "snake" to
            namedPlantPalette(
                TextKey.CopySacNangLaFf5073,
                hue = 77f,
                accent = Color(0xFFE1E6B7),
                soft = Color(0xFFEFF0DD),
                bg = Color(0xFFEDEDDF),
                deep = Color(0xFF535D2D),
                muted = Color(0xFF686C50),
            ),
        "cactus" to
            namedPlantPalette(
                TextKey.CopySacHoaXuongRongE55211,
                hue = 350f,
                accent = Color(0xFFF0CCD0),
                soft = Color(0xFFF7E5E6),
                bg = Color(0xFFEEE7E8),
                deep = Color(0xFF743B48),
                muted = Color(0xFF735F64),
            ),
        "aloe" to
            namedPlantPalette(
                TextKey.CopySacNhaDam83a2ac,
                hue = 145f,
                accent = Color(0xFFC5E3C8),
                soft = Color(0xFFE1EFE2),
                bg = Color(0xFFE5EDE5),
                deep = Color(0xFF365D40),
                muted = Color(0xFF5B6D60),
            ),
        "pilea" to
            namedPlantPalette(
                TextKey.CopySacDongTien617772,
                hue = 91f,
                accent = Color(0xFFD9E6B9),
                soft = Color(0xFFECF0DF),
                bg = Color(0xFFEAEDDE),
                deep = Color(0xFF4C5C30),
                muted = Color(0xFF626C53),
            ),
        "bamboo" to
            namedPlantPalette(
                TextKey.PaletteBambooName,
                hue = 42f,
                accent = Color(0xFFE8D5A8),
                soft = Color(0xFFF3EAD3),
                bg = Color(0xFFEEEBE2),
                deep = Color(0xFF4D4026),
                muted = Color(0xFF6B614D),
            ),
        "ferrovine" to
            namedPlantPalette(
                TextKey.PaletteFerrovineName,
                hue = 195f,
                accent = Color(0xFFBDE2EE),
                soft = Color(0xFFDFEFF5),
                bg = Color(0xFFE4ECF0),
                deep = Color(0xFF2B5263),
                muted = Color(0xFF566973),
            ),
        "tideweaver" to
            namedPlantPalette(
                TextKey.PaletteTideweaverName,
                hue = 208f,
                accent = Color(0xFFBFDCF2),
                soft = Color(0xFFE0EDF7),
                bg = Color(0xFFE5ECF2),
                deep = Color(0xFF294D6B),
                muted = Color(0xFF556778),
            ),
        "crucible" to
            namedPlantPalette(
                TextKey.PaletteCrucibleName,
                hue = 24f,
                accent = Color(0xFFF4CBA2),
                soft = Color(0xFFFAE8D4),
                bg = Color(0xFFF1EAE1),
                deep = Color(0xFF74411E),
                muted = Color(0xFF746150),
            ),
    )

fun bioPaletteForSpecies(species: String): BioPalette = (plantPalettes[species] ?: plantPalettes.getValue("succulent")).colors

fun bioPaletteNameForSpecies(species: String): String = plantPalettes[species]?.name?.let { AppText.text(it) }.orEmpty()

private fun namedPlantPalette(
    name: TextKey,
    hue: Float,
    accent: Color,
    soft: Color,
    bg: Color,
    deep: Color,
    muted: Color,
): NamedPlantPalette {
    val line = Color(ColorUtils.HSLToColor(floatArrayOf(hue, AppThemeEffects.OUTLINE_SATURATION, AppThemeEffects.OUTLINE_LIGHTNESS)))
    return NamedPlantPalette(name, BioPalette(accent, soft, bg, deep, muted, line, hue))
}
