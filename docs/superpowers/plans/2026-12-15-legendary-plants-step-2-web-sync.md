# Step 2: Web-First Integration (`E:\Workspace\mamxanh-redesign`)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add Gilded Ink-Brush Bamboo (`bamboo`), Biomechanical Ferro-Vine (`ferrovine`), Leviathan Tide-Weaver (`tideweaver`), and Aether-Forge Crucible (`crucible`) as 12-stage Legendary species in the web UI source of truth (`E:\Workspace\mamxanh-redesign`), repackage `mamxanh-redesign.html`, and visually inspect browser screenshots.

**Architecture:** Follow the web-first rule in `AGENTS.md`: register all 4 species in `catalog.js` (`tier: "Legendary"`, `price: 4500`, `stages: 12`, `days: 127`, `sale: 900`), add their English/Vietnamese names, palettes, and `MATTED_GROWTH_SPECIES` stage counts in `bio.js` / `app.js`, run `package-html.py`, and render/inspect Shop and Collection screenshots in headless Chromium.

## Checklist

- [x] **2.1 (`E:\Workspace\mamxanh-redesign\catalog.js`):** Add `bamboo`, `ferrovine`, `tideweaver`, and `crucible` as 12-stage Legendary species (`price: 4500`, `stages: 12`, `days: 127`, `sale: 900`).
- [x] **2.2 (`E:\Workspace\mamxanh-redesign\bio.js` & `app.js`):** Add `bamboo`, `ferrovine`, `tideweaver`, `crucible` to `MATTED_GROWTH_SPECIES` (`12` stages each), `bioPalettes`, and English/Vietnamese localization maps (`Gilded Ink-Brush Bamboo`, `Biomechanical Ferro-Vine`, `Leviathan Tide-Weaver`, `Aether-Forge Crucible`).
- [x] **2.3 (`package-html.py` + Playwright visual check):** Run `package-html.py` (`127` embedded PNGs), render Shop phone screenshot (`web_shop_legendary.png`), and visually inspect via `read_file` confirming soil alignment & silhouettes match existing species.
