# Step 3: Localization & KMP Shared Model

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add canonical EN/VI localization keys and register the 4 new 12-stage Legendary species across the KMP `shared` module (`GameModels.kt`, `TreeLifecycle.kt`, `AppText.kt`, `HomeSpecies.kt`).

**Architecture:** Edit `localization/strings/common.yaml` with 12 new keys (name, description, palette name × 4 species), run `tools/localization/generate.py` to regenerate `TextKey.kt`, `GeneratedCopy.kt`, and Android `strings.xml`, then wire the 4 species into `productionCatalog`, `productionLifecycleProfiles`, `AppText.plantNames`, and `HomeSpecies`.

## Checklist

- [x] **3.1 (`localization/strings/common.yaml` + `tools/localization/generate.py`):** Add EN + VI entries for `Gilded Ink-Brush Bamboo`, `Biomechanical Ferro-Vine`, `Leviathan Tide-Weaver`, `Aether-Forge Crucible` (names, descriptions, and palette names) and regenerate localization outputs (`1159` keys, `0` pending).
- [x] **3.2 (`shared/.../model/GameModels.kt` & `TreeLifecycle.kt`):** Add `bamboo`, `ferrovine`, `tideweaver`, `crucible` to `productionCatalog` (`4500` coins) and `productionLifecycleProfiles` (`"Legendary"`, `4500`, `12`, `127`, `127`, `900`).
- [x] **3.3 (`shared/.../localization/AppText.kt` & `home/.../HomeSpecies.kt`):** Register all 4 IDs in `AppText.plantNames` and `HomeSpecies`.
- [x] **3.4 (Verification):** Run `tools/localization` unit tests (`18/18 OK`) confirming zero missing translations or collisions.
