# Step 2: Extend Generic `ModularSpriteRigRenderer` with 3-Zone Bend, Conduit Pulse & Orbit Ring Primitives

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add 100% plant-agnostic, data-driven node & particle primitives to `ModularSpriteRigRenderer.kt` so `ferrovine` (and any future 3-zone bend / conduit / orbit-ring species) renders faithfully to the HTML with zero per-species Kotlin code.

## Exact Changes

- [x] **2.1 (`core-ui/.../rigs/ModularSpriteRigRenderer.kt`):**
  - Add generic `bendPos(yWorld, rootY, crownY, theta)` helper returning `(dx, ang)`.
  - Add generic node kind `"three_zone_bend"`:
    - Static root slice (`y >= rootY`, zero soil sway).
    - 16 parabolic flex slices (`crownY .. rootY`) translated by `bendPos.dx` and rotated by `bendPos.ang`.
    - Rigid crown slice (`y < crownY`) translated/rotated at `bendPos(crownY)`.
    - Optional `"conduitSprite"` overlay: renders masked cyan bioluminescent hum + 1–2 rising linear-gradient energy waves into a reusable offscreen `Bitmap`/`Canvas` buffer, then draws it through the exact same 3-zone bend deformation with additive/screen highlight.
  - Add generic node kind `"orbit_ring_sprites"`:
    - Draws back (`front=false`) or front (`front=true`) tilted elliptical energy ring (`cx = moundCx + b.dx`, `cy = py0 + ph * orbitYFrac`, `tilt = baseTilt + b.ang * tiltGain`, `rx = pw * rxFrac`, `ry = pw * ryFrac`) and `count` depth-scaled orbiting sprites (`spriteKeys`).
  - Add generic node kind `"bend_radial_glow"`:
    - Draws soft pulsing radial gradient glow anchored at `(px0 + pw * anx + b.dx, py0 + ph * any)` moving smoothly with `bendPos`.
  - Add generic particle kind `"rising_dual_motes"`:
    - Renders 34 rising ambient dual-palette radial motes (cyan + gold) scaling active count and height with stage `fxScale`.
- [x] **2.2:** Verify zero per-species branches or hardcoded species names were added to `ModularSpriteRigRenderer.kt`.
