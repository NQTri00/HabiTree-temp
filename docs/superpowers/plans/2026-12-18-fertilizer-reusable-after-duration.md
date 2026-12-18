# Fertilizer Reusable After Active Duration Plan

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Remove the 24-hour per-tree fertilizer cooldown so fertilizer can be applied again as soon as its active duration (`4h` Basic / `6h` Rich / `8h` Premium) expires, while still preventing stacking while an effect is active.

**Architecture:**
1. In `TreeLifecycleEngine.kt`, remove the `lastFertilizedAt + DAY_MS` gate in `fertilize()` while keeping the `fertilizerEndsAt > now` non-stacking gate.
2. In `TreeSimulation.kt`, set `TreeStatus.fertilizerAvailableAt = s.fertilizerEndsAt` so `canFertilize` becomes `true` as soon as the active effect expires (and the tree is growing and watered).
3. Update canonical localization strings in `localization/strings/common.yaml` and regenerate via `python tools/localization/generate.py`.
4. Add/update unit tests (`FertilizerGrowthSpeedTest.kt`, `PhaseTwoLifecycleTest.kt`), verify with `:shared:testAndroidHostTest :app:testDebugUnitTest`, build compact APKs, verify `zipalign` + `apksigner`, commit, push, and publish GitHub APK release.

---

### Task 1: Remove 24h Cooldown in Shared Engine & Localization
- [x] **1.1** Update `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/TreeLifecycleEngine.kt` to remove the `now < r.sim.lastFertilizedAt + DAY_MS` check in `fertilize()`.
- [x] **1.2** Update `shared/src/commonMain/kotlin/com/mamxanh/shared/model/TreeSimulation.kt` so `fertilizerAvailableAt = s.fertilizerEndsAt`.
- [x] **1.3** Update `localization/strings/common.yaml` (lines 1748–1749 & 3718–3719) to remove "once every 24 hours" copy and sync `GeneratedCopy.kt` + `core-ui/src/main/res/values*/app_copy.xml`.

### Task 2: Update Tests, Verify & Build Compact APKs
- [x] **2.1** Add `fertilizerIsReusableOnceActiveDurationExpiresWithout24hCooldown()` in `FertilizerGrowthSpeedTest.kt`, `fertilizerEngineAllowsReuseImmediatelyWhenDurationExpires()` in `AntiClockCheatTest.kt`, and update `PhaseTwoLifecycleTest.kt`.
- [x] **2.2** Run `:shared:testAndroidHostTest :app:testDebugUnitTest --no-daemon`, delete stale APKs, build `:app:assembleDebug :app:assembleFullAccess --no-daemon`, verify `zipalign -c 4` and `apksigner verify`. *(5/5 `FertilizerGrowthSpeedTest`, 5/5 `AntiClockCheatTest`, `:app:testDebugUnitTest` passed; `app-debug.apk` 54.80 MB & `app-fullAccess.apk` 54.79 MB, `zipalign=0`, `apksigner=0`.)*

### Task 3: Commit, Push & Publish Release
- [x] **3.1** Commit, push on `y-tuong/quangtri`, publish GitHub release with both APKs, delete superseded release `android-soil-baseline-3c6456d3` + tag, confirm `REMAINING_COUNT=1`. *(Commit `ac4afc48`, release `android-fertilizer-reuse-ac4afc48`, `NEW_ASSETS_COUNT=2`, `REMAINING_COUNT=1`.)*
