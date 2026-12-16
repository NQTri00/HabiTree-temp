# Step 2: Fix Crucible Slow Glow-Fade Visibility (3s Glow + 2s Rest)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Restore clearly visible, smooth slow glow-up and slow fade-out on Aether-Forge Crucible (`crucible`) over a 3.0s window followed by a 2.0s completely faded rest gap, visible on both the light pastel card backdrop and dark volcanic bark.

## Root Cause
- In `compile_generic_rig_scenes.py`, Crucible's `radial_glow` nodes used `additive: true` (`PorterDuff.Mode.ADD`) with low `glowStrength = 0.52` and `baseLevel = 0.28`. On a bright light-cream card (`#F5E7D9`), additive blending clips softly to near-white and the `0.145..0.30` alpha swing was barely perceptible.

## Files & Exact Changes

1. `E:\Workspace\scripts\compile_generic_rig_scenes.py` (`compile_crucible`)
   - Set `glow.strength = 0.85`, `glow.durationSec = 3.0`, `glow.gapSec = 2.0`.
   - Set `radial_glow` envelope parameters to `baseLevel = 0.0`, `ampLevel = 1.0` so the 2.0s rest gap is completely faded and the 3.0s glow window smoothly rises from `0` to peak radiance at `1.5s` and fades back to `0` at `3.0s`.
   - Use rich warm golden-amber normal-blended (`additive: false`) radial glow stops so the radiance is unmistakable against both light cards and dark trunk/obsidian, and pulse `solar_rays` on the same `envelope` curve so the rays softly glow and fade in sync.
2. `core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/ModularSpriteRigRenderer.kt`
   - Allow `solar_rays` to honor optional `glowMode == "envelope"` via `evalGlowPulse(...)`.
3. Re-run `E:\Workspace\scripts\compile_generic_rig_scenes.py` to regenerate `core-ui/src/main/assets/plant_rigs/crucible/rig_scene.json`.

## Checklist

- [x] **2.1:** Update `compile_generic_rig_scenes.py` and `ModularSpriteRigRenderer.kt` for visible 3.0s glow-fade + 2.0s rest on Crucible.
- [x] **2.2:** Recompile `crucible/rig_scene.json` and confirm zero missing sprite references.
