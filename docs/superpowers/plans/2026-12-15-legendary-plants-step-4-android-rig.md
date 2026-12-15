# Step 4: Android Design System & Live HTML Rig Renderer

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Wire the 4 new Legendary species into Android palettes, swatches, and `MattedGrowthPlantArtwork` so static views (Garden, Shop, Inventory, silhouettes, Compose previews) render the exact 384×384 transparent stage PNGs instantly while animated views (Home, Plant Detail, Collection Book hero) host the live transparent HTML modular rig in a hardware-accelerated `WebView` with smooth stage/wind/poke bridging.

**Architecture:** Keep `BioPlantPalettes.kt` and `TreeIllustration.kt` token-compliant (zero inline `.dp`/`.sp`/`Color(0x...)` outside `/design/`). Add `HtmlPlantRigWebView` in `core-ui/.../design/MattedGrowthPlantArtwork.kt` (used ONLY when `species in HTML_RIG_SPECIES && animated && !dead && !reducedMotion && tint == null && !inspection`), layered smoothly over the instant static PNG so there is zero blank flash. Add unit tests verifying all 4 species' stage counts, lifecycle profiles, and EN/VI names.

## Checklist

- [x] **4.1 (`core-ui/.../design/BioPlantPalettes.kt` & `TreeIllustration.kt`):** Add distinct botanical palettes for `bamboo`, `ferrovine`, `tideweaver`, and `crucible` (matching web `BIO_PALETTES`).
- [x] **4.2 (`core-ui/.../design/MattedGrowthPlantArtwork.kt`):** Register `bamboo`, `ferrovine`, `tideweaver`, `crucible` in `MATTED_STAGE_COUNTS` (`12` stages each) and `HTML_RIG_SPECIES`, and implement transparent `HtmlPlantRigArtwork` (`WebView` + instant PNG underlay + live `window.__habitreeSetState` JS bridge).
- [x] **4.3 (Unit tests):** Added `newLegendarySpeciesUseOfficialEnglishNamesAnd12Stages` in `shared/.../AppTextTest.kt` asserting all 4 new Legendary species exist with 12 stages, Legendary tier, 4500 price, and exact official English names.
