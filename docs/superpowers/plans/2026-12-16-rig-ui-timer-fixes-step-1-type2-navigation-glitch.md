# Step 1: Fix Type 2 Plant Navigation Glitch (Resize / Shift / Blip)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Eliminate the sudden size reduction (`bamboo`, `tideweaver`), sudden vertical jump (`willow`, `pitcher`, `parasol`), and foreign-image blip (`crucible`) when navigating between Type 2 plants in Garden / Plant Detail after a quiet time.

**Root Cause (Verified):**
1. `NativeRigSupport.kt:24` caps `rigPackCache` at `4` entries while there are `7` Type 2 species (`bamboo`, `tideweaver`, `crucible`, `phoenix`, `willow`, `pitcher`, `parasol`). Navigating across >4 Type 2 plants evicts earlier packs.
2. When returning to an evicted Type 2 plant, `ModularSpriteRigCanvas` shows `placeholder = { MattedStageBitmapImage(species, stageIndex) }` (the static `plant_growth/<sp>/stage_<n>.png` whose framing/scale/ground height differs from the live 900x900/800x800 rig canvas) for ~150-300ms until `loadRigSpritePack()` finishes, then pops instantaneously to the live rig.
3. On frame 0 of a newly created `GenericRigRuntime`, `runtime.step(...)` has not run yet before the first `Canvas` draw.

## Exact Changes

- [x] **1.1 (`core-ui/.../rigs/NativeRigSupport.kt`):**
  - Increase `rigPackCache` capacity from `4` to `12` so all 7 Type 2 sprite packs remain resident in memory with zero eviction while browsing plants.
- [x] **1.2 (`core-ui/.../MattedGrowthPlantArtwork.kt`):**
  - Remove the mismatched static `MattedStageBitmapImage` placeholder on `ModularSpriteRigCanvas` (use the default transparent `Box(modifier)` placeholder so the user never sees a mismatched scale/offset PNG pop into the live rig on cold load).
- [x] **1.3 (`core-ui/.../rigs/ModularSpriteRigRenderer.kt`):**
  - Synchronously initialize `runtime.step(0f, windScale, stageProgress)` inside `remember(pack)` (or before the first draw) so frame 0 renders at the exact steady-state pose with zero initial jump.

## Verification

- [x] **1.4:** Verify in source that `rigPackCache` capacity is `12`, `ModularSpriteRigCanvas` no longer flashes `MattedStageBitmapImage`, and `GenericRigRuntime` is stepped on init.
- [x] **1.5:** Verify live on `Small_Phone` emulator (Step 4) by navigating across all 7 Type 2 plants in Garden -> Plant Detail and confirming zero resize/shift/blip glitches and `CRASH= False`.
