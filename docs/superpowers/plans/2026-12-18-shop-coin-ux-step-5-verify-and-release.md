# Shop, Coin & UX Upgrade — Step 5: Unit Tests, Compact APKs, `Small_Phone` Visual Verification & Release

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Verify all unit tests, build compact signed APKs, visually verify all 7 changes on the real `Small_Phone` Android emulator (including App Drawer icon, English default, `1,00M` compact coin pill + `+` button, Shop coin icons + `Growth Elixir` & `Sunlight Dew`, Shop modal without Cancel + white `Watch Ads (3/3)`, and standalone Coin Store screen with no bottom nav bar), then commit, push, and publish the GitHub APK release.

---

### Task 1: Unit Tests & Compact APK Packaging
- [x] **1.1** Delete stale APKs and run `:shared:testAndroidHostTest :app:testDebugUnitTest :app:assembleDebug :app:assembleFullAccess --no-daemon`.
- [x] **1.2** Verify `zipalign -c 4` = `0` and `apksigner verify` = `0` on both `app-debug.apk` and `app-fullAccess.apk`.

### Task 2: Live `Small_Phone` Visual Verification
- [x] **2.1** Boot `Small_Phone` headless (`-no-window -gpu auto`), install `app-fullAccess.apk`, launch fresh (`pm clear`), capture and visually inspect (`read_file`): `verify_home_en.png`, `verify_coin_store.png`, `verify_shop_care.png`, `verify_sunlight_dew_modal.png`, `verify_app_drawer_icon.png`, confirming `CRASH=False` and emulator stopped cleanly.

### Task 3: Commit, Push & Publish GitHub Release
- [x] **3.1** Commit all validated changes on `y-tuong/quangtri`, push, publish GitHub release with both APKs, delete superseded release `android-fertilizer-reuse-ac4afc48` + tag, confirm `REMAINING_COUNT=1`. *(Commit `a0b43460`, release `android-shop-coin-icon-a0b43460`, `NEW_ASSETS_COUNT=2`, `REMAINING_COUNT=1`.)*
