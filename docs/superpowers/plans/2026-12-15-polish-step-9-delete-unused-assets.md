# Step 9: Delete Unused Assets and Dead Files — Plan

> **For agentic workers:** REQUIRED SUB-SKILL: `using-superpowers`, `systematic-debugging`, `writing-plans`, `executing-plans`, `verification-before-completion`.

**Goal:** Delete all verified unused legacy PNG assets (44 completely unreferenced PNGs in `core-ui/src/main/res/drawable-nodpi/` + 10 obsolete `bio_plant_*.png` in `app/src/main/res/drawable-nodpi/`) to reduce APK bloat and keep the codebase clean.

## Checklist

- [x] **9.1:** Delete all 44 completely unreferenced PNGs in `core-ui/src/main/res/drawable-nodpi/` (`botanical_parchment_panel.png`, `forest_*.png`, `garden_*.png`, `nursery_*.png`, `simple_seed.png`, `simple_shop.png`, `simple_shop_v2.png`, `simple_tools.png`) and the 10 obsolete `bio_plant_*.png` in `app/src/main/res/drawable-nodpi/` (keeping `bio_plant_succulent.png`).
- [x] **9.2:** Run `tools/localization` tests (`18/18 OK`), single-worker Gradle `ktlintFormat`, `ktlintCheck`, `verifyArchitecture`, `:core-domain:test`, `:core-data:test`, `:app:testDebugUnitTest`, `:shared:testAndroidHostTest`, `:app:lintDebug`, `:app:assembleDebug`, `:app:assembleFullAccess`, `apksigner`, `zipalign`, stop idle Gradle daemon.
- [x] **9.3:** Commit & push on `y-tuong/quangtri` (`bdcfad0`), publish the single newest GitHub release (`android-polish-bdcfad0`, `REMAINING_COUNT=1`, 2 verified APKs), delete superseded release `android-onboarding-first-75d19b0` + tag, and report verified APK size reduction + links.
