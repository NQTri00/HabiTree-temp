# Step 2 — Eliminate Cold-Launch Default-Green Theme Flash Plan

> **Goal:** Ensure that when the user shuts down and reopens the app, frame 0 renders immediately in the Home plant's theme color (zero default-green flash and zero unwanted startup transition from green to the plant's palette).

## Root Cause (Verified via Systematic Debugging)
- In `BioApplication.kt`, `homeSpecies` comes from `liveHome?.state?.selectedTreeSpecies.orEmpty()`.
- On cold start, `HomeViewModel` loads asynchronously on `Dispatchers.IO`, so on frame 0 `homeSpecies` is `""`, causing `BioTheme("")` to render default green (`succulent`) and then animate 1,000ms to the real Home plant's palette once `HomeViewModel` emits.

## Exact Changes
1. **Synchronous Last-Home-Species Cache (`app/src/main/java/com/mamxanh/app/presentation/bio/StartupThemePrefs.kt`)**
   - Lightweight `SharedPreferences("habitree_ui_prefs")` helper:
     - `readLastHomeSpecies(context): String` (fast synchronous read on startup).
     - `writeLastHomeSpecies(context, speciesId)` (updates via `apply()` whenever the resolved Home plant species changes, including on Home selection and after backup import).
2. **Wire into `BioNativeHost.kt` & `BioApplication.kt` & `BioDesign.kt`**
   - In `BioNativeHost.kt`:
     - Read `val cachedHomeSpecies = remember(context) { StartupThemePrefs.readLastHomeSpecies(context) }` synchronously on frame 0.
     - Persist `homeSpecies` to `StartupThemePrefs` whenever `!world.loading && !homeState.isLoading && homeSpecies.isNotBlank()`.
     - Pass `initialHomeSpecies = cachedHomeSpecies` into `BioApplication(...)`.
   - In `BioApplication.kt`:
     - Use `homeSpecies = liveHome?.state?.selectedTreeSpecies?.ifBlank { initialHomeSpecies } ?: initialHomeSpecies` so frame 0 immediately uses `cachedHomeSpecies`!
   - In `BioDesign.kt`:
     - Ensure `BioTheme(speciesId)` initializes `fromPalette` and `toPalette` to `bioPaletteForSpecies(speciesId)` on frame 0 (no transition on initial composition).
   - Also set `window.decorView.setBackgroundColor(...)` in `MainActivity.onCreate` from `bioPaletteForSpecies(StartupThemePrefs.readLastHomeSpecies(this)).bg.toArgb()` so even the Android window surface before the first Compose frame matches the Home plant's exact background color (zero white/green flash)!

## Verification Checklist
- [x] **2.1:** Create `StartupThemePrefs.kt` and wire it into `MainActivity.kt` (`decorView.setBackgroundColor`), `BioNativeHost.kt`, and `BioApplication.kt` (verified `BioTheme` initializes `fromPalette == toPalette == target`, `progress = 1f` on frame 0).
- [x] **2.2:** Build compact `app-debug.apk` (`55.95 MB`, NO `app-fullAccess.apk`), verified `zipalign -c 4` (`0`) and `apksigner verify` (`0`).
- [ ] **2.3:** Live `Small_Phone` cold-relaunch screenshot verification (blocked in this host session: Windows WHPX guest kernel stalls at `early console in extract_kernel` across both `Small_Phone` and `Pixel_10_Pro_XL`).
- [ ] **2.4:** Commit, push to `y-tuong/quangtri`, and publish GitHub Release with `app-debug.apk` + `habitree-fullaccess-save.htsave` (deleting superseded release + tag so `REMAINING_COUNT=1`).
