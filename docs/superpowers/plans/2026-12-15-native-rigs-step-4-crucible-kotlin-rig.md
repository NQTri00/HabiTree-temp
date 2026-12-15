# Step 4: Native Kotlin/Compose `CrucibleRigRenderer.kt` & Wire All 3 into `MattedGrowthPlantArtwork.kt`

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replicate 100% of `volcanic_solar_tree_12_stage_modular_sprite_rig.html` in native Kotlin/Compose Canvas (`core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/CrucibleRigRenderer.kt`) using the 43 extracted WebP sprites, and replace `HtmlPlantRigArtwork` (`WebView`) in `MattedGrowthPlantArtwork.kt` with `NativeModularPlantRig`.

## Checklist

- [x] **4.1:** Read the complete JS rendering, physics, solar glow, rays, orbital rings, sparkles, flame licks, rising smoke plumes, floating crystals, and ember/mote particles of `volcanic_solar_tree_12_stage_modular_sprite_rig.html`.
- [x] **4.2:** Implemented `CrucibleRigRenderer.kt` with all 12 stages (smooth float morphing), 3-zone trunk bend + crown transform, 7 independent spring bushes, 4 pendulum vines, 4 floating crystals, radiant lava/crystal/solar glow, rotating solar rays, back/front 3D orbital solar rings, facet sparkles, flame licks, rising smoke plumes, rising embers & golden motes, and tap/swipe thermal burst poke.
- [x] **4.3:** Replaced `HtmlPlantRigArtwork` (`WebView`) in `MattedGrowthPlantArtwork.kt` with `NativeModularPlantRig` dispatching to `BambooRigCanvas`, `TideweaverRigCanvas`, and `CrucibleRigCanvas` (zero `WebView` usage!).
