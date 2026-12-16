# Step 1: Fix Focus/Task Timer Rollback, Screen-Off Glitch & Screen-Change Glitch

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Eliminate timer time-reset on pause/resume, time jumping up/down after screen off/on, and glitches on screen change by removing the 2-second `delta` clamp, advancing `tick` by exact whole seconds (`delta * 1000L`), flushing elapsed seconds on `PAUSE`, and computing live display remaining seconds deterministically from `SystemClock.elapsedRealtime()` without double-counting or stale DB overwrite.

## Root Cause
- `EngagementEngine.kt:365` and `PhaseOneEngine.kt:543` clamped `((clock.elapsed() - tick) / 1000)` to `.coerceIn(0, 2)`, while `FocusRuntimeViewModel` persisted every 5 seconds (`PERSIST_EVERY_SECONDS = 5`) or after arbitrary screen-off durations. Every persist, pause, or screen-on reload threw away all seconds beyond 2s and snapped the timer backward.
- `PhaseOneEngine.kt:513` (`PAUSE`) zeroed `tick` without flushing accrued seconds first.

## Files & Exact Changes
1. `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/PhaseOneEngine.kt`
   - On `PAUSE`: flush any accrued whole seconds (`((clock.elapsed() - tick) / 1000).coerceAtLeast(0)`) up to `required` before setting `running=0, tick=0`.
   - On `TICK`: remove `.coerceIn(0, 2)` clamp; compute `delta = ((clock.elapsed() - session.long(3)) / 1000L).coerceIn(0L, remaining)`, advance `tick` by `session.long(3) + delta * 1000L` so sub-second remainders are preserved.
2. `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/EngagementEngine.kt`
   - Line 365 (free focus session): remove `.coerceIn(0, 2)` clamp; compute `delta = ((clock.elapsed() - r.long(6)) / 1000L).coerceIn(0L, (r.long(3) - seconds).coerceAtLeast(0L))`, advance `tick` by `r.long(6) + delta * 1000L` while `RUNNING`.
3. `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/timer/FocusRuntimeViewModel.kt`
   - Track anchor `(snapshotElapsedMs, baseRemaining)` per running session when loaded from DB; compute display `remainingSeconds = (baseRemaining - ((now - snapshotElapsedMs) / 1000)).coerceAtLeast(0)` cleanly every 1s tick using `elapsedRealtime()` with zero drift and zero stale overwrite on periodic persist.
   - Persist every 5s WITHOUT overwriting the in-memory countdown unless the session completed/paused or a `foreground(true)` / explicit refresh occurred.
4. Add unit test in `app/src/test/java/com/mamxanh/app/PlantDataDrivenThemeAndGlowTest.kt` (or dedicated `FocusTimerAccuracyTest.kt`) proving pause after 10s keeps all 10s (no 2s clamp), resume continues from exact remaining second, and screen-off for 45s advances by exact 45s.

## Checklist
- [x] **1.1:** Fix `PhaseOneEngine.kt` (`PAUSE` flush + remove 2s clamp + preserve sub-second `tick`).
- [x] **1.2:** Fix `EngagementEngine.kt` (remove 2s clamp + preserve sub-second `tick`).
- [x] **1.3:** Fix `FocusRuntimeViewModel.kt` (monotonic `elapsedRealtime` anchor countdown with zero rollback/jitter).
- [x] **1.4:** Add unit test verifying pause/resume and long screen-off elapsed accuracy.
