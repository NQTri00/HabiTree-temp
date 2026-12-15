# Step 2: 100% Full-Fidelity HTML Rigs (All Effects, Motion & Continuous Growth/Wind Sliders)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ensure `bamboo` (Gilded Ink-Brush Bamboo), `tideweaver` (Leviathan Tide-Weaver), and `crucible` (Aether-Forge Crucible) render 100% of their original HTML effects, WebGL1 shaders, particles, smoke/mist, caustics/glows, spring/bend motion, and tap/swipe poke mechanics on BOTH Web and Android, driven smoothly by ONLY Growth (continuous `1.00..12.00`) and Wind (`0.0x..2.5x`) sliders.

**Root Causes Fixed:**
1. Android `HtmlPlantRigArtwork` previously hid `WebView` at `alpha(0f)` waiting for `window.load` → `HabiTreeRig.onReady()`, which stalled Chromium `requestAnimationFrame` / raced with `load`, leaving the static PNG forever. Fix: attach `WebViewClient` (`onPageFinished` sync + immediate ready), remove `alpha(0f)` stall (keep WebView visible at `alpha = 1f` on top of instant PNG underlay until `rigReady`, then remove underlay), check `document.readyState === 'complete'` immediately in bridge, enable `touch-action: none` on the rig canvas for swipe/tap poke, and keep `fxToggle = true` / `fxSlider = 100%` active at all times.
2. `TreeHero.kt` previously used a discrete `Int` growth slider (`1..12`), preventing smooth continuous growth morphing. Fix: upgrade `reviewStage` in `TreeHero.kt` to continuous `Float` (`1f..maxReviewStage.toFloat()`) and pass `stageProgress: Float?` to `MattedGrowthPlantArtwork` so the HTML rigs morph smoothly across all 12 stages while exposing ONLY Growth and Wind sliders.
3. Web (`E:\Workspace\mamxanh-redesign`) previously drew static `stage_12.png` on a 2D canvas without mounting the HTML rigs. Fix: embed the 3 `?embed=1` HTML rigs into `mamxanh-redesign` (`assets/plant_rigs/{bamboo,tideweaver,crucible}.html` + `package-html.py` `EMBEDDED_RIGS` → `<iframe class="hero-art bio-rig-frame" srcdoc="...">`) and wire Web Growth (`1.00..12.00`) + Wind (`0.0..2.5`) sliders directly to `iframe.contentWindow.__habitreeSetState(growth, wind)`.

## Checklist

- [x] **2.1 (`E:\Workspace\scripts\export_legendary_rigs.mjs`):** Removed `ferrovine`, upgraded `?embed=1` bridge for `bamboo`, `tideweaver`, and `crucible` (FX 100% active, continuous float stage `1.00..12.00` + wind `0..2.5`, `touch-action: none` for tap/swipe poke, zero HTML chrome, immediate `syncAndNotify`), and wrote to both Android and Web.
- [x] **2.2 (Web `mamxanh-redesign`):** Updated `package-html.py` (`EMBEDDED_RIGS`) and `bio.js` (`bioPlantSpecimen`, `bioMountHtmlRigs`, `bioReviewPanel`) to mount the live transparent rig `<iframe>` with ONLY Growth (`1.00..12.00`) and Wind (`0.0..2.5`) sliders.
- [x] **2.3 (Android `MattedGrowthPlantArtwork.kt` & `TreeHero.kt`):** Added `stageProgress: Float?` to `MattedGrowthPlantArtwork`, fixed `HtmlPlantRigArtwork` (`WebViewClient`, no `alpha(0f)` rAF stall, immediate live JS sync, touch swipe pass-through), and upgraded `TreeHero.kt` `FullAccessPlantReviewPanel` to continuous Float Growth + Wind sliders ONLY.
- [x] **2.4 (Verification):** Captured and visually inspected live Web Home renders for all 3 rigs (`web_home_tideweaver_live.png`, `web_home_crucible_live.png`, `web_home_bamboo_live.png`) proving 100% FX + transparent background + zero chrome.
