# Sunlight Dew Rate Fix (+0.1×) & Option 2 Next-Expiry Live Countdown Plan

> **Goal:** Fix Sunlight Dew additive rate to `+0.1×` (`100L`: `1× + 1 Dew = 1.1×`, `1.35× + 2 Dews = 1.55×`), switch Dew expiry tracking to **Option 2 (Next-Expiry Countdown)** with live stack step-down (`×2 → ×1` right when timer hits `00:00:00`), and update all copy/descriptions consistently across the codebase.

## Exact Changes

1. **Shared Simulation & Domain (`TreeLifecycle.kt`, `TreeSimulation.kt`, `TreeLifecycleEngine.kt`)**
   - Change `SUNLIGHT_DEW_RATE_ADD` from `1100L` → `100L` (`+0.1×` / `+10%` per Dew).
   - Update `TreeLifecycle.kt` & `TreeLifecycleEngine.kt` copy strings (`+1.1×` → `+0.1×`, clarifying solo = `1.1×`, stackable `+0.1×` each).
   - In `TreeSimulation.kt` (`treeStatus`):
     - Change `boosterEndsAt` from `maxOrNull()` → `minOrNull()` (soonest expiring Dew).
     - Add `activeBoosterExpiries: List<Long>` (sorted list of active Dew expiry timestamps) on `TreeStatus` + `baseGrowthRateMillis` so UI can live-step `×N`, timer, and total multiplier (`1.55× → 1.45×`) at the exact second an earlier Dew expires!
   - Update `FertilizerGrowthSpeedTest.kt` and `AntiClockCheatTest.kt` to assert:
     - Water + 1 Dew = `1100L` (`1.1×`)
     - Water + Premium (`1350L`) + 1 Dew = `1450L` (`1.45×`)
     - Water + Premium (`1350L`) + 2 Dews = `1550L` (`1.55×`)
     - Option 2 staggered expiries (`[+4h, +6h]`): `boosterEndsAt == +4h` (`minOrNull()`), after 4h drops to `activeBoosterCount == 1`, `boosterEndsAt == +6h`, `growthMultiplierLabel == "1.45×"`.

2. **Home, Tree, Shop & App Projections + Live UI**
   - Pass `activeBoosterExpiries: List<Long>` and `baseGrowthRateMillis: Long` through `HomeTreeCare`, `TreeDetailRecord`, `TreeHeroState`, `TreeScreenState`, `BioHomeTaskRoutes`, `BioLiveTreeContent`.
   - Add `rememberLiveDewStackState(expiries: List<Long>)` in `EffectCountdown.kt`.
   - In `TreeHero.kt`: derive live `dewState` and live `growthMultiplierLabel` (recomputed from `baseGrowthRateMillis + dewState.activeCount * SUNLIGHT_DEW_RATE_ADD`) so both `Dew ×N · HH:MM:SS` and the `1.55×` pill step down together in real time!
   - In `BioTreeScreen.kt` & `BioLiveTreeContent.kt`:
     - Update Sunlight Dew copy from `+1.1×` → `+0.1×`.
     - Show `Next −1 in HH:MM:SS` (EN) / `Giảm 1 sau HH:MM:SS` (VI) on the Dew tag/card when `activeCount > 1`, so the player immediately understands why the timer counts down to the next drop.
   - In `BioPurchaseDetails.kt` (Shop): update `rate` from `"+1.1"` → `"+0.1"`.

## Verification Checklist
- [x] **Step 1:** Update `TreeLifecycle.kt`, `TreeSimulation.kt`, `TreeLifecycleEngine.kt`, `FertilizerGrowthSpeedTest.kt`, and `AntiClockCheatTest.kt`.
- [x] **Step 2:** Wire `activeBoosterExpiries` & `baseGrowthRateMillis` across `home`, `tree`, `shop`, and `app` UI, and add `rememberLiveDewStackState`.
- [x] **Step 3:** Run `:shared:testAndroidHostTest :app:assembleDebug :app:assembleFullAccess --no-daemon`, verify 0 test failures + `zipalign -c 4` + `apksigner verify`.
- [x] **Step 4:** Live `Small_Phone` verification with staggered Dew expiries (`+4h` and `+6h` + Premium Fertilizer): visually inspect `1.55×` + `Dew ×2 · 03:59:xx` (next expiry, NOT `05:59:xx`!) + `Next −1 in 03:59:xx` on Nutrition tab + `1.55×` on Garden Plot `01`, and `CRASH=False`.
- [x] **Step 5:** Commit, push to `y-tuong/quangtri`, publish GitHub APK release, delete superseded release + tag, confirm `REMAINING_COUNT=1`.
