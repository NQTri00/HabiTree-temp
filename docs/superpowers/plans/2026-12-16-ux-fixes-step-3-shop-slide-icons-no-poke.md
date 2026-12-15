# Step 3: Shop Button Swap, Tree Detail Slide Direction, Category Icons & Remove Plant Tap-Poke

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Swap Shop seed modal buttons ("Buy & plant" -> "Buy" only, "Buy for later" -> "Buy & plant"), fix Tree Detail `<` vs `>` slide animation direction, add distinct icons for every task category (keeping clock for timer tasks), and remove plant tap/drag interact poke from all plants.

## Files & Exact Changes

1. `shop/src/main/java/com/mamxanh/app/feature/shop/presentation/ui/shop/ShopCheckoutActions.kt`
   - Left (secondary) button: `"Buy & plant"` (`copy_mua_gieo_754323` / `copy_mua_gieo_1_690d4f`, dispatches `ShopPendingAction.BuyAndPlant`, enabled = `!full && canSubmit`).
   - Right (primary) button: `"Buy"` only (`copy_mua_c86bcd`, dispatches `ShopPendingAction.Buy`, enabled = `canSubmit`).

2. `tree/src/main/java/com/mamxanh/app/feature/tree/presentation/ui/detail/TreeEvent.kt` & `TreeViewModel.kt` & `app/src/main/java/com/mamxanh/app/presentation/bio/BioController.kt` & `LiveTree.kt` & `BioRouteDisplay.kt`
   - Add `val direction: Int = 1` to `TreeEvent.BrowseTo` (`-1` when clicking `<` previous, `+1` when clicking `>` next).
   - Pass `direction` into `ui.browseTree(from, to, direction)` storing `ui.pendingSlideDirection`.
   - In `BioRouteDisplay.kt`, consume `ui.pendingSlideDirection` when `currentKey` changes so `<` slides right (`direction = -1`) and `>` slides left (`direction = +1`).

3. `core-ui/src/main/res/drawable/` + `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/ui/list/TaskListScreen.kt`
   - Add vector icons matching `bio_icon_book.xml` style: `bio_icon_health.xml` (heart/pulse), `bio_icon_lifestyle.xml` (sun/routine), `bio_icon_housework.xml` (house), `bio_icon_personal.xml` (person/star).
   - Map `TaskListRow` icon: `timer -> "clock"`, `Health -> "health"`, `Study -> "book"`, `Daily life -> "lifestyle"`, `Housework -> "housework"`, `Personal -> "personal"`.

4. `core-ui/src/main/java/com/mamxanh/app/core/components/design/MattedGrowthPlantArtwork.kt` & `rigs/ModularSpriteRigRenderer.kt` & `PlantGrowthMotion.kt`
   - Remove tap and drag interact poke gesture modifiers from all Type 1 and Type 2 plants.

## Checklist

- [x] **3.1:** Swap seed checkout buttons in `ShopCheckoutActions.kt` (Left = Buy & plant, Right = Buy only).
- [x] **3.2:** Propagate `<` (`-1`) / `>` (`+1`) slide direction through `TreeEvent.BrowseTo`, `BioController.browseTree`, and `BioRouteDisplay.kt`.
- [x] **3.3:** Add 4 distinct category vector drawables (`bio_icon_health`, `bio_icon_lifestyle`, `bio_icon_housework`, `bio_icon_personal`) and wire them in `TaskListScreen.kt` (keeping `"clock"` for timer tasks).
- [x] **3.4:** Remove plant tap/drag poke interaction from `MattedGrowthPlantArtwork.kt`, `ModularSpriteRigRenderer.kt`, and `PlantGrowthMotion.kt`.
