# Step 1: Extract 48 Transparent Stage PNGs & Embeddable HTML Rigs

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Render all 12 transparent stage PNGs (`stage_1.png` .. `stage_12.png`, 384×384, soil baseline aligned at `y=357/384`) from each of the 4 complete HTML rigs in `E:\Workspace\plant-growth-layers` using headless Chromium, and package clean `?embed=1` transparent-canvas HTML rigs into `core-ui/src/main/assets/plant_rigs/` without recreating any pixels.

**Architecture:** Use a Python Playwright script (`E:\Workspace\scripts\export_legendary_rigs.py`) that loads each real HTML file in Chromium with WebGL enabled, extracts the raw `<canvas>` RGBA PNG at all 12 stages (normalizing soil baseline to match existing plants), writes `stage_1..12.png` to both `E:\Workspace\mamxanh-redesign\assets\plant_growth\<id>\` and `E:\Workspace\thuc-tap-sinh\core-ui\src\main\assets\plant_growth\<id>\`, generates a clean `?embed=1` transparent-only rig HTML in `core-ui/src/main/assets/plant_rigs/<id>.html` with `window.__habitreeSetState(stage1to12, windScale)` + `window.__habitreePoke()`, and captures multi-frame contact sheets + animation pixel-diff heatmaps for visual inspection.

**Species Mapping:**
- `bamboo` ← `ink_brush_bamboo_12_stage_interactive_modular_rig.html` (**Gilded Ink-Brush Bamboo**)
- `ferrovine` ← `bio_mech_crystal_lotus_interactive_modular_sprite_rig.html` (**Biomechanical Ferro-Vine**)
- `tideweaver` ← `oceanic_tide_tree_12_stage_modular_sprite_rig.html` (**Leviathan Tide-Weaver**)
- `crucible` ← `volcanic_solar_tree_12_stage_modular_sprite_rig.html` (**Aether-Forge Crucible**)

## Checklist

- [x] **1.1:** Write `E:\Workspace\scripts\export_legendary_rigs.mjs` and `E:\Workspace\scripts\normalize_legendary_pngs.py` to:
  - Render all 12 stages of each HTML rig via Playwright (`canvas.toDataURL('image/png')`), trim/frame into 384×384 transparent PNGs with consistent horizontal soil alignment (`bottom_y = 357`, `93.0%`).
  - Save 48 PNGs into `E:\Workspace\mamxanh-redesign\assets\plant_growth\{bamboo,ferrovine,tideweaver,crucible}\stage_{1..12}.png` and `E:\Workspace\thuc-tap-sinh\core-ui\src\main\assets\plant_growth\{bamboo,ferrovine,tideweaver,crucible}\stage_{1..12}.png`.
  - Generate `core-ui/src/main/assets/plant_rigs/{bamboo,ferrovine,tideweaver,crucible}.html` with `?embed=1` transparent full-viewport canvas mode and `window.__habitreeSetState(stage1to12, windScale)` / `window.__habitreePoke()` bridge.
  - Capture a 12-stage contact sheet + multi-frame (`t=0`, `t=1.2s`, `t=2.4s`) animation diff check for all 4 rigs into `E:\Workspace\habitree-architecture-evidence\legendary-rigs-qa\`.
- [x] **1.2:** Run `export_legendary_rigs.mjs` + `normalize_legendary_pngs.py` and verify all 48 PNGs + 4 embeddable HTML rigs are generated with non-zero alpha and zero white background fringe.
- [x] **1.3:** Visually inspect the contact sheets and multi-frame animation renders for all 4 plants using `read_file` to verify transparent edges, soil baseline alignment, and live motion.
