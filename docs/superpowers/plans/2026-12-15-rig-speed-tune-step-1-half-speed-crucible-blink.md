# Step 1: Halve Legendary Rig Speed & Tune Crucible Blink to 1 Blink / 3s

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Cut animation speed in half (`0.5x`) across all 3 native Kotlin Legendary rigs (`BambooRigRenderer.kt`, `TideweaverRigRenderer.kt`, `CrucibleRigRenderer.kt`) and tune Crucible's sparkle/glow/flicker blink cadence so it blinks gently at 1 blink per 3.0 real seconds.

## Files & Exact Changes

1. `core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/BambooRigRenderer.kt`
   - Add `private const val BAMBOO_TIME_SCALE = 0.5f`.
   - Store `var lastStepDt = 0.008f` on `BambooSimulation`, updated in `step(dt, windScale)`.
   - Scale `dt` by `BAMBOO_TIME_SCALE` in `BambooRigCanvas`'s `LaunchedEffect` frame loop.
   - Pass `sim.lastStepDt` instead of hardcoded `0.016f` to `drawBambooDripsAndGold(...)` so drips, falling drops, and ripples also run at exact `0.5x` speed.

2. `core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/TideweaverRigRenderer.kt`
   - Add `private const val TIDE_TIME_SCALE = 0.5f`.
   - Scale `dt` by `TIDE_TIME_SCALE` in `TideweaverRigCanvas`'s `LaunchedEffect` frame loop.

3. `core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/CrucibleRigRenderer.kt`
   - Add `private const val CRUC_TIME_SCALE = 0.5f` and `private const val CRUC_BLINK_PERIOD_REAL_SEC = 3.0f`.
   - Scale `dt` by `CRUC_TIME_SCALE` in `CrucibleRigCanvas`'s `LaunchedEffect` frame loop.
   - Tune `drawCrucSparkle` so sparkles occur at 1 blink per 3.0 real seconds across the rig (staggered 12s per-crystal cycle = 1 crystal blink every 3.0 real seconds; single crystal stages blink once per 3.0 real seconds).
   - Calm `drawCrucGlow` pulse to 1 gentle breath per 3.0 real seconds (`0.88f + 0.12f * sin(realT * 2*PI / 3.0f + ...)`).
   - Calm `drawCrucFlameLick` flicker and `renderCrucParticles` mote twinkle so nothing flickers rapidly.

## Checklist

- [x] **1.1:** Update `BambooRigRenderer.kt` with `BAMBOO_TIME_SCALE = 0.5f` and `sim.lastStepDt`.
- [x] **1.2:** Update `TideweaverRigRenderer.kt` with `TIDE_TIME_SCALE = 0.5f`.
- [x] **1.3:** Update `CrucibleRigRenderer.kt` with `CRUC_TIME_SCALE = 0.5f` and 1-blink-per-3s sparkle/glow/flicker tuning.
- [x] **1.4:** Verify via source diff that all 3 rigs scale `dt` cleanly by `0.5f` and Crucible blink period equals `3.0f` real seconds.
