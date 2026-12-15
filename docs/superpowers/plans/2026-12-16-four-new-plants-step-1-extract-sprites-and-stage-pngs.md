# Step 1: Extract Sprites, Specs, Manifests & Static Stage PNGs for 4 New Type 2 Plants

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Extract all embedded WebP sprites and JSON rig specs from the 4 new HTML rigs into `core-ui/src/main/assets/plant_rigs/{phoenix,willow,pitcher,parasol}/`, generate `rig_manifest.json` (`timeScale = 0.5`) for each, and render clean static stage PNGs into `core-ui/src/main/assets/plant_growth/{phoenix,willow,pitcher,parasol}/stage_1..N.png` using only the extracted original sprites.

## Files & Exact Changes

1. `E:\Workspace\scripts\extract_4_new_rigs.py`
   - Extract all WebP sprites + JSON metadata from:
     - `phoenix_orchid_12_stage_modular_sprite_rig.html` → `plant_rigs/phoenix/` (`12` stages)
     - `starlight_weeping_willow_9_stage_modular_sprite_rig.html` → `plant_rigs/willow/` (`9` stages)
     - `bog_pitcher_plant_6_stage_interactive_modular_sprite_rig.html` → `plant_rigs/pitcher/` (`6` stages)
     - `luminescent_dew_cap_mushroom_6_stage_modular_sprite_rig.html` → `plant_rigs/parasol/` (`6` stages)
   - Write `rig_manifest.json` (`rigFormat`, `canvasSize: 900.0`, `timeScale: 0.5`, `maxStepDt: 0.045`, `jsonFiles`).
   - Composite static transparent `stage_1.png..stage_N.png` into `core-ui/src/main/assets/plant_growth/{phoenix,willow,pitcher,parasol}/` for Shop, Garden, Encyclopedia, Inventory, and instant Type 2 placeholder.

## Checklist

- [x] **1.1:** Write and run `E:\Workspace\scripts\extract_4_new_rigs.py` to extract all WebP sprites + JSON specs + `rig_manifest.json` for `phoenix`, `willow`, `pitcher`, `parasol`. (Verified: `phoenix` 25 webps/12 PNGs, `willow` 59 webps/9 PNGs, `pitcher` 28 webps/6 PNGs, `parasol` 12 webps/6 PNGs.)
- [x] **1.2:** Verify all 4 `plant_rigs/<id>/sprites/*.webp`, `rig_manifest.json`, and `plant_growth/<id>/stage_1..N.png` files exist and are non-empty.
