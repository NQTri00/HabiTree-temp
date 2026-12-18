# Systemic Plant Soil Baseline Alignment Plan

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Align the vertical soil baseline of all static plant growth PNGs (`core-ui/src/main/assets/plant_growth/<species>/stage_*.png`) to the canonical `93.8%` canvas baseline so `pitcher` (currently sitting low at `95.1%–99.8%`), `parasol` (floating high at `85.0%`), `phoenix` (`90.4%`), `crucible` (`85.4%–88.5%`), and early `bamboo`/`tideweaver` stages sit dead-level with every other plant in Garden, Shop, Inventory, and Plant Guide cards.

**Architecture:**
1. Audit all 16 species × all stages' vertical alpha bounding boxes (`minY%`, `maxY%`) and inspect visual contact sheets (`soil_alignment_before.png`, `soil_alignment_other8.png`).
2. Shift only misaligned stages (`|maxY - 93.8%| > 1.0%`) vertically onto the `93.8%` baseline without resampling or clipping (`minY >= 2%`, `maxY <= 94%`), preserving original pixel sharpness and transparency.
3. Generate and visually inspect `soil_alignment_after.png` proving every species sits cleanly on the `93.8%` red guide line with zero top/bottom clipping.
4. Build verified compact APKs (`app-debug.apk`, `app-fullAccess.apk`), verify `zipalign` + `apksigner`, commit, push, and publish fresh GitHub APK release (`REMAINING_COUNT=1`).

**Tech Stack:** Python (`Pillow`), Android `:core-ui` assets, Gradle `:app:assembleDebug :app:assembleFullAccess`.

---

### Task 1: Audit All 16 Species Baselines
- [x] **1.1** Measure `minY%` and `maxY%` across all 16 species in `core-ui/src/main/assets/plant_growth/`.
- [x] **1.2** Render and visually inspect `soil_alignment_before.png` and `soil_alignment_other8.png` (`read_file`), confirming `pitcher` sits too low (`95.1%–99.8%`), while `parasol` (`85.0%`), `phoenix` (`90.4%`), `crucible` stages 1–9 (`85.4%–88.5%`), and early `bamboo`/`tideweaver` float above `93.8%`.

### Task 2: Align Misaligned Species PNGs to Canonical `93.8%` Baseline & Visually Verify
- [x] **2.1** Shift misaligned stages in `core-ui/src/main/assets/plant_growth/{pitcher,parasol,phoenix,crucible,bamboo,tideweaver}/stage_*.png` vertically so `maxY` lands on `93.8%` with zero clipping. *(Shifted 53 stage PNGs cleanly with zero resampling or clipping.)*
- [x] **2.2** Re-measure all 16 species' `minY%`/`maxY%` and render + visually inspect `E:\Workspace\habitree-architecture-evidence\soil_alignment_after.png` (`read_file`) proving all plants sit dead-level on the `93.8%` baseline. *(Visually verified via `read_file`: all 8 columns dead-level on `93.8%`.)*

### Task 3: Build Compact APKs, Commit, Push & Release
- [x] **3.1** Delete stale APKs, run `:app:assembleDebug :app:assembleFullAccess --no-daemon`, verify `zipalign -c 4` and `apksigner verify`. *(`app-debug.apk` 54.80 MB & `app-fullAccess.apk` 54.79 MB, `zipalign=0`, `apksigner=0`.)*
- [x] **3.2** Commit, push on `y-tuong/quangtri`, publish fresh GitHub release with both APKs, delete superseded release `android-anti-clock-cheat-dda33af6` + tag, confirm `REMAINING_COUNT=1`. *(Commit `3c6456d3`, release `android-soil-baseline-3c6456d3`, `NEW_ASSETS_COUNT=2`, `REMAINING_COUNT=1`.)*
