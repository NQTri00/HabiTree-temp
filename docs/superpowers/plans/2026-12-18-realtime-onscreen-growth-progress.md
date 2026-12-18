# Real-Time Lightweight On-Screen Growth Progress Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make plant growth progress (`%`, progress bar, and stage) update in real time across Home, Plant Detail (Hero + Info tab), and Garden ONLY while visible on screen, and immediately refresh to the exact current growth `%` when returning from off-screen/background, using an ultra-lightweight pure-math smart-sleep scheduler with zero DB polling.

**Architecture:**
- Add a pure-Kotlin `LiveTreeGrowthAnchor` + `LiveTreeGrowthDisplay` + `projectLiveTreeGrowth(anchor, nowMillis)` engine in `shared` that reuses `simulateTree` / `treeStatus` and computes the exact `nextUpdateDelayMillis` until the next visible integer `1%` increment (or stage/water/fertilizer/dew/midnight boundary), returning `null` when static (mature, dead, thirsty, or daily-capped without water).
- Propagate `LiveTreeGrowthAnchor` from `TreeStatus` through `HomeTreeCare`, `GardenTreeCare`, `TreeDetailRecord`, `TreeHeroState`, `TreeScreenState`, and `GardenDisplayTree`.
- Add lifecycle-aware Compose helpers (`rememberLiveTreeGrowth` for single-tree screens and `rememberLiveGardenGrowth` using **one single coroutine** for the entire Garden grid) driven by `LocalLifecycleOwner.current.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED)` so work stops immediately when off-screen/backgrounded and immediately catches up to current `%` on screen-on/resume.

**Tech Stack:** Kotlin Multiplatform (`shared`), Jetpack Compose + `lifecycle-runtime-compose` (`LocalLifecycleOwner`, `repeatOnLifecycle`), Koin.

## Global Constraints
- Zero background threads, zero DB polling, zero 60fps/1s spam when `%` is not changing.
- Minimum wake interval clamped to `1_000L ms`; mature/dead/thirsty trees schedule `0` wakeups (`nextUpdateDelayMillis == null`).
- Must cover **every** screen displaying plant growth `%`: Home (`TreeHero`), Plant Detail (`TreeHero` + `BioTreeScreen` Info tab), and Garden (`BioGardenScreen`).
- Must immediately update to current growth `%` when returning from screen-off / background (`ON_START`).

## Review Focus
1. **Screen-off -> screen-on jump:** Tree watered for 2 hours while screen is off; on `ON_START`, `projectLiveTreeGrowth` immediately computes the exact new `%` (and stage if crossed) on frame 0 of resume.
2. **Thirsty / Mature / Dead trees:** Must return `nextUpdateDelayMillis = null` so zero coroutines stay alive for static trees.
3. **Fertilizer + Sunlight Dew expiry mid-watch:** Rate changes at `fertilizerEndsAt` or any `boosterEndsAt`; `nextUpdateDelayMillis` caps at those timestamps so `%` velocity adjusts accurately without overshooting.
4. **Daily growth cap (`GROWTH_DAY_UNITS`):** Once `dayUnits >= GROWTH_DAY_UNITS`, growth pauses until local midnight (`treeMidnightAfter`); `projectLiveTreeGrowth` must not extrapolate past the daily cap.
5. **Clock set backward:** If `nowMillis < anchor.sampledAt`, `projectLiveTreeGrowth` returns the anchor's snapshot safely without negative progress.

---

