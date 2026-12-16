# Step 4: Full Build, Real Emulator Verification & Single GitHub APK Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build and verify all modules, unit tests, lint, and both signed APKs (`app-debug.apk`, `app-fullAccess.apk`), verify all 3 fixes on the live `Small_Phone` Android emulator, stop emulator/daemons, commit & push on `y-tuong/quangtri`, and publish the single newest GitHub APK release (deleting `android-polish-timer-a7ae671d`).

## Checklist

- [x] **4.1:** Run single-worker Gradle (`ktlintFormat ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess`), stop Gradle daemon, and verify both APKs (`zipalign -c 4`, `apksigner verify`).
- [x] **4.2 (REAL Emulator Verification):** Cold-boot `Small_Phone`, install `app-fullAccess.apk`, verify:
  - Navigate across all 7 Type 2 plants in Garden -> Plant Detail (`bamboo`, `tideweaver`, `crucible`, `phoenix`, `willow`, `pitcher`, `parasol`) and visually inspect captures proving zero resize/shift/blip glitch and `CRASH= False`.
  - Capture `Cụm Nấm Tán Sương` (`parasol`) hero across consecutive seconds proving the water countdown pill width and 2-line plant name wrap never bounce.
  - Stop `Small_Phone` cleanly (`adb emu kill`).
- [x] **4.3:** Commit & push on `y-tuong/quangtri`, publish single newest GitHub release with both verified APKs, delete superseded release `android-polish-timer-a7ae671d` (`ID=484715576`) and its tag, confirm `REMAINING_COUNT=1` and `ASSETS=2`.
