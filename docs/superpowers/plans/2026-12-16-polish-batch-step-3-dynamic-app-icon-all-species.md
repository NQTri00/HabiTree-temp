# Step 3: Dynamic App Launcher Icon Matching All Home Plant Themes

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the Android app launcher icon dynamically change its adaptive background and leaf ink color for ALL 18 species (including the 7 Type 2 plants: `bamboo`, `tideweaver`, `crucible`, `phoenix`, `willow`, `pitcher`, `parasol`) matching the Home plant's theme color.

## Root Cause
- `HabiTreeLauncherIcon.kt`, `app/src/main/AndroidManifest.xml`, and `app/src/debug/assets/bio_reference.json` only contained the 11 old species, so selecting any of the 7 new Type 2 plants fell back to `"succulent"` (green).

## Files & Exact Changes

1. `app/src/debug/assets/bio_reference.json`
   - Add the 7 new Type 2 species (`bamboo`, `tideweaver`, `crucible`, `phoenix`, `willow`, `pitcher`, `parasol`) to `palettes` with their exact `accent` and `deep` hex colors from `TreeLifecycle.kt`.
2. `tools/localization/generate_launcher_icons.py`
   - Update alias generation to cleanly replace any existing `<activity-alias>` block in `AndroidManifest.xml` (targeting `.LauncherActivity`) so re-running it updates all 18 aliases idempotently.
3. Run `python tools/localization/generate_launcher_icons.py` to generate all 18 adaptive/legacy icons, `launcher_colors.xml`, and all 18 `<activity-alias>` entries in `app/src/main/AndroidManifest.xml`.
4. `app/src/main/java/com/mamxanh/app/presentation/bio/HabiTreeLauncherIcon.kt`
   - Include all 18 species (`succulent`, `monstera`, `ficus`, `snake`, `cactus`, `aloe`, `lavender`, `pilea`, `cherry`, `pine`, `mandarin`, `bamboo`, `tideweaver`, `crucible`, `phoenix`, `willow`, `pitcher`, `parasol`).

## Checklist

- [x] **3.1:** Add the 7 Type 2 palettes to `app/src/debug/assets/bio_reference.json`.
- [x] **3.2:** Update `tools/localization/generate_launcher_icons.py` and run it to generate all 18 icons, colors, and manifest aliases.
- [x] **3.3:** Update `HabiTreeLauncherIcon.kt` with all 18 species and verify `tools/localization` tests (`18/18 OK`, including `test_launcher_icons.py`).
