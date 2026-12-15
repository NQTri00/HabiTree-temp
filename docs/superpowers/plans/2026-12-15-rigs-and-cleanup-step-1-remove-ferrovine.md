# Step 1: Completely Remove Biomechanical Ferro-Vine (`ferrovine`)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove the incomplete `ferrovine` (Biomechanical Ferro-Vine) species and all of its assets, catalog entries, localization keys, palettes, and test expectations from both Web (`mamxanh-redesign`) and Android (`thuc-tap-sinh`).

## Checklist

- [x] **1.1 (Delete assets):** Deleted `core-ui/src/main/assets/plant_rigs/ferrovine.html`, `core-ui/src/main/assets/plant_growth/ferrovine/`, and `E:\Workspace\mamxanh-redesign\assets\plant_growth\ferrovine\`.
- [x] **1.2 (Web):** Removed `ferrovine` from `E:\Workspace\mamxanh-redesign\catalog.js`, `bio.js`, and `app.js`.
- [x] **1.3 (Localization & Shared):** Removed `ferrovine` keys from `localization/strings/common.yaml` and regenerated; removed `ferrovine` from `GameModels.kt`, `TreeLifecycle.kt`, `AppText.kt`, `HomeSpecies.kt`, `BioPlantPalettes.kt`, `AppTextTest.kt`, and `FullAccessTestSpeciesTest.kt` (`11` production species).
