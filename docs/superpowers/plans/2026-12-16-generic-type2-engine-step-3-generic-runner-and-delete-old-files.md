# Step 3: Generic `ModularSpriteRigRenderer.kt` Runner & Delete All 7 Per-Plant Files

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace `ModularSpriteRigRenderer.kt` with ONE 100% generic `rig_scene.json` scene-graph engine (zero `when (rigFormat)`, zero species names) and DELETE all 7 old per-plant `.kt` files (`BambooRigRenderer.kt`, `TideweaverRigRenderer.kt`, `CrucibleRigRenderer.kt`, `PhoenixOrchidRigDriver.kt`, `StarlightWillowRigDriver.kt`, `PitcherPlantRigDriver.kt`, `DewdropParasolRigDriver.kt`) plus obsolete per-plant JSON/manifest files.

## Checklist

- [x] **3.1:** Implement generic `GenericRigScene` parser + runtime + renderer in `ModularSpriteRigRenderer.kt`.
- [x] **3.2:** Delete all 7 per-plant `.kt` files in `core-ui/src/main/java/com/mamxanh/app/core/components/design/rigs/`.
- [x] **3.3:** Verify `rigs/` contains ONLY `NativeRigSupport.kt`, `ModularRigPrimitives.kt`, and `ModularSpriteRigRenderer.kt` with zero species names in code.
