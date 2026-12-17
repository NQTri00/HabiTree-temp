# Compact APK Build, Real-Runtime Emulator Verification & GitHub Release — Step 3 Plan

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Build fresh compact `app-debug.apk` and `app-fullAccess.apk`, verify both Plant Guide display (latest unlocked stage with no shadow; never-bought shows shadow only) AND live task timers (no 8s→3s reset/auto-pause loop; per-task independent timers) on the real `Small_Phone` Android emulator, then commit, push, and publish a fresh GitHub APK release replacing the superseded release.

**Architecture:** Sequential build → emulator boot → real SQLite/UI verification with `adb`/`uiautomator`/screenshots (`read_file`) → clean emulator shutdown → Git commit/push → streaming `curl.exe --data-binary` GitHub release upload + old release deletion (`REMAINING_COUNT=1`).

---

### Task 1: Build Compact APKs (`debug` + `fullAccess`)
- [x] **1.1** Delete stale `app-debug.apk` and `app-fullAccess.apk` (per `AGENTS.md` compact APK hygiene).
- [x] **1.2** Run `.\gradlew.bat :app:assembleDebug :app:assembleFullAccess --no-daemon` and confirm exit code 0.
- [x] **1.3** Verify both APKs with `zipalign -c 4` and `apksigner verify` and confirm compact size (~54-55 MB).

### Task 2: Real-Runtime Verification on `Small_Phone` Emulator
- [x] **2.1** Check RAM, clear stale AVD `*.lock` paths with `Remove-Item -Recurse -Force`, boot `Small_Phone` headless (`-no-window -gpu auto`), wait for `sys.boot_completed=1`.
- [x] **2.2** Install `app-debug.apk`, launch app, navigate to Plant Guide (`EncyclopediaScreen`) & `SpeciesScreen`, capture screenshots, and visually inspect via `read_file` proving:
  - Unlocked/planted species renders its **latest unlocked stage with NO shadow** (not max stage).
  - Never-bought species renders **only the shadow**.
- [x] **2.3** Test real-runtime timer on `Small_Phone`:
  - Verify Task A's timer (e.g. countdown past 5s persist boundary, pause, resume, countdown again) NEVER resets to prior seconds or auto-pauses at 5s.
  - Verify Task B has its own completely independent timer (does not show Task A's timer or remaining time).
  - Verify `CRASH=False` in `logcat`.
- [x] **2.4** Stop `Small_Phone` cleanly (`adb emu kill`) and confirm 0 running emulators.

### Task 3: Commit, Push & GitHub APK Release
- [ ] **3.1** Stage changed source/test/plan files (excluding `GEMINI.md` and `tools/localization/__pycache__/`), commit on `y-tuong/quangtri`, and push to `origin y-tuong/quangtri`.
- [ ] **3.2** Create new GitHub release on `y-tuong/quangtri`, upload `app-debug.apk` and `app-fullAccess.apk` via `curl.exe --data-binary`, verify `NEW_ASSETS_COUNT=2`, delete superseded release `android-ferrovine-88a3b758` + tag, and confirm `REMAINING_COUNT=1`.
