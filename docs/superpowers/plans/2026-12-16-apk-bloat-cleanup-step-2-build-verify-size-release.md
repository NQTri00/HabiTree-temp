# Step 2: Rebuild, Verify >110 MB APK Reduction & Publish Single Slim GitHub Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild and verify all modules, tests, lint, and signed APKs, measure the exact before/after APK size reduction, commit & push on `y-tuong/quangtri`, and publish the single newest slim GitHub APK release.

## Checklist

- [x] **2.1:** Run single-worker Gradle (`ktlintFormat ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess`), stop Gradle daemon, and verify both APKs (`zipalign -c 4`, `apksigner verify`).
- [x] **2.2:** Measure exact APK sizes (`app-debug.apk` & `app-fullAccess.apk`) and inspect `res/drawable-nodpi-v4` in the built APK confirming >110 MB reduction.
- [ ] **2.3:** Commit & push on `y-tuong/quangtri`, publish single newest GitHub release with both verified slim APKs, delete superseded release `android-rig-ui-timer-14683bbd` (`ID=485002070`) and its tag, confirm `REMAINING_COUNT=1` and `ASSETS=2`.
