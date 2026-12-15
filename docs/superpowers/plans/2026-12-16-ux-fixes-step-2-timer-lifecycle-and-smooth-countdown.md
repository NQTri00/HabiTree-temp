# Step 2: Focus/Task Timer Screen-Off Survival, Auto-Pause on Leave & Smooth 1s Countdown

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Keep running timers alive when the phone screen is turned off (`PowerManager.isInteractive == false`), automatically pause when navigating to another screen inside the app, switching to another app, or closing the app (`isInteractive == true` on `ON_STOP` / `onDestroy`), and eliminate countdown stutter/multi-second jumps by pacing ticks on `SystemClock.elapsedRealtime()` with instant in-memory 1s UI updates and batched DB writes.

## Files & Exact Changes

1. `app/src/main/java/com/mamxanh/app/presentation/ui/MamXanhApp.kt`
   - In the `LifecycleEventObserver`, on `ON_STOP`, check `PowerManager.isInteractive`.
   - Only call `foreground(false)` (auto-pause) when `isInteractive == true` (user switched apps / pressed Home / closed app), NOT when the screen simply turned off while the app remained foreground!
   - Keep `onDispose` calling `foreground(false)` when the app/Activity is destroyed.

2. `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/timer/FocusRuntimeViewModel.kt`
   - Replace naive `delay(1_000)` + per-second blocking SQLite write/reload with drift-free `SystemClock.elapsedRealtime()` 1,000ms cadence:
     - Each exact 1,000ms: immediately update in-memory `snapshot.value` (`activeSeconds + 1`) so the UI counts down smoothly 1s at a time with zero lag or jumps.
     - Persist to SQLite via `commands.tick(id)` every 5 seconds (or immediately upon reaching `targetSeconds`, pausing, or ending), without blocking the UI ticker loop.
   - Add `fun pauseIfRunning()` called on `foreground(false)` so switching apps or closing pauses immediately.

3. `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/timer/TaskTimerViewModel.kt`
   - Pace timer ticks on `SystemClock.elapsedRealtime()` exact 1,000ms boundaries without drift.

## Checklist

- [x] **2.1:** Update `MamXanhApp.kt` lifecycle observer to distinguish screen-off (`!powerManager.isInteractive`) from leaving/closing the app (`powerManager.isInteractive`).
- [x] **2.2:** Refactor `FocusRuntimeViewModel.kt` to use drift-free `elapsedRealtime()` 1s UI ticking + background DB checkpointing + immediate auto-pause on app leave.
- [x] **2.3:** Update `TaskTimerViewModel.kt` to use drift-free `elapsedRealtime()` pacing.
