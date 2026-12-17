# Onboarding Unchosen Starter Seed (`snake`) Collection Leak Fix Plan

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Prevent the pre-seeded default starter seed (`snake`) from being marked as discovered in `species_records` (Plant Guide / Collection) when the user chooses a different starter plant (`aloe` or `lavender`) during onboarding.

**Architecture:**
1. Gate `own(s.id) > 0` discovery in `LivingGardenEngine.synchronize()` behind `meta("onboarded", "1") == "1"` so pre-onboarding inventory scaffolding never pollutes `species_records`.
2. In `EngagementEngine.act(EngagementAction.Onboard)`, when swapping `oldStarter` out of `inventory` for the user's chosen `a.seed`, explicitly clear `discovered_at = 0` on `species_records` for `oldStarter` if never planted (`first_planted = 0 AND highest_stage < 0`).

**Tech Stack:** KMP Shared SQLite Engine (`shared`), real-runtime fresh-install onboarding verification on `Small_Phone`.

---

### Task 1: Fix Pre-Onboarding Discovery & Starter Swap Cleanup
**Files:**
- Modify: `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/LivingGardenEngine.kt`
- Modify: `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/EngagementEngine.kt`

- [x] **1.1** In `LivingGardenEngine.synchronize()`, read `val onboarded = meta("onboarded", "1") == "1"` and compute `val discovered = if (individuals.isNotEmpty() || (onboarded && own(s.id) > 0)) clock.now() else 0L`.
- [x] **1.2** In `EngagementEngine.act(EngagementAction.Onboard)`, after swapping `oldStarter` for `a.seed`, if `a.seed != oldStarter` and `inventory` count of `oldStarter` is `0`, execute `UPDATE species_records SET discovered_at=0 WHERE id=? AND first_planted=0 AND highest_stage<0`.

### Task 2: Build Compact APKs & Verify Fresh-Install Onboarding on `Small_Phone`
- [x] **2.1** Run `:shared:testAndroidHostTest :app:testDebugUnitTest --no-daemon`, delete stale APKs, build `:app:assembleDebug :app:assembleFullAccess --no-daemon`, and verify `zipalign -c 4` and `apksigner verify`.
- [x] **2.2** Boot `Small_Phone`, `pm clear com.mamxanh.app` (true fresh install!), walk through onboarding selecting **Juicy aloe** (`aloe`, NOT `snake`), open **Plant guide**, capture screenshot, and visually inspect via `read_file` proving:
  - Collection count is **`1/16`** (NOT `2/16`!).
  - **Juicy aloe** is `Discovered` (stage 1 sprout, no shadow).
  - **Green snake plant** is **`Undiscovered`** (shadow only).
  - `CRASH=False` in `logcat`; stop emulator cleanly.

### Task 3: Commit, Push & GitHub APK Release
- [ ] **3.1** Commit and push on `y-tuong/quangtri`, publish fresh GitHub APK release with both compact APKs, delete superseded release `android-timer-cadence-40843e47` + tag, and confirm `REMAINING_COUNT=1`.
