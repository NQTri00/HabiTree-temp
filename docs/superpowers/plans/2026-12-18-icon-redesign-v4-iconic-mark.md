# HabiTree App Icon v4 — Iconic Habit-Tracker Mark (Non-Clipart, Non-Plastic)

## Goal
Replace the clipart/plastic v3 potted-sprout icon with a bold, mathematically constructed, high-contrast SVG app icon grounded in top habit-tracker icon design principles (Streaks, Todoist, TickTick, Habitify, Things 3):
- **Singularity & 16px silhouette:** One unified focal symbol, zero clutter (no pot, no tiny stars, no floating dots, no glossy plastic glare blobs).
- **Rich background + crisp high-contrast mark:** Use each species' rich `deep` tone as the bold adaptive background (with subtle depth, no plastic sheen) and warm ivory (`#FFFDF7`) + luminous species `accent` for the mark.
- **Exact geometric continuity:** Every curve and junction mathematically anchored on a shared grid (zero detached leaves or awkward branch joins).

## Steps
- [x] **Step 1 — Visual Concept Sheet (3 Distinct Concepts):** Render Concept A (Unified Checkmark-Leaf Ribbon), Concept B (Momentum Ring + Integrated Checkmark-Leaf), and Concept C (Geometric Origami Checkmark-Sprout) in headless Edge across 4 species palettes and 3 sizes (`180px`, `72px`, `48px`), inspect via `read_file`, and select the strongest silhouette.
- [x] **Step 2 — Refine & Iterate Winning Concept (`v4a → v4b`):** Critique geometry, stroke weights, negative-space cuts, optical centering, and safe-zone padding at `48px` and `180px`; iterate until mathematically clean and zero-plastic.
- [x] **Step 3 — Apply to Android Resources & Generator:** Update `tools/localization/generate_launcher_icons.py` (including switching adaptive background to rich `deep` + mark using `#FFFDF7` and `accent` tint) and regenerate all 19 species `ic_habitree_foreground_*.xml`, `mipmap-anydpi/ic_habitree_*.xml`, `mipmap-anydpi-v26/ic_habitree_*.xml`, `ic_habitree_monochrome.xml`, and `bio_icon_brand.xml`.
- [x] **Step 4 — Build, Verify & Live Emulator Inspection:** Clean-build compact `app-debug.apk` and `app-fullAccess.apk`, verify `zipalign` + `apksigner`, install on `Small_Phone`, and visually inspect both Android App Info and live App Drawer screenshots (`read_file`).
- [x] **Step 5 — Commit, Push & Publish GitHub APK Release:** Commit & push on `y-tuong/quangtri`, upload both APKs to new GitHub release, delete superseded release + tag, confirm `REMAINING_COUNT=1`.
