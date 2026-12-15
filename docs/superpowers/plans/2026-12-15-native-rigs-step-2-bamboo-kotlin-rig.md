# Step 2: Native Kotlin/Compose `BambooRigRenderer.kt` (Gilded Ink-Brush Bamboo)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replicate 100% of `ink_brush_bamboo_12_stage_interactive_modular_rig.html` in native Kotlin/Compose Canvas (`core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/BambooRigRenderer.kt`) using the 28 extracted WebP sprites and `rig_spec.json` + `anchors.json`.

## Checklist

- [x] **2.1:** Read the complete JS rendering, physics, smoke, drip, and gold-fleck implementation of `ink_brush_bamboo_12_stage_interactive_modular_rig.html`.
- [x] **2.2:** Created shared `NativeRigSupport.kt` (`core-ui/.../design/rigs/NativeRigSupport.kt`) for async cached WebP sprite loading and drawing helpers.
- [x] **2.3:** Implemented `BambooRigRenderer.kt` with all 12 stages (smooth float crossfade/emerge), 3-zone flexible stalk bend, wind model, tap/swipe poke, flowing calligraphy ink-smoke (back + front), falling ink teardrops, base ink ripples, and floating gold flecks.
