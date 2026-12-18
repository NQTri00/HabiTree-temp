package com.mamxanh.shared.model

import com.mamxanh.shared.localization.AppText
import com.mamxanh.shared.localization.TextKey
import kotlin.concurrent.Volatile

const val HOUR_MS = 3_600_000L
const val DAY_MS = 24 * HOUR_MS
const val GROWTH_DAY_UNITS = 8 * HOUR_MS * 1000L
const val FULL_ACCESS_TEST_SPECIES_ID = "succulent"
const val FULL_ACCESS_TEST_GROWTH_MINUTES = 5L
const val FULL_ACCESS_TEST_GROWTH_MILLIS = FULL_ACCESS_TEST_GROWTH_MINUTES * 60_000L

/**
 * Set to true ONLY by FullAccessApplication so the fast-growth test anchor species
 * never appears anywhere outside the fullAccess build variant.
 */
@Volatile
var fullAccessTestSpeciesEnabled: Boolean = false

enum class TreeGrowthState { GROWING, MATURE, DEAD }

enum class PlantRenderType {
    /** Type 1: Matted multi-stage PNGs with coherent multi-component motion layers. */
    MATTED_LAYERS,

    /** Type 2: Data-driven modular WebP sprite rig driven by `rig_manifest.json`. */
    MODULAR_SPRITE_RIG,
}

data class SpeciesThemeSpec(
    val nameKey: TextKey,
    val hue: Float,
    val accentArgb: Long,
    val softArgb: Long,
    val bgArgb: Long,
    val deepArgb: Long,
    val mutedArgb: Long,
)

enum class CareCue(
    private val labelKey: TextKey,
) {
    HEALTHY(TextKey.CopyKhoeManh300c3a),
    THIRSTY(TextKey.CopyCanTuoiA0957f),
    WILTING(TextKey.CopyDangHeo24d97c),
    CRITICAL(TextKey.CopyCanChamSocSom4ae8d7),
    DEAD(TextKey.CopyDaKhoHeoA9c1b9),
    ;

    val label get() = AppText.text(labelKey)
}

data class SpeciesLifecycleProfile(
    val id: String,
    val tier: String,
    val seedPrice: Int,
    val stageCount: Int,
    val minimumAgeDays: Int,
    val requiredGrowthDays: Int,
    val salePrice: Int,
    val balanceVersion: Int = 3,
    val customFinalUnits: Long? = null,
    val customMinimumAgeMillis: Long? = null,
    val renderType: PlantRenderType = PlantRenderType.MATTED_LAYERS,
    val rigAssetDir: String? = null,
    val hasMattedAssets: Boolean = true,
    val theme: SpeciesThemeSpec = DEFAULT_SPECIES_THEME,
) {
    val stageThresholds: List<Long>
        get() = customFinalUnits?.let { listOf(0L, it) } ?: UNIVERSAL_THRESHOLDS.take(stageCount)
    val finalUnits get() = customFinalUnits ?: stageThresholds.last()
    val minimumAgeMillis get() = customMinimumAgeMillis ?: UNIVERSAL_AGE_MILLIS[stageCount - 1]
}

private val DEFAULT_SPECIES_THEME =
    SpeciesThemeSpec(
        nameKey = TextKey.CopySacSenDa745351,
        hue = 139f,
        accentArgb = 0xFFCEE3C4,
        softArgb = 0xFFE7EFDF,
        bgArgb = 0xFFE8EDE4,
        deepArgb = 0xFF3E5C3C,
        mutedArgb = 0xFF606B5C,
    )

// Cumulative universal 1.4× schedule, rounded once from the common 14-day base.
// Effective effort is independent from integer successful daily credits.
private val UNIVERSAL_THRESHOLDS =
    listOf(
        0L,
        36836719778L,
        88408127467L,
        160608098231L,
        261688057302L,
        403200000000L,
        601316719778L,
        878680127467L,
        1266988898231L,
        1810621177302L,
        2571706368000L,
        3637225634978L,
    )
