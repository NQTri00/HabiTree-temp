# Step 1: Garden 1-Line Ellipsis Plant Names & Shop Price Low-to-High Sorting

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Enforce single-line `"..."` ellipsis for plant names in the Garden grid and sort all Shop seed plants strictly from lowest to highest price.

## Files & Exact Changes

1. `garden/src/main/java/com/mamxanh/app/feature/garden/presentation/ui/garden/BioGardenScreen.kt`
   - Line 201: Change `Bt(name, size = GardenTokens.PLOT_NAME_SIZE, semi = true)` to `Bt(name, size = GardenTokens.PLOT_NAME_SIZE, semi = true, maxLines = 1)` (automatically applies `TextOverflow.Ellipsis` in `Bt`).
2. `core-ui/src/main/java/com/mamxanh/app/core/components/design/BioProductCards.kt`
   - `commerceProducts(tab)`: sort `"seeds"` (`else` branch) by `it.price` ascending (`catalog.sortedBy { it.price }.map { ... }`).
3. `app/src/main/java/com/mamxanh/app/presentation/bio/BioShopInventoryContent.kt`
   - `catalogProducts(world, tab)`: sort seeds (`else` branch) by `it.i("price")` ascending.
4. `shop/src/main/java/com/mamxanh/app/feature/shop/presentation/ui/shop/ShopScreen.kt`
   - Line 112: sort `shopCatalog` by `it.price` ascending (`shopCatalog.sortedBy { it.price }`).
5. `app/src/test/java/com/mamxanh/app/PlantDataDrivenThemeAndGlowTest.kt`
   - Add unit test asserting `commerceProducts("seeds")` prices are strictly non-decreasing (low → high).

## Checklist

- [x] **1.1:** Update `BioGardenScreen.kt` to enforce `maxLines = 1` (with ellipsis) on Garden plant names.
- [x] **1.2:** Update `BioProductCards.kt`, `BioShopInventoryContent.kt`, and `ShopScreen.kt` to sort shop plants by price low → high.
- [x] **1.3:** Add unit test verifying shop seed price ascending sort order.
