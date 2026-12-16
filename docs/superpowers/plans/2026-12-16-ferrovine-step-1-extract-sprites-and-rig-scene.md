# Step 1: Extract Ferro-Vine Sprites, Growth PNGs & Generate `rig_scene.json`

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Extract all pixel assets directly from `E:\Workspace\plant-growth-layers\cosmic_iridescent_vine_9_stage_native_soil_integrated_rig.html` into `core-ui/src/main/assets/plant_rigs/ferrovine/` and `core-ui/src/main/assets/plant_growth/ferrovine/`, and author the 100% data-driven `rig_scene.json`.

## Checklist

- [x] **1.1:** Write and run `E:\Workspace\scripts\extract_ferrovine_rig.py` to decode all embedded images from `cosmic_iridescent_vine_9_stage_native_soil_integrated_rig.html`:
  - Save `stage_1.webp` .. `stage_9.webp` to `core-ui/src/main/assets/plant_rigs/ferrovine/sprites/`
  - Save `conduit_1.webp` .. `conduit_9.webp` (for all stages where `hasConduit == true`) to `core-ui/src/main/assets/plant_rigs/ferrovine/sprites/`
  - Save `pearl_0.webp` .. `pearl_3.webp` to `core-ui/src/main/assets/plant_rigs/ferrovine/sprites/`
  - Composite each stage onto its exact 900x900 framing (`px0, py0, pw, ph`), downscale cleanly to 512x512 transparent PNG, and save `core-ui/src/main/assets/plant_growth/ferrovine/stage_1.png` .. `stage_9.png`.
  - Generate `core-ui/src/main/assets/plant_rigs/ferrovine/rig_scene.json` with exact `STAGES` geometry, `rootFrac`, `crownFrac`, `sway`, `fx`, `orbit`, `auras`, `conduitSprite`, spring `sway` (`k=16.0, d=3.8, clampMin=-0.22, clampMax=0.22`), breeze wind (`baseAmp=0.034*0.55`, `harmAmp=0.014*0.55`), and `rising_dual_motes` particle system.
- [x] **1.2:** Visually inspect `core-ui/src/main/assets/plant_growth/ferrovine/stage_1.png` and `stage_9.png` via `read_file` confirming clean transparent background and crisp framing.
