# Anti-Clock-Cheat Monotonic Tree Growth Plan

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Prevent users from cheating plant growth by advancing (or rolling back) the Android device's Date & Time, by anchoring tree simulation time against monotonic `SystemClock.elapsedRealtime()` (`clock.elapsed()`) in `TreeLifecycleEngine`.

**Architecture:**
1. In `TreeLifecycleEngine.kt`, introduce `sampleClock(): ClockSample(trustedNow, tampered)` backed by `meta` keys `tree_anchor_wall`, `tree_anchor_elapsed`, and `tree_clock_high` with a 2-minute NTP tolerance (`CLOCK_DRIFT_TOLERANCE_MS = 2 * 60_000L`).
2. Within the same boot session (`elapsedNow >= anchorElapsed`), compute `expectedWall = anchorWall + (elapsedNow - anchorElapsed)`. If `|wallNow - expectedWall| > 2 min` (forward or backward jump), return `tampered = true` and clamp `trustedNow = maxOf(expectedWall, high)` without poisoning `tree_anchor_*` or `tree_clock_high`.
3. Route all `TreeLifecycleEngine` reads (`load`) and mutations (`initializeNew`, `water`, `waterAll`, `fertilize`, `dispose`, `event`, `canMutateNow`) through `sampleClock()`, blocking mutations while tampered and recovering seamlessly when real time is restored.

**Tech Stack:** Kotlin Multiplatform (`shared`), Android `SystemClock.elapsedRealtime()`, SQLite `meta` table, `:shared:testAndroidHostTest`, `:app:testDebugUnitTest`.

---

### Task 1: Write Failing Anti-Clock-Cheat Unit Tests (TDD Red)
**Files:**
- Create: `shared/src/androidHostTest/kotlin/com/mamxanh/shared/model/AntiClockCheatTest.kt`

- [x] **1.1** Create `AntiClockCheatTest.kt` with an in-memory `GameSqlConnection` + `TamperableTestClock` (independent `wallTime` and `elapsedTime`) testing:
  1. Forward jump by `+8h` and `+14d` (same boot, `elapsedTime` +5s) produces **zero fake growth** (only 5 real seconds) and blocks `water`/`fertilize`.
  2. Restoring device clock to real time after a forward jump recovers cleanly and resumes normal growth and care actions.
  3. Backward jump by `-2h` blocks care mutations and does not regress growth.
  4. Normal progression (`wallTime` and `elapsedTime` both advance `+8h`) grows normally to `GROWTH_DAY_UNITS`.
  5. Small NTP adjustment (`+45s`, within 2-minute tolerance) is accepted without false positive.
  6. Device reboot (`elapsedTime` resets to `< anchorElapsed`) re-anchors when `wallTime >= anchorWall` and blocks when `wallTime < anchorWall`.
- [x] **1.2** Run `:shared:testAndroidHostTest --no-daemon` and confirm `AntiClockCheatTest` FAILS on forward clock cheat before the fix. *(Confirmed: `forwardDeviceClockJumpDoesNotGrowPlantAndBlocksMutationsUntilRestored FAILED` at line 188.)*

### Task 2: Implement Monotonic Clock Anchoring in `TreeLifecycleEngine`
**Files:**
- Modify: `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/TreeLifecycleEngine.kt`

- [x] **2.1** Add `CLOCK_DRIFT_TOLERANCE_MS = 2 * 60_000L`, `ClockSample`, and `sampleClock()` to `TreeLifecycleEngine.kt`.
- [x] **2.2** Update `canMutateNow()`, `safe()`, `load()`, `initializeNew()`, `event()`, `waterRecord()`, `water()`, `waterAll()`, `fertilize()`, and `dispose()` to use `sampleClock().trustedNow` and block mutations when `sample.tampered` is true.

### Task 3: Verify, Build Compact APKs, Commit, Push & Release
- [x] **3.1** Run `:shared:testAndroidHostTest :app:testDebugUnitTest --no-daemon --rerun-tasks` and confirm all tests pass (including `AntiClockCheatTest` and `FertilizerGrowthSpeedTest`). *(4/4 `AntiClockCheatTest` + 4/4 `FertilizerGrowthSpeedTest` + `:app:testDebugUnitTest` passed.)*
- [x] **3.2** Delete stale APKs, build `:app:assembleDebug :app:assembleFullAccess --no-daemon`, verify `zipalign -c 4` and `apksigner verify`. *(`app-debug.apk` 54.80 MB & `app-fullAccess.apk` 54.79 MB, `zipalign=0`, `apksigner=0`.)*
- [x] **3.3** Commit, push on `y-tuong/quangtri`, publish fresh GitHub release with both APKs, delete superseded release `android-fast-thumbs-034cc5a9` + tag, confirm `REMAINING_COUNT=1`. *(Commit `dda33af6`, release `android-anti-clock-cheat-dda33af6`, `NEW_ASSETS_COUNT=2`, `REMAINING_COUNT=1`.)*
