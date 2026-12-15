# Step 3: Remove Legacy Fallback Plant Flash Everywhere — Plan

> **For agentic workers:** REQUIRED SUB-SKILL: `using-superpowers`, `systematic-debugging`, `writing-plans`, `executing-plans`, `verification-before-completion`.

**Goal:** Ensure old procedural/SVG-derived plant artwork (`BioFallbackPlant` / `bio_plant_*.png`) NEVER flashes before official matted plant PNGs load in any screen (Home, Garden, Shop, Inventory, Seed Picker, Planting Form, Collection, Onboarding).

## Root Cause
`MattedGrowthPlantArtwork.kt:246-249` called `BioFallbackPlant(species, modifier, dead, tint)` while `produceState` decoded `plant_growth/$species/stage_$stageIndex.png` asynchronously on `Dispatchers.IO`.

## Checklist

- [x] **3.1 (`core-ui/src/main/java/com/mamxanh/app/core/components/design/MattedGrowthPlantArtwork.kt`):** Replace `BioFallbackPlant(...)` when `decoded == null` with an empty transparent `Box(modifier)` placeholder, and increase `BITMAP_CACHE_CAPACITY` from `32` to `96` so decoded plant stages remain cached across screens.
- [x] **3.2 (`app/src/main/res/drawable-nodpi/`):** Delete the 10 obsolete `bio_plant_*.png` drawables (`aloe`, `cactus`, `cherry`, `ficus`, `lavender`, `mandarin`, `monstera`, `pilea`, `pine`, `snake`), retaining only `bio_plant_succulent.png` for the fullAccess 5-minute test species.
