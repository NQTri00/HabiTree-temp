# Focus Timer Uniform 1000ms Cadence Fix Plan

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Eliminate the 5-second cadence hiccup (where `x5 → x4` ticks noticeably faster than 1000ms) by anchoring `FocusRuntimeViewModel` directly to the DB session's exact monotonic `deadlineElapsedMs` and scheduling each wakeup on the exact 1000ms boundary of that deadline.

**Architecture:** Expose `deadlineElapsedMs = tick + (target - storedSeconds) * 1000L` on `FocusSession` and `FocusActiveSession`. Because `PhaseOneEngine.timer("TICK")` advances `tick` by `delta * 1000L` and `seconds` by `delta`, `deadlineElapsedMs` is mathematically invariant across every 5-second persist refresh — eliminating phase-jump ticks completely.

**Tech Stack:** KMP Shared (`shared`), Tasks Domain/Data/Presentation (`tasks`), JUnit 4 unit tests, real-runtime `Small_Phone` cadence measurement.

---

### Task 1: Expose Invariant `deadlineElapsedMs` from Engine to Runtime ViewModel
**Files:**
- Modify: `shared/src/commonMain/kotlin/com/mamxanh/shared/model/Engagement.kt`
- Modify: `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/EngagementEngine.kt`
- Modify: `tasks/domain/src/main/kotlin/com/mamxanh/app/feature/tasks/domain/repository/FocusSnapshotRepository.kt`
- Modify: `tasks/data/src/main/java/com/mamxanh/app/feature/tasks/data/repository/FocusSessionRepositoryImpl.kt`

- [x] **1.1** Add `val deadlineElapsedMs: Long = 0L` to `FocusSession` (`Engagement.kt`) and `FocusActiveSession` (`FocusSnapshotRepository.kt`).
- [x] **1.2** In `EngagementEngine.snapshot()`, compute `deadlineElapsedMs = if (state == "RUNNING" && tick > 0L) tick + (target - storedSeconds).coerceAtLeast(0L) * 1_000L else 0L` and pass it into `FocusSession`.
- [x] **1.3** In `FocusSessionRepositoryImpl.load()`, pass `session.deadlineElapsedMs` into `FocusActiveSession`.

### Task 2: Anchor `FocusRuntimeViewModel` Loop to Exact `deadlineElapsedMs` Boundary
**Files:**
- Modify: `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/timer/FocusRuntimeViewModel.kt`

- [x] **2.1** Replace `anchorElapsedMs` / `anchorRemainingById` with `deadlineById: Map<String, Long>` populated from `item.deadlineElapsedMs`.
- [x] **2.2** Extract pure helpers `remainingSecondsUntil(deadlineElapsedMs: Long, nowElapsedMs: Long): Int` and `nextBoundaryDelayMs(deadlineElapsedMs: Long, nowElapsedMs: Long): Long` so the wakeup loop sleeps directly to the exact next 1-second boundary of `deadlineElapsedMs`, and `persistTick()` only fires every `PERSIST_EVERY_SECONDS = 5` actual decrements with zero phase shift on refresh.

### Task 3: Unit Tests + Real-Runtime `Small_Phone` Cadence Verification + Compact APK Release
**Files:**
- Create: `app/src/test/java/com/mamxanh/app/di/FocusTimerCadenceTest.kt`

- [x] **3.1** Add unit tests in `FocusTimerCadenceTest.kt` proving `remainingSecondsUntil` and `nextBoundaryDelayMs` produce uniform 1000ms transitions across a 10-second run including the 5-second persist boundary with invariant `deadlineElapsedMs`.
- [x] **3.2** Run `:shared:testAndroidHostTest :app:testDebugUnitTest --no-daemon` and verify exit code 0.
- [x] **3.3** Delete stale APKs, build compact `app-debug.apk` and `app-fullAccess.apk`, verify `zipalign -c 4` and `apksigner verify`.
- [x] **3.4** Boot `Small_Phone`, install `app-debug.apk`, measure consecutive live timer transition intervals across 10 seconds (specifically including `x6 → x5 → x4 → x3`) and verify every single interval is ~1.0s (no fast `x5 → x4` jump) and `CRASH=False`; stop emulator cleanly.
- [ ] **3.5** Commit, push on `y-tuong/quangtri`, publish fresh GitHub release with both APKs, delete superseded release `android-guide-timer-7de74012` + tag, confirm `REMAINING_COUNT=1`.
