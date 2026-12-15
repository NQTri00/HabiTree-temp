# Step 2: Verify Build, Tests, APKs & Publish Updated GitHub Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Run full verification (`tools/localization` tests, single-worker Gradle with `ktlintFormat`, `ktlintCheck`, `verifyArchitecture`, all unit tests including `LanguageRefreshTaskListTest`, `:app:lintDebug`, both APKs + `zipalign` + `apksigner`), stop Gradle daemon, commit & push on `y-tuong/quangtri`, and publish the single newest GitHub APK release (deleting superseded `android-native-rigs-509e8332`).

## Checklist

- [x] **2.1:** Check RAM, run `tools/localization` tests (`18/18 OK`), and run single-worker Gradle (`ktlintFormat ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess`), stop Gradle daemon, and verify both APKs (`zipalign -c 4`, `apksigner verify`). (Verified: `FreeRAM_GB=4.87`; `18/18 OK` in `1.615s`; Gradle `BUILD SUCCESSFUL` in `4m 40s` / 1404 tasks including `LanguageRefreshTaskListTest`; Gradle daemon stopped; both APKs passed `zipalign -c 4` and `apksigner verify` exit `0`.)
- [x] **2.2:** Commit & push on `y-tuong/quangtri`, publish single newest GitHub release with both verified APKs, delete superseded release `android-native-rigs-509e8332` and its tag, confirm `REMAINING_COUNT=1` and `ASSETS=2`, and report verified results + links. (Verified: commit `e544b75c` pushed to `y-tuong/quangtri`; release `android-i18n-rigs-e544b75c` `ID=483568624` published with `ASSETS=2`; old release `android-native-rigs-509e8332` `ID=483465613` and tag deleted; `REMAINING_COUNT=1`.)