private val UNIVERSAL_AGE_MILLIS =
    listOf(
        0L,
        110510160L,
        265224383L,
        481824295L,
        785064172L,
        1209600000L,
        1803950160L,
        2636040383L,
        3800966695L,
        5431863532L,
        7715119104L,
        10911676905L,
    )
private val fullAccessTestProfile =
    SpeciesLifecycleProfile(
        id = FULL_ACCESS_TEST_SPECIES_ID,
        tier = "Common",
        seedPrice = 0,
        stageCount = 1,
        minimumAgeDays = 0,
        requiredGrowthDays = 0,
        salePrice = 0,
        customFinalUnits = FULL_ACCESS_TEST_GROWTH_MILLIS * 1000L,
        customMinimumAgeMillis = FULL_ACCESS_TEST_GROWTH_MILLIS,
        renderType = PlantRenderType.MATTED_LAYERS,
        hasMattedAssets = false,
        theme = DEFAULT_SPECIES_THEME,
    )

private val legacyPreviewProfiles =
    listOf(
        SpeciesLifecycleProfile(
            id = "monstera",
            tier = "Common",
            seedPrice = 200,
            stageCount = 6,
            minimumAgeDays = 14,
            requiredGrowthDays = 14,
            salePrice = 40,
            hasMattedAssets = false,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacLaMoi02821d,
                    166f,
                    0xFFBFE2D7,
                    0xFFDFEEE8,
                    0xFFE4EDE8,
                    0xFF305C50,
                    0xFF586C64,
                ),
        ),
        SpeciesLifecycleProfile(
            id = "ficus",
            tier = "Common",
            seedPrice = 200,
            stageCount = 6,
            minimumAgeDays = 14,
            requiredGrowthDays = 14,
            salePrice = 40,
            hasMattedAssets = false,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacTanXanhEb901b,
                    132f,
                    0xFFD0E1C0,
                    0xFFE9EFDF,
                    0xFFE9EDE4,
                    0xFF405B35,
                    0xFF626C59,
                ),
        ),
    )

