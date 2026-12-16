# Step 3: Collection Sorted by Cost & Plant Sale Value `1/4 * buyPrice * stage`

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Sort plants in the Collection (Encyclopedia) strictly from lowest to highest cost, and compute plant sell coin reward as `(buyPrice * stage) / 4` (`1/4 * buyPrice * stage`).

## Files & Exact Changes
1. `app/src/main/java/com/mamxanh/app/presentation/bio/BioCatalogRouteContent.kt`
   - `liveEncyclopediaRouteContent`: sort `catalog` by `it.price` ascending before indexing.
   - `previewEncyclopediaRouteContent`: sort `world.species` by `it.i("price")` ascending before indexing.
2. `shared/src/commonMain/kotlin/com/mamxanh/shared/model/TreeLifecycle.kt`
   - Add `fun plantSaleValue(seedPrice: Int, currentStage: Int): Int = (seedPrice.coerceAtLeast(0) * currentStage.coerceAtLeast(1)) / 4`.
3. `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/TreeLifecycleEngine.kt`
   - In `saleQuote(id)` and `dispose(id, sell, key)`: compute `nominal = if (r.free) 0 else plantSaleValue(lifecycleProfile(r.species).seedPrice, r.sim.stageIndex + 1)`.
4. `shared/src/commonMain/kotlin/com/mamxanh/shared/model/TreeSimulation.kt`
   - Line 154: compute `TreeStatus.salePrice = if (freeStarter) 0 else plantSaleValue(p.seedPrice, index + 1)`.
5. `app/src/test/java/com/mamxanh/app/PlantDataDrivenThemeAndGlowTest.kt`
   - Add unit test verifying `plantSaleValue(200, 6) == 300`, `plantSaleValue(900, 9) == 2025`, `plantSaleValue(4500, 12) == 13500`, `plantSaleValue(0, 1) == 0`.

## Checklist
- [x] **3.1:** Sort Collection/Encyclopedia by cost low → high in `BioCatalogRouteContent.kt`.
- [x] **3.2:** Implement `plantSaleValue(seedPrice, currentStage)` in `TreeLifecycle.kt`, `TreeLifecycleEngine.kt`, and `TreeSimulation.kt`.
- [x] **3.3:** Add unit tests verifying `plantSaleValue` formula.
