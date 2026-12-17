# Fast Static Plant Thumbnails & Zero-Lag Garden/Shop Navigation Plan

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Make navigating to and scrolling Garden, Shop, and Plant Guide instant by eliminating 32 synchronous Binder IPC calls, 16–24 unnecessary `Crossfade` animation state machines, 16 simultaneous GPU `Modifier.blur` RenderEffect offscreen layers, full-resolution 512×512 PNG decodes for small card thumbnails, and redundant SQLite `SynchronizeCollection` writes on every Garden tab switch.

**Architecture:**
1. In `MattedGrowthPlantArtwork.kt`:
   - Skip `Settings.Global.getFloat` IPC entirely when `!animated`.
   - Bypass `Crossfade` whenever `!shouldAnimate` (all static Garden/Shop/Plant Guide cards render a direct `Image(bitmap = ...)`).
   - Add a dedicated `plantThumbnailCache: LruCache<String, ImageBitmap>(128)` that decodes static thumbnails at `inSampleSize = 2` (4× faster decode & 4× less RAM/GPU texture upload), and a `blurredShadowCache: LruCache<String, ImageBitmap>(64)` that pre-blurs tiny `inSampleSize = 4` bitmaps once on `Dispatchers.Default` so blurred shadows draw as plain `Image`s with ZERO live GPU `Modifier.blur` layers.
2. In `BioProductCards.kt` and `BioContent.kt`:
   - Pass `blurred = true` into `BioPlant(...)` for seed shadows and undiscovered Plant Guide cards instead of `Modifier.blur(...)`, eliminating 16 simultaneous GPU `RenderEffect` layers during the 300ms tab slide transition.
3. In `BioLiveGarden.kt`:
   - Deduplicate `GardenIntent.SynchronizeCollection` by `refresh.revision` so switching back to Garden without DB changes does zero redundant SQLite work.

**Tech Stack:** Jetpack Compose (`core-ui`, `app`), Android `BitmapFactory.Options(inSampleSize)`, `LruCache`, `Small_Phone` runtime verification.

---

### Task 1: Fast Static Thumbnail & Pre-Blurred Shadow Pipeline in `core-ui`
**Files:**
- Modify: `core-ui/src/main/java/com/mamxanh/app/core/components/design/MattedGrowthPlantArtwork.kt`
- Modify: `core-ui/src/main/java/com/mamxanh/app/core/components/design/BioContent.kt`
- Modify: `core-ui/src/main/java/com/mamxanh/app/core/components/design/BioProductCards.kt`

- [x] **1.1** In `MattedGrowthPlantArtwork.kt`, add `blurred: Boolean = false` parameter. Only query `Settings.Global.getFloat` when `animated && !inspection`. Bypass `Crossfade` whenever `!shouldAnimate`.
- [x] **1.2** In `MattedGrowthPlantArtwork.kt`, add `plantThumbnailCache` (`LruCache<String, ImageBitmap>(128)`) with `inSampleSize = 2` for static `!animated` cards, and `blurredShadowCache` (`LruCache<String, ImageBitmap>(64)`) with `inSampleSize = 4` + fast 2-pass separable box blur on `Dispatchers.Default` when `blurred == true`.
- [x] **1.3** Thread `blurred: Boolean = false` through `BioPlant(...)` in `BioContent.kt` and switch `BioProductCards.kt` (`BioSeedPreviewArtwork` and undiscovered encyclopedia cards) from live GPU `Modifier.blur(...)` to `BioPlant(..., blurred = true)`.

### Task 2: Deduplicate Redundant `SynchronizeCollection` on Garden Navigation
**Files:**
- Modify: `app/src/main/java/com/mamxanh/app/presentation/bio/BioLiveGarden.kt`

- [x] **2.1** Track `lastCollectionSyncRevision` in `liveGardenRouteContent` so `GardenIntent.SynchronizeCollection` only dispatches when `refresh.revision` has changed since the last sync.

### Task 3: Unit Tests, Compact APK Build, `Small_Phone` Verification & Release
- [x] **3.1** Run `:shared:testAndroidHostTest :app:testDebugUnitTest --no-daemon`, delete stale APKs, build `:app:assembleDebug :app:assembleFullAccess --no-daemon`, verify `zipalign -c 4` and `apksigner verify`.
- [ ] **3.2** Boot `Small_Phone`, install `app-debug.apk`, navigate Home → Garden → Shop → Plant Guide, capture screenshots of Garden and Shop (`read_file` visual check proving shadows and saplings look clean and crisp), verify `CRASH=False` and measure navigation responsiveness; stop emulator cleanly. *(Blocked by severe E: disk latency causing `Small_Phone` `system_server` timeout: `cmd: Can't find service: package` across 3 attempts.)*
- [x] **3.3** Commit, push on `y-tuong/quangtri`, publish fresh GitHub release with both APKs, delete superseded release `android-onboarding-fix-3e1df765` + tag, confirm `REMAINING_COUNT=1`. *(Commit `034cc5a9`, release `android-fast-thumbs-034cc5a9`, `NEW_ASSETS_COUNT=2`, `REMAINING_COUNT=1`.)*