private val productionLifecycleProfiles =
    listOf(
        SpeciesLifecycleProfile(
            "snake",
            "Common",
            200,
            6,
            14,
            14,
            40,
            renderType = PlantRenderType.MATTED_LAYERS,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacNangLaFf5073,
                    77f,
                    0xFFE1E6B7,
                    0xFFEFF0DD,
                    0xFFEDEDDF,
                    0xFF535D2D,
                    0xFF686C50,
                ),
        ),
        SpeciesLifecycleProfile(
            "cactus",
            "Common",
            200,
            6,
            14,
            14,
            40,
            renderType = PlantRenderType.MATTED_LAYERS,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacHoaXuongRongE55211,
                    350f,
                    0xFFF0CCD0,
                    0xFFF7E5E6,
                    0xFFEEE7E8,
                    0xFF743B48,
                    0xFF735F64,
                ),
        ),
        SpeciesLifecycleProfile(
            "aloe",
            "Common",
            200,
            6,
            14,
            14,
            40,
            renderType = PlantRenderType.MATTED_LAYERS,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacNhaDam83a2ac,
                    145f,
                    0xFFC5E3C8,
                    0xFFE1EFE2,
                    0xFFE5EDE5,
                    0xFF365D40,
                    0xFF5B6D60,
                ),
        ),
        SpeciesLifecycleProfile(
            "lavender",
            "Common",
            200,
            6,
            14,
            14,
            40,
            renderType = PlantRenderType.MATTED_LAYERS,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacOaiHuong3130e6,
                    268f,
                    0xFFDDD0F2,
                    0xFFEEE7F7,
                    0xFFECE8F0,
                    0xFF56416F,
                    0xFF685F73,
                ),
        ),
        SpeciesLifecycleProfile(
            "pilea",
            "Rare",
            900,
            9,
            44,
            44,
            180,
            renderType = PlantRenderType.MATTED_LAYERS,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacDongTien617772,
                    91f,
                    0xFFD9E6B9,
                    0xFFECF0DF,
                    0xFFEAEDDE,
                    0xFF4C5C30,
                    0xFF626C53,
                ),
        ),
        SpeciesLifecycleProfile(
            "cherry",
            "Rare",
            900,
            9,
            44,
            44,
            180,
            renderType = PlantRenderType.MATTED_LAYERS,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacAnhDaoB69c5c,
                    339f,
                    0xFFF4C7D8,
                    0xFFF6E3EB,
                    0xFFEEE8EB,
                    0xFF71354F,
                    0xFF705F68,
                ),
        ),
        SpeciesLifecycleProfile(
            "pine",
            "Legendary",
            4500,
            12,
            127,
            127,
            900,
            renderType = PlantRenderType.MATTED_LAYERS,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacRungThongC872b1,
                    162f,
                    0xFFC3E0D2,
                    0xFFE1EEE7,
                    0xFFE5EDE8,
                    0xFF345B4A,
                    0xFF5A6B62,
                ),
        ),
        SpeciesLifecycleProfile(
            "mandarin",
            "Rare",
            900,
            9,
            44,
            44,
            180,
            renderType = PlantRenderType.MATTED_LAYERS,
            theme =
                SpeciesThemeSpec(
                    TextKey.CopySacQuytNang246c71,
                    30f,
                    0xFFF5D0A6,
                    0xFFFAE9D6,
                    0xFFF0E9E0,
                    0xFF724824,
                    0xFF726454,
                ),
        ),
        SpeciesLifecycleProfile(
            "bamboo",
            "Legendary",
            4500,
            12,
            127,
            127,
            900,
            renderType = PlantRenderType.MODULAR_SPRITE_RIG,
            rigAssetDir = "bamboo",
            theme =
                SpeciesThemeSpec(
                    TextKey.PaletteBambooName,
                    44f,
                    0xFFEAD28F,
                    0xFFF7ECCD,
                    0xFFF3ECDC,
                    0xFF5A4518,
                    0xFF726242,
                ),
        ),
        SpeciesLifecycleProfile(
            "tideweaver",
            "Legendary",
            4500,
            12,
            127,
            127,
            900,
            renderType = PlantRenderType.MODULAR_SPRITE_RIG,
            rigAssetDir = "tideweaver",
            theme =
                SpeciesThemeSpec(
                    TextKey.PaletteTideweaverName,
                    206f,
                    0xFFAED7F4,
                    0xFFD8ECF9,
                    0xFFE0ECF5,
                    0xFF1F4E73,
                    0xFF4F6A80,
                ),
        ),
        SpeciesLifecycleProfile(
            "crucible",
            "Legendary",
            4500,
            12,
            127,
            127,
            900,
            renderType = PlantRenderType.MODULAR_SPRITE_RIG,
            rigAssetDir = "crucible",
            theme =
                SpeciesThemeSpec(
                    TextKey.PaletteCrucibleName,
                    24f,
                    0xFFF6C28E,
                    0xFFFCE4CA,
                    0xFFF5E7D9,
                    0xFF7D3B14,
                    0xFF7B5D47,
                ),
        ),
        SpeciesLifecycleProfile(
            "phoenix",
            "Legendary",
            4500,
            12,
            127,
            127,
            900,
            renderType = PlantRenderType.MODULAR_SPRITE_RIG,
            rigAssetDir = "phoenix",
            theme =
                SpeciesThemeSpec(
                    TextKey.PalettePhoenixName,
                    8f,
                    0xFFF6B7A6,
                    0xFFFCE0D8,
                    0xFFF5E6E1,
                    0xFF832A1F,
                    0xFF7D5852,
                ),
        ),
        SpeciesLifecycleProfile(
            "willow",
            "Rare",
            900,
            9,
            44,
            44,
            180,
            renderType = PlantRenderType.MODULAR_SPRITE_RIG,
            rigAssetDir = "willow",
            theme =
                SpeciesThemeSpec(
                    TextKey.PaletteWillowName,
                    236f,
                    0xFFC5CEF5,
                    0xFFE2E6FA,
                    0xFFE7E9F5,
                    0xFF2D3C7A,
                    0xFF565E7E,
                ),
        ),
        SpeciesLifecycleProfile(
            "ferrovine",
            "Rare",
            900,
            9,
            44,
            44,
            180,
            renderType = PlantRenderType.MODULAR_SPRITE_RIG,
            rigAssetDir = "ferrovine",
            theme =
                SpeciesThemeSpec(
                    TextKey.PaletteFerrovineName,
                    194f,
                    0xFFA8E4F0,
                    0xFFD6F3F9,
                    0xFFE3F1F5,
                    0xFF18586B,
                    0xFF4C6E78,
                ),
        ),
        SpeciesLifecycleProfile(
            "pitcher",
            "Common",
            200,
            6,
            14,
            14,
            40,
            renderType = PlantRenderType.MODULAR_SPRITE_RIG,
            rigAssetDir = "pitcher",
            theme =
                SpeciesThemeSpec(
                    TextKey.PalettePitcherName,
                    36f,
                    0xFFEBCD98,
                    0xFFF6E7CA,
                    0xFFF1E9DB,
                    0xFF6B471C,
                    0xFF72614A,
                ),
        ),
        SpeciesLifecycleProfile(
            "parasol",
            "Common",
            200,
            6,
            14,
            14,
            40,
            renderType = PlantRenderType.MODULAR_SPRITE_RIG,
            rigAssetDir = "parasol",
            theme =
                SpeciesThemeSpec(
                    TextKey.PaletteParasolName,
                    174f,
                    0xFFADE6DF,
                    0xFFD8F3EF,
                    0xFFE1F0EE,
                    0xFF1D5E58,
                    0xFF4E706C,
                ),
        ),
    )

