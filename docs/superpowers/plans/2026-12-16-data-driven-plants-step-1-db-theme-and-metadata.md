# Step 1: Data-Driven Plant Theme Colors & Render Metadata in Shared Catalog / SQLite

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Move every plant's theme palette (`SpeciesThemeSpec`), render type (`PlantRenderType.MATTED_LAYERS` vs `PlantRenderType.MODULAR_SPRITE_RIG`), and rig asset directory into the shared species data model (`SpeciesLifecycleProfile`) and persist it in SQLite (`species_catalog`), removing the hardcoded `plantPalettes` map from `BioPlantPalettes.kt` and ensuring all new plants dynamically transition the full app theme color.

## Files & Exact Changes

1. `shared/src/commonMain/kotlin/com/mamxanh/shared/model/TreeLifecycle.kt`
   - Add `enum class PlantRenderType { MATTED_LAYERS, MODULAR_SPRITE_RIG }`.
   - Add `data class SpeciesThemeSpec(val nameKey: TextKey, val hue: Float, val accentArgb: Long, val softArgb: Long, val bgArgb: Long, val deepArgb: Long, val mutedArgb: Long)`.
   - Extend `SpeciesLifecycleProfile` with `val renderType: PlantRenderType = PlantRenderType.MATTED_LAYERS`, `val rigAssetDir: String? = null`, and `val theme: SpeciesThemeSpec`.
   - Populate `theme`, `renderType`, and `rigAssetDir` on every species in `productionLifecycleProfiles` and `fullAccessTestProfile` (giving `bamboo` a rich jade-gold theme, `tideweaver` a cerulean-aqua theme, and `crucible` a volcanic-amber theme).
   - Add `fun lifecycleProfileOrNull(id: String): SpeciesLifecycleProfile?` and `fun allKnownLifecycleProfiles(): List<SpeciesLifecycleProfile>` (including legacy preview species `monstera`, `ficus`, `succulent` so previews remain valid).

2. `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/LivingGardenSchema.kt`
   - Create `species_catalog(id TEXT PRIMARY KEY, tier TEXT NOT NULL, stage_count INTEGER NOT NULL, render_type TEXT NOT NULL, rig_asset_dir TEXT NOT NULL DEFAULT '', theme_hue REAL NOT NULL, theme_accent INTEGER NOT NULL, theme_soft INTEGER NOT NULL, theme_bg INTEGER NOT NULL, theme_deep INTEGER NOT NULL, theme_muted INTEGER NOT NULL)` and upsert every profile from `lifecycleProfiles` on schema ensure so the database holds each plant's theme colors and renderer metadata.

3. `core-ui/src/main/java/com/mamxanh/app/core/components/design/BioPlantPalettes.kt`
   - Remove the hardcoded `private val plantPalettes = mapOf(...)`.
   - Read `SpeciesThemeSpec` directly from `lifecycleProfileOrNull(species)?.theme` (fallback to `succulent`) to construct `BioPalette` and palette display name.

4. `app/src/main/java/com/mamxanh/app/presentation/bio/BioDesign.kt`
   - Build `MaterialTheme.colorScheme` from the animated `palette` (not only static `target`) so every Material3 control transitions smoothly with the plant's database theme color.

## Checklist

- [x] **1.1:** Add `PlantRenderType`, `SpeciesThemeSpec`, and data-driven fields to `SpeciesLifecycleProfile` in `TreeLifecycle.kt`.
- [x] **1.2:** Add and seed the `species_catalog` SQLite table in `LivingGardenSchema.kt`.
- [x] **1.3:** Replace hardcoded `plantPalettes` map in `BioPlantPalettes.kt` with lookup from `lifecycleProfileOrNull(species)`.
- [x] **1.4:** Update `BioDesign.kt` so `MaterialTheme.colorScheme` uses the animated `palette`.
