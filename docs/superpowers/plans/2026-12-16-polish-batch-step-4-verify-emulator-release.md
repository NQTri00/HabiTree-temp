# Step 4: Full Verification, Real Emulator Visual Checks & GitHub APK Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Verify all tests, lint, APKs, and live real-emulator renders for all 4 fixes (Garden 1-line ellipsis names, Crucible 3s glow-fade + 2s rest time-series, dynamic launcher icon alias switch + icon color, Shop low-to-high price sorting), stop emulator/daemons, commit/push, and publish the single newest GitHub APK release.

## Checklist

- [x] **4.1:** Check RAM, run `tools/localization` tests (`18/18 OK`), run single-worker Gradle (`ktlintFormat ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess`), stop Gradle daemon, and verify both APKs (`zipalign -c 4`, `apksigner verify`).
- [x] **4.2 (REAL Emulator Verification):** Cold-boot `Small_Phone`, install `app-fullAccess.apk`, and capture + visually inspect via `read_file`:
  - Crucible multi-frame time-series across a 5s cycle (`t=0.0s`, `t=1.5s` peak glow, `t=4.0s` rest gap) + diff strip proving clear 3s glow-fade & 2s rest.
  - Garden screen screenshot proving all plant names are 1 line with `"..."` ellipsis where long.
  - Shop screen screenshot proving seeds are sorted by price low → high.
  - Launcher icon alias state (`dumpsys package`) + home screen screenshot after selecting a colored home plant (`crucible` / `phoenix`) proving the app icon changes color.
  - Stop emulator cleanly.
- [x] **4.3:** Commit & push on `y-tuong/quangtri`, publish single newest GitHub release with both verified APKs, delete superseded release `android-generic-rigs-5229d755` (`ID=484065499`) and its tag, confirm `REMAINING_COUNT=1` and `ASSETS=2`, and report verified results + links.