val lifecycleProfiles: List<SpeciesLifecycleProfile>
    get() = if (fullAccessTestSpeciesEnabled) listOf(fullAccessTestProfile) + productionLifecycleProfiles else productionLifecycleProfiles

fun lifecycleProfileOrNull(id: String): SpeciesLifecycleProfile? =
    lifecycleProfiles.firstOrNull { it.id == id }
        ?: fullAccessTestProfile.takeIf { id == it.id }
        ?: legacyPreviewProfiles.firstOrNull { it.id == id }

fun plantSaleValue(
    seedPrice: Int,
    currentStage: Int,
): Int = (seedPrice.coerceAtLeast(0) * currentStage.coerceAtLeast(1)) / 4

fun lifecycleProfile(id: String) =
    lifecycleProfiles.firstOrNull { it.id == id }
        ?: fullAccessTestProfile.takeIf { id == it.id }
        ?: error("Unknown species: $id")

enum class WateringCanTier(
    val itemId: String,
    private val labelKey: TextKey,
    val price: Int,
    val hours: Int,
) {
    BASIC("can_basic", TextKey.CopyBinhCoBan323b7f, 0, 8),
    COPPER("can_copper", TextKey.CopyBinhDong1177c5, 300, 12),
    SILVER("can_silver", TextKey.CopyBinhBacDacef3, 900, 18),
    GOLD("can_gold", TextKey.CopyBinhVang7af0c3, 2000, 24),
    ;

    val label get() = AppText.text(labelKey)

    companion object {
        fun fromId(id: String) = entries.firstOrNull { it.itemId == id } ?: BASIC
    }
}

enum class FertilizerTier(
    val itemId: String,
    private val labelKey: TextKey,
    val price: Int,
    val rate: Int,
    val hours: Int,
) {
    BASIC("fertilizer", TextKey.CopyPhanCoBanEd015b, 35, 1100, 4),
    RICH("fertilizer_rich", TextKey.CopyPhanGiauDuong4c481b, 75, 1200, 6),
    PREMIUM("fertilizer_premium", TextKey.CopyPhanCaoCap7d6d08, 140, 1350, 8),
    ;

    val label get() = AppText.text(labelKey)

    companion object {
        fun fromId(id: String) = entries.firstOrNull { it.itemId == id }
    }
}

