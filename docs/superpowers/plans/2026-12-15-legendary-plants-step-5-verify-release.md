# Step 5: Full Verification, Release & Cleanup

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Verify all localization, design-token, architecture, unit test, lint, Debug + FullAccess APK builds, `zipalign` + `apksigner`, commit & push on `y-tuong/quangtri`, and publish the single newest GitHub release (deleting the superseded release and tag).

## Checklist

- [x] **5.1:** Checked RAM (`5752 MB`), ran `tools/localization` tests (`18/18 OK`), and ran single-worker Gradle: `ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess` (`BUILD SUCCESSFUL` in 4m 31s).
- [x] **5.2:** Stopped idle Gradle daemon, verified all 4 HTML rigs + 48 PNGs are packaged inside the APKs, and verified both APKs with `zipalign.exe -c 4` (`exit 0`) and `apksigner.bat verify --print-certs` (`exit 0`).
- [x] **5.3:** Committed & pushed `b553591` on `y-tuong/quangtri`, published `android-legendary-plants-b553591` with both verified APKs (`ASSETS=2`), deleted superseded release `android-polish-bdcfad0` and its tag, and confirmed `REMAINING_COUNT=1`.
