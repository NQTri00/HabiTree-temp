# Step 1: Remove 110.62 MB of Dead `drawable-nodpi` Images & Unreachable Legacy Code

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove 75 unused legacy PNGs (**110.62 MB** — 68% of the APK!) from `drawable-nodpi` and remove/clean their dead Kotlin wrappers so the APK drops from ~165 MB to ~54 MB with zero impact on any live screen.

## Verified Dead Assets (110.62 MB Total)
- `core-ui/src/main/res/drawable-nodpi/design_*.png` — 52 files (91.52 MB), only referenced by `GardenSourceImage.kt`.
- `tree/src/main/res/drawable-nodpi/tree_painted_*.png` — 5 files (10.75 MB), only referenced by unreferenced `KawaiiPlantIllustration.kt`.
- `core-ui/src/main/res/drawable-nodpi/simple_*.png` — 6 files (8.09 MB), only referenced by `GardenForestScene.kt`, `GardenSourceImage.kt`, and unreachable fallback lines in `PaintedGardenPlant.kt`.
- `core-ui/src/main/res/drawable-nodpi/cherry_*.png` — 12 files (0.26 MB), only referenced by unreferenced `CherryGrowthArtwork.kt`.
- **Preserved:** All 48 `app/src/main/res/drawable-nodpi/bio_*` active UI icons & fallback (`1.03 MB`), all `assets/plant_growth/`, `assets/plant_rigs/`, and `assets/shop_items/`.

## Exact Changes

- [x] **1.1:** Delete dead files `core-ui/.../components/GardenSourceImage.kt`, `core-ui/.../components/CherryGrowthArtwork.kt`, and `tree/.../components/KawaiiPlantIllustration.kt`.
- [x] **1.2:** Update `core-ui/.../components/PaintedGardenPlant.kt` to remove the unreachable `R.drawable.simple_*` / `GardenSourceImage` branch (every real species already renders via `MattedGrowthPlantArtwork`).
- [x] **1.3:** Update `core-ui/.../components/GardenForestScene.kt` to render a clean lightweight botanical gradient `Box` instead of `R.drawable.simple_home` / `R.drawable.simple_forest`.
- [x] **1.4:** Delete all 75 dead PNGs:
  - `core-ui/src/main/res/drawable-nodpi/design_*.png` (52 files)
  - `core-ui/src/main/res/drawable-nodpi/simple_*.png` (6 files)
  - `core-ui/src/main/res/drawable-nodpi/cherry_*.png` (12 files)
  - `tree/src/main/res/drawable-nodpi/tree_painted_*.png` (5 files)
- [x] **1.5:** Verify zero remaining Kotlin/XML references to `design_`, `simple_`, `tree_painted_`, or `cherry_`.