### Task 1: Shared Pure-Kotlin Live Growth Projection Engine & Unit Tests

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/mamxanh/shared/model/TreeLifecycle.kt` (add `liveGrowth: LiveTreeGrowthAnchor? = null` to `TreeStatus`)
- Modify: `shared/src/commonMain/kotlin/com/mamxanh/shared/model/TreeSimulation.kt` (populate `liveGrowth` in `treeStatus(...)`)
- Create: `shared/src/commonMain/kotlin/com/mamxanh/shared/model/LiveGrowthProjection.kt` (`LiveTreeGrowthAnchor`, `LiveTreeGrowthDisplay`, `projectLiveTreeGrowth`, `earliestWakeDelayMillis`)
- Create: `shared/src/androidHostTest/kotlin/com/mamxanh/shared/model/LiveGrowthProjectionTest.kt`

- [x] **1.1:** Create `LiveGrowthProjection.kt` with `LiveTreeGrowthAnchor`, `LiveTreeGrowthDisplay`, `projectLiveTreeGrowth(anchor, nowMillis)`, and `earliestWakeDelayMillis(displays)`.
- [x] **1.2:** Add `val liveGrowth: LiveTreeGrowthAnchor? = null` to `TreeStatus` and populate it in `treeStatus(...)` in `TreeSimulation.kt`; also remove the `GROWTH_DAY_UNITS` daily growth-unit freeze in `TreeSimulation.kt` and `LiveGrowthProjection.kt` so stacked Sunlight Dews + Fertilizer + Growth Elixir never stall at 45%.
- [x] **1.3:** Write unit tests in `LiveGrowthProjectionTest.kt` and update `FertilizerGrowthSpeedTest.kt` (including 520 Sunlight Dews + Premium Fertilizer + Growth Elixir Stage 2 -> Stage 3 regression test).

---

### Task 2: Propagate `LiveTreeGrowthAnchor` Through Domain/Data & Wire Lifecycle-Aware Composables

**Files:**
- Modify: `home/domain/src/main/kotlin/com/mamxanh/app/feature/home/domain/model/HomeDashboard.kt`
- Modify: `home/data/src/main/java/com/mamxanh/app/feature/home/data/di/HomeDashboardDataModule.kt`
- Modify: `tree/domain/src/main/kotlin/com/mamxanh/app/feature/tree/domain/repository/TreeDetailRepository.kt`
- Modify: `tree/data/src/main/java/com/mamxanh/app/feature/tree/data/repository/TreeDetailRepositoryImpl.kt`
- Modify: `tree/src/main/java/com/mamxanh/app/feature/tree/presentation/ui/detail/component/TreeHeroState.kt`
- Modify: `tree/src/main/java/com/mamxanh/app/feature/tree/presentation/ui/detail/TreeScreenState.kt`
- Modify: `garden/domain/src/main/kotlin/com/mamxanh/app/feature/garden/domain/model/Garden.kt`
- Modify: `garden/data/src/main/java/com/mamxanh/app/feature/garden/data/di/GardenDataModule.kt`
- Modify: `garden/src/main/java/com/mamxanh/app/feature/garden/presentation/ui/garden/GardenState.kt`
- Create: `core-ui/src/main/java/com/mamxanh/app/core/components/design/LiveTreeGrowth.kt` (`rememberLiveTreeGrowth`, `rememberLiveGardenGrowth` using `LocalLifecycleOwner` + `repeatOnLifecycle(Lifecycle.State.STARTED)`)
- Modify: `app/src/main/java/com/mamxanh/app/presentation/bio/BioHomeTaskRoutes.kt`
- Modify: `app/src/main/java/com/mamxanh/app/presentation/bio/BioLiveTreeContent.kt`
- Modify: `tree/src/main/java/com/mamxanh/app/feature/tree/presentation/ui/detail/component/TreeHero.kt`
- Modify: `tree/src/main/java/com/mamxanh/app/feature/tree/presentation/ui/detail/BioTreeScreen.kt`
- Modify: `garden/src/main/java/com/mamxanh/app/feature/garden/presentation/ui/garden/BioGardenScreen.kt`

- [x] **2.1:** Create `LiveTreeGrowth.kt` in `core-ui` with `rememberLiveTreeGrowth` (single tree) and `rememberLiveGardenGrowth` (single shared coroutine for all Garden plots), both lifecycle-gated by `repeatOnLifecycle(Lifecycle.State.STARTED)`.
- [x] **2.2:** Propagate `liveGrowth: LiveTreeGrowthAnchor?` across Home, Tree Detail, and Garden models/mappers/routes.
- [x] **2.3:** Wire `rememberLiveTreeGrowth` into `TreeHero.kt` and `BioTreeScreen.kt` (Info tab `Growth: XX%`), and wire `rememberLiveGardenGrowth` into `BioGardenScreen.kt` (all plot cards: progress bar + `%` + stage label).

---

### Task 3: Verification, Build, Commit & GitHub Release

- [x] **3.1:** Run `.\gradlew.bat :shared:testAndroidHostTest :app:assembleDebug --no-daemon --console=plain` (`BUILD SUCCESSFUL`, 0 failures, `app-debug.apk` = `55.99 MB`) and verify `zipalign -c 4` and `apksigner verify`.
- [x] **3.2:** Commit and push to `origin y-tuong/quangtri`, publish GitHub Release with `app-debug.apk` + `habitree-fullaccess-save.htsave`, delete superseded release + tag (`REMAINING_COUNT=1`).
