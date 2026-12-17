# Plant Guide Display (Latest Unlocked Stage & Shadow Only When Never Bought) — Step 1 Plan

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Ensure every Plant Guide (`Encyclopedia` and `Species`) view in both `mamxanh-redesign` (web) and `thuc-tap-sinh` (Android) renders the plant's **latest unlocked stage with no shadow** when owned/discovered, and **only the shadow** when never bought/discovered.

**Architecture:** Pass `stage = highestStage.coerceAtLeast(1)` and `stages = formCount` into `BioProductCard` for unlocked encyclopedia entries (instead of default `stage = 0` which resolves to max stage), guard `SpeciesScreen` hero artwork with `state.highest.coerceAtLeast(1)` when `discovered || owned > 0 || highest > 0`, and mirror the exact rule in `E:\Workspace\mamxanh-redesign\app.js` (`encyclopedia()` and `speciesPage()`).

**Tech Stack:** Vanilla JS (`mamxanh-redesign`), Jetpack Compose (`core-ui`, `catalog`, `app`).

---

### Task 1: Update Web Prototype (`E:\Workspace\mamxanh-redesign`) First
**Files:**
- Modify: `E:\Workspace\mamxanh-redesign\app.js:680-682`

- [x] **1.1** In `encyclopedia()` (`app.js:680`), compute `const unlocked = records[i].discovered || records[i].planted > 0 || records[i].seeds > 0 || records[i].highest > 0; const displayStage = unlocked ? Math.max(1, records[i].highest) : (s.stages || 12);` and render `bioPlantGrowthArt({species:s.id, stage:displayStage})` with `class="${unlocked ? '' : 'silhouette-art'}"`.
- [x] **1.2** In `speciesPage()` (`app.js:682`), compute `const unlocked = discovered || record.planted > 0 || record.seeds > 0 || highest > 0;` and render `stageArt(unlocked ? Math.max(1, highest) : s.stages)` with `class="hero-art ${unlocked ? '' : 'silhouette-art'}"`.
- [x] **1.3** Run `python E:\Workspace\mamxanh-redesign\package-html.py` to repackage `mamxanh-redesign.html` and confirm exit code 0.

### Task 2: Update Android Plant Guide Composables (`core-ui`, `catalog`, `app`)
**Files:**
- Modify: `core-ui/src/main/java/com/mamxanh/app/core/components/design/BioProductCards.kt`
- Modify: `app/src/main/java/com/mamxanh/app/presentation/bio/BioCatalogRouteContent.kt`
- Modify: `app/src/main/java/com/mamxanh/app/presentation/bio/BioMainScreens.kt`
- Modify: `catalog/src/main/java/com/mamxanh/app/feature/catalog/presentation/ui/species/SpeciesScreen.kt`

- [x] **2.1** Add `stage: Int = 0` and `stages: Int = 0` parameters to `BioProductCard(...)` in `BioProductCards.kt`. When `seed && known` (in `encyclopedia` mode), render `BioPlant(id, Modifier.fillMaxSize().padding(AppDimensions.Dp6), stage = stage.coerceAtLeast(1), stages = stages)` with NO shadow; when `seed && !known`, render only the blurred silhouette shadow.
- [x] **2.2** In `BioCatalogRouteContent.kt` (`liveEncyclopediaRouteContent`), pass `known = entry != null && (entry.discovered || entry.planted > 0 || entry.ownedSeeds > 0 || entry.highestStage > 0)`, `stage = (entry?.highestStage ?: 0).coerceAtLeast(1)`, and `stages = item.formCount` to `BioProductCard`.
- [x] **2.3** In `BioMainScreens.kt` (`BioProduct`), pass `stage = if (encyclopedia && known) world.record(id).i("highest").coerceAtLeast(1) else 0` and `stages = if (encyclopedia && known) item.i("stages") else 0` to `BioProductCard`.
- [x] **2.4** In `SpeciesScreen.kt`, compute `val unlocked = state.discovered || state.owned > 0 || state.highest > 0`. When `unlocked`, render `BioPlant(..., stage = state.highest.coerceAtLeast(1), stages = state.stages, animated = true)` with no shadow; otherwise render only the blurred silhouette shadow.

### Task 3: Verification (Static & Diff Check)
- [x] **3.1** Verify `git diff` across `BioProductCards.kt`, `BioCatalogRouteContent.kt`, `BioMainScreens.kt`, and `SpeciesScreen.kt` shows no regressions to Shop/Inventory `BioSeedPreviewArtwork`.
