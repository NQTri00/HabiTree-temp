# Step 2: Full Build, Verification, Commit & Single Slim GitHub APK Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Verify compilation, `ktlintCheck`, `verifyArchitecture`, all unit tests, `lintDebug`, and freshly compacted Debug + FullAccess APKs after deleting 86 dead Kotlin files and `bio_plant_succulent.png`, then commit, push, and publish the single newest GitHub APK release.

## Checklist

- [x] **2.1:** Delete stale APK files so AGP packages fresh compact APKs, run single-worker Gradle (`ktlintFormat ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess`), stop Gradle daemon, and verify both APKs (`zipalign -c 4`, `apksigner verify`).
- [ ] **2.2:** Commit & push on `y-tuong/quangtri`, publish single newest GitHub release with both verified slim APKs, delete superseded release `android-slim-54mb-d1a4f1b2` (`ID=485089559`) and its tag, confirm `REMAINING_COUNT=1` and `ASSETS=2`.
