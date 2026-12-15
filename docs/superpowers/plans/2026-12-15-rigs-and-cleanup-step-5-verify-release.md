# Step 5: Full Verification, Commit, Push & Single Newest GitHub Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Verify all localization, design-token, architecture, unit tests, lint, Debug + FullAccess APK builds, `zipalign` + `apksigner`, commit & push on `y-tuong/quangtri`, publish the single newest GitHub release, and delete the superseded release `android-legendary-plants-b553591` + tag.

## Checklist

- [x] **5.1:** Checked RAM (`5967 MB`), ran `tools/localization` tests (`18/18 OK`), and ran single-worker Gradle: `ktlintFormat ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess` (`BUILD SUCCESSFUL` in 6m 30s).
- [x] **5.2:** Stopped idle Gradle daemon, verified both APKs (`zipalign -c 4` exit 0, `apksigner verify` exit 0), and confirmed APK contains `bamboo`/`tideweaver`/`crucible` HTML rigs and `0` `ferrovine` / `0` `shop_items/tree_*` accessory assets.
- [x] **5.3:** Committed & pushed `9aed7d5` on `y-tuong/quangtri`, published `android-legendary-rigs-9aed7d5` with both verified APKs (`ASSETS=2`), deleted superseded release `android-legendary-plants-b553591` and its tag, and confirmed `REMAINING_COUNT=1`.
