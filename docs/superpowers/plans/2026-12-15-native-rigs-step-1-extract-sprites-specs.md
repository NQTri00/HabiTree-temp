# Step 1: Extract All 108 Modular WebP Sprites & Rig JSON Specs

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Extract every embedded WebP sprite and rig metadata JSON from the 3 Legendary HTML files (`bamboo`, `tideweaver`, `crucible`) into `core-ui/src/main/assets/plant_rigs/{bamboo,tideweaver,crucible}/`, and remove the 3 bulky `.html` files from Android assets so Android uses 100% native Kotlin/Compose rendering with zero `WebView`.

## Checklist

- [x] **1.1 (`E:\Workspace\scripts\extract_native_rig_assets.py`):** Wrote Python extractor for all 3 HTML rigs.
- [x] **1.2:** Extracted 108 WebP sprites (`bamboo`: 28, `tideweaver`: 37, `crucible`: 43; 7.61 MB total) + JSON rig specs into `core-ui/src/main/assets/plant_rigs/{bamboo,tideweaver,crucible}/` and deleted the 3 bulky `.html` files.
