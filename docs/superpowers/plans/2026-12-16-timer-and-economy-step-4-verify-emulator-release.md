# Step 4: Full Build, Real Emulator Visual Verification (All 8 Fixes) & GitHub APK Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Run full Gradle verification + APK checks, visually verify all 8 fixes on the real `Small_Phone` Android emulator, stop emulator/daemons, commit & push on `y-tuong/quangtri`, and publish the single newest GitHub APK release.

## Checklist
- [x] **4.1:** Run `tools/localization` tests (`18/18 OK`), single-worker Gradle build + tests + lint + APKs, stop Gradle daemon, and verify both APKs (`zipalign -c 4`, `apksigner verify`).
- [x] **4.2 (REAL Emulator Verification):** Cold-boot `Small_Phone`, install `app-fullAccess.apk`, capture and visually inspect via `read_file`:
  - Crucible 6-second time-series + glow diff heatmap proving 3s glow-fade + 2s rest.
  - Garden screen proving 1-line plant names with `"..."` ellipsis.
  - Shop screen & Collection screen proving low-to-high cost sorting.
  - Example/Template tasks screen proving distinct category icons.
  - Dynamic launcher icon alias (`dumpsys package`) + Android launcher drawer screenshot.
  - Stop emulator cleanly.
- [x] **4.3:** Commit & push on `y-tuong/quangtri`, publish single newest GitHub release with both verified APKs, delete superseded release `android-generic-rigs-5229d755` (`ID=484065499`) and its tag, confirm `REMAINING_COUNT=1` and `ASSETS=2`.
