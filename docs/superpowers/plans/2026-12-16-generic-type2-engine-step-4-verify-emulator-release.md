# Step 4: Full Verification, Real Emulator Multi-Frame Renders & GitHub APK Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Verify all tests, lint, APKs, and live real-emulator multi-frame renders across the generic Type 2 engine (confirming all 4 new plants + existing Legendary plants render intact with zero distortion), stop emulator/daemons, commit/push on `y-tuong/quangtri`, and publish the single newest GitHub APK release.

## Checklist

- [x] **4.1:** Check RAM, run `tools/localization` tests (`18/18 OK`), run single-worker Gradle (`ktlintFormat ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess`), stop Gradle daemon, and verify both APKs (`zipalign -c 4`, `apksigner verify`).
- [x] **4.2 (REAL Emulator Verification):** Cold-boot `Small_Phone`, install `app-fullAccess.apk`, launch `com.mamxanh.app.fullaccess`, capture real emulator screenshots + motion heatmaps for `parasol`, `pitcher`, `willow`, `phoenix`, `crucible`, `tideweaver`, and `bamboo` into `E:\Workspace\habitree-architecture-evidence\emulator-generic-type2\`, visually inspect PNGs via `read_file` confirming intact rendering and motion, and stop emulator cleanly.
- [x] **4.3:** Commit & push on `y-tuong/quangtri`, publish single newest GitHub release with both verified APKs, delete superseded release `android-ux-rigs-e0bbe9dd` and its tag, confirm `REMAINING_COUNT=1` and `ASSETS=2`, and report verified results + links.
