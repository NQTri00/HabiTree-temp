# Step 1: Delete Dead Legacy Mint UI Screens, Components & Unused Raster Asset

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove 86 dead legacy Kotlin UI files (>11,600 lines of unreachable pre-Bio Mint UI code) and the unused `bio_plant_succulent.png` (1.04 MB) without touching any active Bio screen, Koin DI module, domain/data/shared layer, or unit test.

## Exact Changes

- [x] **1.1:** Remove unused import `import com.mamxanh.app.feature.garden.presentation.ui.livinggarden.Encyclopedia` from `garden/src/main/java/com/mamxanh/app/feature/garden/presentation/ui/garden/BioGardenScreen.kt`.
- [x] **1.2:** Delete unused 1.04 MB raster `app/src/main/res/drawable-nodpi/bio_plant_succulent.png`.
- [x] **1.3:** Delete all 9 dead legacy debug shell files in `app/src/debug/java/com/mamxanh/app/presentation/ui/`:
  - `AppContract.kt`, `AppViewModel.kt`, `DataSettingsContent.kt`, `DataSettingsScreen.kt`, `GardenMessageDialog.kt`, `GardenTrailBar.kt`, `MamXanhAppContent.kt`, `MamXanhAppPreviewFixtures.kt`, `ReferenceScreenPreviews.kt`.
- [x] **1.4:** Delete all 77 dead legacy main UI/component Kotlin files verified unreachable by exact transitive closure:
  - `app` (1): `BioModalControls.kt`
  - `core-ui` (28): `GardenArchedHeading.kt`, `GardenForestScene.kt`, `GardenFormControls.kt`, `GardenJournalPage.kt`, `GardenLandmark.kt`, `GardenPageHeader.kt`, `GardenPaintedControls.kt`, `GardenPastoralBackdrop.kt`, `GardenPlantPortrait.kt`, `GardenPriceTag.kt`, `GardenSceneArtwork.kt`, `GardenSceneBackdrop.kt`, `GardenSeedBasketSurface.kt`, `GardenSprig.kt`, `MintCatalogTabs.kt`, `MintComponents.kt`, `MintDetailComponents.kt`, `MintDialog.kt`, `MintFeedback.kt`, `MintScrollEdges.kt`, `MintSprout.kt`, `MintTreeControls.kt`, `PaintedGardenPlant.kt`, `SimpleGardenArt.kt`, `SimpleSceneDetails.kt`, `SimpleSpeciesPlant.kt`, `TreeIllustration.kt`, `WebDesignComponents.kt`
  - `garden` (15): `GardenCareDialogs.kt`, `GardenIslandArtwork.kt`, `GardenPlantingDialog.kt`, `GardenPreviewFixtures.kt`, `GardenScreen.kt`, `VisibleGardenPlots.kt`, plus all 9 files in `livinggarden/`
  - `home` (2): `HomeScreen.kt`, `HomeTaskAndLinks.kt`
  - `inventory` (5): `InventoryItem.kt`, `InventoryScreen.kt`, `InventorySeed.kt`, `InventoryTab.kt`, `InventoryUiState.kt`
  - `shop` (2): `PurchaseConfirmation.kt`, `ShopScreen.kt`
  - `stats` (3): `StatsScreen.kt`, `WeekSproutChart.kt`, `PressedGinkgo.kt`
  - `tasks` (16): `AddTaskDialog.kt`, `TaskDetails.kt`, `EngagementDayCalendar.kt`, `EngagementFocus.kt`, `EngagementHeader.kt`, `EngagementReviewScreens.kt`, `EngagementScreens.kt`, `EngagementSettings.kt`, `EngagementTemplates.kt`, `EngagementUiState.kt`, `OnboardingSettings.kt`, `TaskFilter.kt`, `TaskListComponents.kt`, `TasksAction.kt`, `TasksScreen.kt`, `TasksState.kt`
  - `tree` (5): `TreeInteractionParts.kt`, `TreeInteractionScreen.kt`, `TreeDetailSections.kt`, `TreeDetailTabs.kt`, `TreeHeroPlantShadow.kt`
- [x] **1.5:** Verify via `git status` that all 86 dead `.kt` files + `bio_plant_succulent.png` are cleanly removed.
