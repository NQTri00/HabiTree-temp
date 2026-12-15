# Step 2: Compile All 7 Type 2 Plants into Unified Generic `rig_scene.json`

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Write and run `E:\Workspace\scripts\compile_generic_rig_scenes.py` to compile all 7 Type 2 plants (`bamboo`, `tideweaver`, `crucible`, `phoenix`, `willow`, `pitcher`, `parasol`) from their existing extracted JSON specs into one unified, plant-agnostic `rig_scene.json` schema in `core-ui/src/main/assets/plant_rigs/<id>/rig_scene.json`, preserving 100% of every stage, sprite, anchor, spring, bend zone, attachment, glow, particle, drip, star, ring, and ripple.

## Checklist

- [x] **2.1:** Write `E:\Workspace\scripts\compile_generic_rig_scenes.py` emitting normalized `rig_scene.json` for all 7 plants.
- [x] **2.2:** Run the compiler and verify all 7 `rig_scene.json` files exist, parse cleanly, and reference only valid extracted WebP sprite keys.
