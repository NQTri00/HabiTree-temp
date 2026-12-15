# Step 1: Generic Type 2 Rig Primitives & Scene Schema

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build `ModularRigPrimitives.kt` containing all reusable, plant-agnostic Skia Canvas & physics primitives needed to render any Type 2 modular sprite rig with 100% fidelity and zero plant-specific code.

## Files & Exact Changes

1. `core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/ModularRigPrimitives.kt`
   - Generic `crucGlowEnvelope(realTimeSec, glowDurationSec, glowGapSec)` (kept public for unit tests) + generic `evalGlowEnvelope(realT, mode, durationSec, gapSec, freq, phase)`.
   - Generic `GenericSpring(k, d, clampMin, clampMax, phase, windMul, parentCoupling)` and `sampleHarmonicWind(t, windScale, harmonics)`.
   - Generic `draw3ZoneBentSprite(...)` + `eval3ZonePoint(...)` (static Zone 1 root, N-slice flexible Zone 2 bend, rigid Zone 3 crown + crown transform).
   - Generic `drawWaveStripSprite(...)` (pinned-top weeping curtains, flowing halo ribbons, rising smoke plumes, calligraphy smoke waves).
   - Generic FX primitives: `drawRadialAura`, `drawFourPointStar`, `drawOrbitalRing3D`, `drawSolarRays`, `drawFlameLick`, `drawTeardropOrDew`, `drawRippleOval`, `drawFloatingParticles`.

## Checklist

- [x] **1.1:** Create `ModularRigPrimitives.kt` with all generic physics, 3-zone bend, strip-wave, and FX primitives.
- [x] **1.2:** Verify zero plant names or species IDs appear anywhere in `ModularRigPrimitives.kt`.
