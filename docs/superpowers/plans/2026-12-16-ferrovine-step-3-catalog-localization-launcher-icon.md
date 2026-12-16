# Step 3: Register `ferrovine` Across Catalog, Lifecycle, Theme, Localization, Launcher Icon & Tests

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Wire `"ferrovine"` (`Biomechanical Ferro-Vine` / `Dây Leo Cơ Khí`, 9 stages, Rare, 900 xu, Type 2 `MODULAR_SPRITE_RIG`) cleanly into the shared catalog, lifecycle, data-driven theme palette, canonical localization, dynamic launcher icon system, and unit tests.

## Checklist

- [x] **3.1 (Localization):** Add `species_ferrovine_name`, `species_ferrovine_desc`, `palette_ferrovine_name` to `localization/catalog.yaml` (EN + VI) and run `tools/localization/generate.py` (or update `TextKey.kt` / `GeneratedCopy.kt` via the generator) and run `tools/localization` tests.
- [x] **3.2 (Shared Catalog & Lifecycle):**
  - Add `ferrovine` (`Rare`, `900` xu, `9` stages, `44`, `44`, `180`, `PlantRenderType.MODULAR_SPRITE_RIG`, `rigAssetDir = "ferrovine"`, `SpeciesThemeSpec` cyan-teal palette) to `shared/.../TreeLifecycle.kt`.
  - Add `ferrovine` to `shared/.../GameModels.kt` (`productionCatalog`), `shared/.../HomeSpecies.kt`, and `shared/.../AppText.kt`.
- [x] **3.3 (Dynamic Launcher Icon & Reference Palette):**
  - Add `"ferrovine"` palette to `app/src/debug/assets/bio_reference.json`.
  - Add `"ferrovine"` to `HabiTreeLauncherIcon.kt`.
  - Run `python tools/localization/generate_launcher_icons.py` to generate `ic_habitree_ferrovine.xml`, `ic_habitree_foreground_ferrovine.xml`, `launcher_colors.xml`, and `<activity-alias android:name=".launcher.Icon_ferrovine">` in `AndroidManifest.xml`.
  - Run `python -m unittest discover -s tools/localization -p "test_*.py"`.
- [x] **3.4 (Tests):** Update `app/src/test/java/com/mamxanh/app/PlantDataDrivenThemeAndGlowTest.kt` to include `"ferrovine"` in `type2Ids` and assert `stageCount == 9`, `renderType == MODULAR_SPRITE_RIG`, and non-default data-driven theme.