data class CareProduct(
    val id: String,
    val name: String,
    val price: Int,
    val description: String,
    val permanent: Boolean,
)

const val GROWTH_ELIXIR_ID = "growth_elixir"
const val GROWTH_ELIXIR_PRICE = 1200
const val SUNLIGHT_DEW_ID = "sunlight_dew"
const val SUNLIGHT_DEW_PRICE = 600
const val SUNLIGHT_DEW_RATE_ADD = 100L
const val SUNLIGHT_DEW_HOURS = 6
const val SUNLIGHT_DEW_DAILY_ADS_MAX = 3

fun growthElixirLabel(): String =
    if (com.mamxanh.shared.localization.AppText.language == com.mamxanh.shared.localization.AppLanguage.English) {
        "Growth Elixir"
    } else {
        "Tinh chất lớn nhanh"
    }

fun growthElixirDescription(): String =
    if (com.mamxanh.shared.localization.AppText.language == com.mamxanh.shared.localization.AppLanguage.English) {
        "Instantly advances a growing plant by 1 full stage. Reusable until max stage."
    } else {
        "Giúp cây đang lớn nhảy ngay 1 giai đoạn. Dùng nhiều lần đến khi trưởng thành."
    }

fun sunlightDewLabel(): String =
    if (com.mamxanh.shared.localization.AppText.language == com.mamxanh.shared.localization.AppLanguage.English) {
        "Sunlight Dew"
    } else {
        "Sương nắng mai"
    }

fun sunlightDewDescription(): String =
    if (com.mamxanh.shared.localization.AppText.language == com.mamxanh.shared.localization.AppLanguage.English) {
        "Adds +0.1× growth speed (1.1× alone) for $SUNLIGHT_DEW_HOURS hours while watered. Stackable with fertilizer and itself."
    } else {
        "Cộng thêm +0.1× tốc độ lớn (1.1× khi dùng riêng) trong $SUNLIGHT_DEW_HOURS giờ khi cây đã tưới. Có thể cộng dồn nhiều lần."
    }

val careProducts get() =
    WateringCanTier.entries.map {
        CareProduct(
            it.itemId,
            it.label,
            it.price,
            AppText.text(TextKey.CopyTuoiGiupCayPhatTrienTrong0GioDungCuDungLa42bc3f, it.hours),
            true,
        )
    } +
        FertilizerTier.entries.map {
            CareProduct(
                it.itemId,
                it.label,
                it.price,
                AppText.text(TextKey.CopyTangToc0Trong1GioKhiCayDuocTuoiMoiCayDunF78504, it.rate / 1000.0, it.hours),
                false,
            )
        } +
        listOf(
            CareProduct(
                SUNLIGHT_DEW_ID,
                sunlightDewLabel(),
                SUNLIGHT_DEW_PRICE,
                sunlightDewDescription(),
                false,
            ),
            CareProduct(
                GROWTH_ELIXIR_ID,
                growthElixirLabel(),
                GROWTH_ELIXIR_PRICE,
                growthElixirDescription(),
                false,
            ),
        )

