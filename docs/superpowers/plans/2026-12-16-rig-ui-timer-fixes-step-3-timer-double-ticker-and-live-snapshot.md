# Step 3: Fix Task Timer Backward Reset & Up/Down Glitch (Double-Ticker + Stale Snapshot)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Completely eliminate (1) timer resetting backward by several seconds after pausing and resuming, (2) timer glitching up and down when turning the screen off/on, and (3) timer glitching up and down when switching screens or during normal countdown.

**Root Cause (Verified across 4 layers):**
1. **Double-ticker collision (`TaskTimerViewModel.kt`):** `TaskTimerViewModel` ticks (`repository.timer(taskId, "TICK")`) and pauses EVERY running `sessions` row every 1s — **including** task timers owned by active `focus_sessions`. Each 1s tick updates `sessions.seconds` (NOT `focus_sessions.seconds`) and emits `storage.changes`, which triggers `FocusRuntimeViewModel.refresh()` to reload the STALE `focus_sessions.seconds` (only persisted every 5s), snapping the UI timer backward every second!
2. **Stale `focus_sessions` snapshot (`EngagementEngine.kt:800`):** `EngagementEngine.snapshot()` reads `SELECT id,task_id,title,date,target,seconds,state FROM focus_sessions` without adding live elapsed seconds `(clock.elapsed() - tick) / 1000L` for `RUNNING` sessions. Any `refresh()` between 5s persists returns a stale `remaining` up to 5s too high.
3. **Unsynced `focus_sessions.tick` for task-linked sessions (`EngagementEngine.kt:359-363`):** On `TICK`/`PAUSE` for `taskId != 0L`, `nextTick` used `clock.elapsed()` instead of the updated `sessions.tick`, losing sub-second alignment.
4. **Pause/Resume & Screen-Off/On anchor races (`FocusRuntimeViewModel.kt`):** Re-anchoring to stale DB reads or racing `refresh()` against `persistTick()`.

## Exact Changes

- [x] **3.1 (`shared/.../EngagementEngine.kt`):**
  - In `snapshot()` (line 800), query `tick` alongside `seconds, state` (`SELECT id,task_id,title,date,target,seconds,state,tick FROM focus_sessions ...`).
  - For `state == "RUNNING"`, compute `liveSeconds` by adding `((clock.elapsed() - tick) / 1000L).coerceAtLeast(0L)` (or for `taskId != 0L`, taking `maxOf` against the linked running `sessions` row's live seconds) clamped to `target`, so `FocusSession.remaining` is ALWAYS exact to the current second on every read.
  - In `control()`, for `taskId != 0L`, keep `nextTick` synchronized with `sessions.tick` when `state == "RUNNING"`.
- [x] **3.2 (`tasks/.../TaskTimerViewModel.kt` & `TasksPresentationModule.kt`):**
  - Inject `FocusSessionRepository` into `TaskTimerViewModel` and filter out any `sessions` row whose `taskId` belongs to an active focus session (`focusRepository.activeSessions()` / `FocusSnapshotRepository.load().active`), so `TaskTimerViewModel` NEVER ticks or pauses Focus-owned task timers.
- [x] **3.3 (`tasks/.../FocusRuntimeViewModel.kt`):**
  - On `foreground(true)` when already `active`, flush `persistTick(forceRefresh = true)` cleanly without fighting a double ticker.
  - Guard `publishLoadedSnapshot` so live `remainingSeconds` is always anchored cleanly from the live DB snapshot.
- [x] **3.4 (`app/src/test/.../PlantDataDrivenThemeAndGlowTest.kt` or dedicated timer unit test):**
  - Add deterministic unit tests proving:
    1. Live `engagementSnapshot().focus` advances second-by-second while `RUNNING` even without calling `TICK` (zero backward jump on mid-run `refresh()`).
    2. Pausing for 10 seconds and resuming preserves the exact remaining seconds (zero backward reset).
    3. Screen-off for 15 seconds while `RUNNING` followed by `TICK`/snapshot advances by the exact 15 seconds (no 2s cap, no up/down glitch).

## Verification

- [x] **3.5:** Run `:shared:testAndroidHostTest` and `:app:testDebugUnitTest` and verify all new timer regression tests pass.
