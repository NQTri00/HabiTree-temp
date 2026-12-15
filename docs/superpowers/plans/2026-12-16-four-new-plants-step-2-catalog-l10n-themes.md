# Step 2: Register 4 New Plants in Localization, Shared Catalog & SQLite Themes

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add official English & Vietnamese names, descriptions, and palette names for Solstice Phoenix-Orchid (`phoenix`), Starlight Weeping Willow (`willow`), Amber-Ribbed Pitcher Plant (`pitcher`), and Dewdrop Parasol Cluster (`parasol`) in `localization/strings/common.yaml`, regenerate Android/KMP localization code, and register all 4 species in `TreeLifecycle.kt`, `GameModels.kt`, `HomeSpecies.kt`, and `AppText.kt` with `PlantRenderType.MODULAR_SPRITE_RIG` and distinct `SpeciesThemeSpec` palettes.

## Official Species Specs
- `phoenix` — **Solstice Phoenix-Orchid** (`Lan Phượng Hoàng Chí Nhật`), `12` stages, Legendary, `4500` coins, crimson-gold solar theme.
- `willow` — **Starlight Weeping Willow** (`Liễu Rủ Ánh Sao`), `9` stages, Rare, `900` coins, indigo-starlight lavender-blue theme.
- `pitcher` — **Amber-Ribbed Pitcher Plant** (`Nắp Ấm Gân Hổ Phách`), `6` stages, Common, `200` coins, warm amber-moss terracotta theme.
- `parasol` — **Dewdrop Parasol Cluster** (`Cụm Nấm Tán Sương`), `6` stages, Common, `200` coins, luminescent teal-mint glow theme.

## Checklist

- [x] **2.1:** Add 12 copy keys (`species_*_name`, `species_*_desc`, `palette_*_name`) to `localization/strings/common.yaml` and run `tools/localization/generate.py` + `tools/localization` tests (`18/18 OK`).
- [x] **2.2:** Register `phoenix`, `willow`, `pitcher`, `parasol` in `TreeLifecycle.kt` (`PlantRenderType.MODULAR_SPRITE_RIG`, `rigAssetDir`, distinct `SpeciesThemeSpec`), `GameModels.kt`, `HomeSpecies.kt`, and `AppText.kt`.
