# Step 2: Unified Data-Driven Type 1 / Type 2 Plant Renderers & Crucible 3s Glow / 2s Rest

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Unify Type 2 modular sprite-rig plants (`bamboo`, `tideweaver`, `crucible`) under ONE single data-driven renderer (`ModularSpriteRigCanvas` driven by `rig_manifest.json` + `SpeciesLifecycleProfile`), remove hardcoded species tables/switches from `MattedGrowthPlantArtwork.kt`, and implement Crucible's exact reduced-strength glow curve: 3.0s slow glow-and-fade followed by 2.0s faded rest.

## Files & Exact Changes

1. `core-ui/src/main/assets/plant_rigs/{bamboo,tideweaver,crucible}/rig_manifest.json` (new data files)
   - Declare `rigFormat` (`ink_stalk_rig`, `tidal_sanctuary_rig`, `solar_crucible_rig`), `canvasSize`, `timeScale` (`0.5`), `jsonFiles`, `glowDurationSec` (`3.0`), `glowGapSec` (`2.0`), and `glowStrength` (`0.52`).

2. `core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/ModularSpriteRigRenderer.kt` (new unified Type 2 renderer)
   - Define `internal interface ModularRigDriver` (`step(dt, windScale, stageProgress)`, `poke(cx, cy, dragX, stageProgress)`, `render(canvas, pack, stageProgress, windScale)`).
   - Define `internal data class ModularRigManifest(...)` parsed from `plant_rigs/<assetDir>/rig_manifest.json`.
   - Implement ONE unified `@Composable internal fun ModularSpriteRigCanvas(assetDir: String, stageProgress: Float, windScale: Float, interactive: Boolean, modifier: Modifier)` that loads the manifest + sprite pack, runs ONE shared `withFrameNanos` frame loop (scaled by `manifest.timeScale`), ONE shared tap/drag `pointerInput`, and ONE shared Skia `Canvas` transform, instantiating the driver from `manifest.rigFormat` (zero species-ID switching).

3. `core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/BambooRigRenderer.kt`, `TideweaverRigRenderer.kt`, `CrucibleRigRenderer.kt`
   - Remove the 3 separate `*RigCanvas` Composables; expose internal `ModularRigDriver` factory functions (`createInkStalkRigDriver`, `createTidalSanctuaryRigDriver`, `createSolarCrucibleRigDriver`).
   - In `CrucibleRigRenderer.kt`, implement `internal fun crucGlowEnvelope(realTimeSec: Float, glowDurationSec: Float = 3.0f, glowGapSec: Float = 2.0f): Float`:
     - `cycle = glowDurationSec + glowGapSec` (`5.0s`).
     - `local = realTimeSec % cycle`.
     - If `local >= glowDurationSec` → `0f` (2.0s completely faded rest).
     - Else → `val s = sin((local / glowDurationSec) * PI); s * s` (smooth 0 → 1 → 0 over 3.0s).
   - Apply `crucGlowEnvelope` with reduced glow strength (`manifest.glowStrength`, ~0.52x) to `drawCrucGlow` and `drawCrucSparkle` (synchronized across crystals so the 2.0s rest gap is genuinely calm and faded).

4. `core-ui/src/main/java/com/mamxanh/app/core/components/design/MattedGrowthPlantArtwork.kt`
   - Delete hardcoded `MATTED_STAGE_COUNTS`, `NATIVE_RIG_SPECIES`, and `when (species)` dispatch!
   - Read `profile = lifecycleProfileOrNull(species)` directly:
     - `stageCount = profile.stageCount`
     - `profile.renderType == PlantRenderType.MODULAR_SPRITE_RIG` → `ModularSpriteRigCanvas(assetDir = profile.rigAssetDir, ...)`
     - `profile.renderType == PlantRenderType.MATTED_LAYERS` → `MattedStageBitmapImage(...)`

## Checklist

- [x] **2.1:** Create `rig_manifest.json` for `bamboo`, `tideweaver`, and `crucible`.
- [x] **2.2:** Create unified `ModularSpriteRigRenderer.kt` (`ModularRigDriver`, `ModularRigManifest`, `ModularSpriteRigCanvas`).
- [x] **2.3:** Refactor `BambooRigRenderer.kt`, `TideweaverRigRenderer.kt`, and `CrucibleRigRenderer.kt` into `ModularRigDriver` implementations (deleting duplicate `*RigCanvas` composables) and implement Crucible's exact `3s slow glow & fade + 2s rest` reduced-strength envelope.
- [x] **2.4:** Remove hardcoded species maps/switches from `MattedGrowthPlantArtwork.kt` so Type 1 and Type 2 dispatch strictly from `SpeciesLifecycleProfile`.
