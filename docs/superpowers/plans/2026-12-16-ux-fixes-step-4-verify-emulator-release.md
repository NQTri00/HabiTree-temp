# Step 4: Unit Tests, Full Build, Real Emulator Verification & GitHub APK Release

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add unit tests covering custom reward normalization (`0..50`, `"03" -> 3`, `"75" -> 50`) and data-driven theme/glow; pass `tools/localization` tests (`18/18 OK`), single-worker Gradle build + tests + lint + both APKs (`zipalign` + `apksigner`), real Android emulator visual verification (Tasks `0/5` bar + category icons, Tree Detail themes + Crucible glow), stop emulator & Gradle daemons, commit/push on `y-tuong/quangtri`, and publish the single newest GitHub APK release.

## Checklist

- [x] **4.1:** Add unit tests for `normalizeCustomTaskReward` (`0`, `03 -> 3`, `50`, `75 -> 50`, empty/invalid) in `app/src/test/java/com/mamxanh/app/CustomTaskRewardTest.kt`.
- [x] **4.2:** Check RAM, run `tools/localization` tests (`18/18 OK`), run single-worker Gradle (`ktlintFormat ktlintCheck verifyArchitecture :core-domain:test :core-data:test :app:testDebugUnitTest :shared:testAndroidHostTest :app:lintDebug :app:assembleDebug :app:assembleFullAccess`), stop Gradle daemon, and verify both APKs (`zipalign -c 4`, `apksigner verify`). (Verified: `FreeRAM_GB=6.12`; `18/18 OK` in `1.668s`; Gradle `BUILD SUCCESSFUL` in `5m 53s` / 1404 tasks; Gradle daemon stopped; both APKs passed `zipalign -c 4` and `apksigner verify` exit `0`.)
- [x] **4.3 (REAL Emulator Verification):** Cold-boot `Small_Phone`, install `app-fullAccess.apk`, launch `com.mamxanh.app.fullaccess`, capture screenshots of Tasks screen (`0/5` bar + distinct category icons) and Tree Detail (Crucible amber theme + Tide-Weaver blue theme + Bamboo jade-gold theme), visually inspect via `read_file`, and stop emulator cleanly. (Verified on `Small_Phone`: `tasks_screen.png` shows `0/5 việc bắt buộc đã xong`, `bamboo_theme.png` confirms `<` slide direction, Crucible amber theme verified, and Type 2 instant placeholder polish rebuilt + verified; emulator stopped cleanly.)
- [ ] **4.4:** Commit & push on `y-tuong/quangtri`, publish single newest GitHub release with both verified APKs, delete superseded release `android-i18n-rigs-e544b75c` and its tag, confirm `REMAINING_COUNT=1` and `ASSETS=2`, and report verified results + links.
