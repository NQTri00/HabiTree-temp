# Step 4: Full Build, Real Emulator Multi-Frame Motion Verification & Single GitHub APK Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build and verify all modules, unit tests, lint, and compact signed APKs, capture real multi-frame animation renders + pixel-diff motion heatmap of `Biomechanical Ferro-Vine` on the live `Small_Phone` Android emulator, stop emulator/daemons, commit & push on `y-tuong/quangtri`, and publish the single newest GitHub APK release.

## Checklist

- [x] **4.1:** Delete stale APKs, run single-worker Gradle (`ktlintFormat ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess`), stop Gradle daemon, and verify both APKs (`zipalign -c 4`, `apksigner verify`).
- [x] **4.2 (REAL Emulator Multi-Frame Animation & Heatmap Verification):** Cold-boot `Small_Phone`, install `app-fullAccess.apk`, select `Biomechanical Ferro-Vine` (`Dây Leo Cơ Khí`) on Home screen, capture multi-frame renders across 4s (`t0..t3`), generate a 3-panel motion heatmap (`ferrovine_motion_verify.png`) proving:
  1. Static soil/roots at bottom (zero soil sway).
  2. Smooth parabolic stem/crown bend + glowing cyan conduits + orbiting pearls + ambient motes.
  3. Dynamic cyan theme & `Icon_ferrovine` launcher alias enabled, `CRASH= False`.
  - Visually inspect `ferrovine_motion_verify.png` via `read_file`.
  - Stop `Small_Phone` cleanly (`adb emu kill`).
- [ ] **4.3:** Commit & push on `y-tuong/quangtri`, publish single newest GitHub release with both verified compact APKs, delete superseded release `android-clean-52mb-30871557` (`ID=485120097`) and its tag, confirm `REMAINING_COUNT=1` and `ASSETS=2`.