/** Safe presentation model: deliberately contains no numeric neglect/death progress. */
data class TreeStatus(
    val state: TreeGrowthState = TreeGrowthState.GROWING,
    val stageIndex: Int = 0,
    val stageCount: Int = 6,
    val stageProgress: Float = 0f,
    val growthDays: Int = 0,
    val requiredDays: Int = 14,
    val wateredUntil: Long = 0,
    val lastWateredAt: Long = 0,
    val fertilizerId: String = "",
    val fertilizerEndsAt: Long = 0,
    val fertilizerAvailableAt: Long = 0,
    val cue: CareCue = CareCue.THIRSTY,
    val plantedAt: Long = 0,
    val maturedAt: Long = 0,
    val deathAt: Long = 0,
    val salePrice: Int = 0,
    val sampledAt: Long = 0,
    val nextStageActiveMillis: Long = 0,
    val activeBoosterCount: Int = 0,
    val boosterEndsAt: Long = 0,
    val activeBoosterExpiries: List<Long> = emptyList(),
    val liveGrowth: LiveTreeGrowthAnchor? = null,
) {
    val alive get() = state != TreeGrowthState.DEAD
    val waterActive get() = wateredUntil > sampledAt && alive
    val fertilizerActive get() = fertilizerEndsAt > sampledAt && alive
    val baseGrowthRateMillis: Long
        get() {
            if (!alive) return 0L
            return if (fertilizerActive) {
                (FertilizerTier.fromId(fertilizerId)?.rate ?: 1000).toLong()
            } else {
                1000L
            }
        }
    val growthRateMillis: Long
        get() {
            if (!alive) return 0L
            return baseGrowthRateMillis + activeBoosterCount.coerceAtLeast(0) * SUNLIGHT_DEW_RATE_ADD
        }
    val growthMultiplierLabel: String
        get() = if (growthRateMillis > 1000L) formatGrowthMultiplier(growthRateMillis) else ""
    val canWater get() = alive && !waterActive
    val canFertilize get() =
        state == TreeGrowthState.GROWING &&
            waterActive &&
            sampledAt >= fertilizerEndsAt &&
            sampledAt >= fertilizerAvailableAt
    val percentage get() = (stageProgress.coerceIn(0f, 1f) * 100).toInt()
    val stageLabel get() = AppText.text(TextKey.CopyGiaiDoan01C0a0f8, stageIndex + 1, stageCount)
    val stateLabel get() =
        when (state) {
            TreeGrowthState.GROWING -> AppText.text(TextKey.CopyDangLon40daab)
            TreeGrowthState.MATURE -> AppText.text(TextKey.CopyTruongThanh8c14d7)
            TreeGrowthState.DEAD -> AppText.text(TextKey.CopyDaKhoHeoA9c1b9)
        }
    val waterLabel get() =
        if (!alive) {
            AppText.text(TextKey.CopyKhongTheTuoi4bd57f)
        } else if (waterActive) {
            AppText.text(TextKey.CopyDaTuoiDe2042)
        } else {
            AppText.text(TextKey.CopyCanTuoiA0957f)
        }
    val fertilizerLabel get() =
        if (fertilizerEndsAt > sampledAt) {
            AppText.text(
                TextKey.Copy0DangCoTacDungF8943e,
                FertilizerTier.fromId(fertilizerId)?.label ?: AppText.text(TextKey.CopyPhanBon29fa19),
            )
        } else {
            ""
        }
}

fun formatGrowthMultiplier(rateMillis: Long): String {
    val hundredths = ((rateMillis.coerceAtLeast(0L) + 5L) / 10L)
    val whole = hundredths / 100L
    val frac = (hundredths % 100L).toInt()
    return when {
        frac == 0 -> "${whole}×"
        frac % 10 == 0 -> "$whole.${frac / 10}×"
        else -> "$whole.${frac.toString().padStart(2, '0')}×"
    }
}

fun remainingTime(
    until: Long,
    now: Long,
): String {
    val minutes = ((until - now).coerceAtLeast(0) + 59_999) / 60_000
    return if (minutes >= 60) {
        AppText.text(
            TextKey.Copy0Gio1PhutB72ee2,
            minutes / 60,
            minutes % 60,
        )
    } else {
        AppText.text(TextKey.Copy0Phut2596d2, minutes)
    }
}

data class WaterAllSummary(
    val eligible: Int = 0,
    val active: Int = 0,
    val dead: Int = 0,
    val affected: Int = 0,
)

data class TreeDispositionEvent(
    val treeId: Long,
    val name: String,
    val kind: String,
    val at: Long,
    val nominal: Int,
    val granted: Int,
)
