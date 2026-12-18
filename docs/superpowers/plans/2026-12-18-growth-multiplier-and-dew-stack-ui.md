# Growth Multiplier & Active Sunlight Dew Indicator Implementation Plan

> **Goal:** Display the live total growth multiplier (e.g. `1.35×`, `2.45×`, `3.55×`) and active Sunlight Dew stack count (`×1`, `×2`, …) with countdown across Home, Tree Detail, Nutrition/Care tab, and Garden so players always know their active boost speed and never unintentionally overuse Sunlight Dews.

## Files & Exact Changes

1. **Shared Domain (`shared/src/commonMain/kotlin/com/mamxanh/shared/model/TreeLifecycle.kt`)**
   - Add `TreeStatus.fertilizerActive`, `TreeStatus.growthRateMillis`, `TreeStatus.growthMultiplierLabel` (empty when `<= 1000L`, formatted `1.1×`, `1.35×`, `2.45×`, `3.55×` via `formatGrowthMultiplier(rateMillis: Long)`).
   - Unit test in `shared/src/androidHostTest/kotlin/com/mamxanh/shared/model/FertilizerGrowthSpeedTest.kt` asserting exact `growthRateMillis` and `growthMultiplierLabel` for base (`1000L`), Basic (`1.1×`), Rich (`1.2×`), Premium (`1.35×`), 1 Dew (`2.1×`), Premium + 1 Dew (`2.45×`), Premium + 2 Dews (`3.55×`).

2. **Home, Garden, and Tree Domain/Data Projections**
   - `home/domain/.../HomeDashboard.kt` & `home/data/.../HomeDashboardDataModule.kt`: carry `activeBoosterCount`, `boosterEndsAt`, `growthMultiplierLabel` on `HomeTreeStatus`.
   - `garden/domain/.../Garden.kt` & `garden/data/.../GardenDataModule.kt` & `garden/.../GardenDisplayTree.kt` & `garden/.../GardenState.kt`: carry `activeBoosterCount`, `growthMultiplierLabel` on `GardenTreeStatus` and `GardenDisplayTree`.
   - `tree/domain/.../TreeDetailRepository.kt` & `tree/data/.../TreeDetailRepositoryImpl.kt`: carry `activeBoosterCount`, `boosterEndsAt`, `growthMultiplierLabel` on `TreeDetailRecord`.

3. **Presentation UI (`TreeHero`, `BioTreeScreen`, `BioGardenScreen`, `BioLiveTreeContent`, `BioHomeTaskRoutes`)**
   - **`TreeHero.kt` (Home & Tree Detail):**
     - Top-left next to the `Growing` stage tag: show crisp `BioTag(state.growthMultiplierLabel, "fertilizer")` whenever `growthMultiplierLabel.isNotBlank() && !dead` (e.g. `2.45×`).
     - Right status stack: keep Water countdown tag, Fertilizer countdown tag, and add a Sunlight Dew stack + countdown tag (`Dew ×2 · 05:59:42`, icon `"sun"`, `tabularNums = true`) whenever `state.activeBoosterCount > 0 && !dead`.
   - **`BioTreeScreen.kt` (Nutrition / Care tab):**
     - Above the fertilizer/dew item cards, display an active boost summary strip when `growthMultiplierLabel.isNotBlank()` or `activeBoosterCount > 0`:
       - Total speed pill: `Speed 2.45×` (EN) / `Tốc độ 2.45×` (VI)
       - Active fertilizer pill (if active): `Premium Fertilizer · 07:59:58`
       - Active Sunlight Dew pill (if `activeBoosterCount > 0`): `Sunlight Dew ×2 · 05:59:42` (EN) / `Sương Ánh Nắng ×2 · 05:59:42` (VI)
     - On the **Sunlight Dew** card itself (`BioLiveTreeContent.kt`), prefix the subtitle with `Active ×N · ` (EN) / `Đang dùng ×N · ` (VI) when `activeBoosterCount > 0` so the player sees the exact active stack count right next to the Apply button before tapping.
   - **`BioGardenScreen.kt` (Garden plot cards):**
     - Show the compact `growthMultiplierLabel` pill (`2.45×`) in the top-left of the plot artwork box whenever `t.growthMultiplierLabel.isNotBlank() && !t.dead`, and show the boost icon badge when `t.fertilized || t.activeBoosterCount > 0`.

## Verification Checklist
- [x] **Step 1:** Implement `TreeStatus.growthRateMillis` / `formatGrowthMultiplier` and run `:shared:testAndroidHostTest` (verify 0 failures).
- [x] **Step 2:** Wire Home, Garden, and Tree domain/data/presentation models and UI composables (`TreeHero`, `BioTreeScreen`, `BioGardenScreen`, `BioLiveTreeContent`, `BioHomeTaskRoutes`).
- [x] **Step 3:** Build compact `app-debug.apk` & `app-fullAccess.apk`, verify `zipalign -c 4` and `apksigner verify`.
- [x] **Step 4:** Live `Small_Phone` visual verification: install `app-fullAccess.apk`, water a growing plant, apply Premium Fertilizer + 2 Sunlight Dews, capture fresh screenshots of Tree Detail (Nutrition tab + Hero), Home, and Garden, and visually inspect via `read_file` confirming `3.55×`, `Dew ×2` with countdown, `Active ×2` on the Dew card, and `CRASH=False`.
- [x] **Step 5:** Commit, push to `y-tuong/quangtri`, publish GitHub APK release, delete superseded release + tag, confirm `REMAINING_COUNT=1`.
