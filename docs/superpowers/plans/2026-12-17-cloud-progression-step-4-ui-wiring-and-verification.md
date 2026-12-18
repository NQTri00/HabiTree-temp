# Cloud Progression Sync — Step 4: Settings Cloud UI Wiring, Verification & Release

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Polish the Settings → Data / Cloud UI (`CloudStorageScreen` / `CloudStorageViewModel` + canonical YAML localization) to clearly display what is synced (plants, stages, inventory, achievements — excluding tasks/habits), trigger UI refresh after cloud restore, verify on `Small_Phone`, and publish verified compact APKs.

**Architecture:**
- Update `localization/strings/` YAML + run `tools/localization/generate.py` for any new VI/EN cloud progression labels (last sync time, progression scope note: "Syncs plants, collection, inventory & achievements; tasks stay on this device").
- After a successful `TriggerSync` that restores newer cloud data, emit a refresh signal to `BioController` / `GameRepository` so Home, Garden, Inventory, and Plant Guide immediately reflect restored progression without restarting the app.
- Verify unit tests, compact APKs (`zipalign` + `apksigner`), live `Small_Phone` Settings → Data/Cloud screen screenshots (`read_file`, `CRASH=False`), commit, push, and publish GitHub release (`REMAINING_COUNT=1`).

**Spec:** `docs/superpowers/specs/2026-12-17-cloud-progression-sync-design.md`

---

### Task 1: Localization & Cloud UI Wiring
- [ ] **1.1** Add VI/EN strings for cloud progression scope & sync status in `localization/strings/settings.yaml` and regenerate via `python tools/localization/generate.py`.
- [ ] **1.2** Update `CloudStorageScreen.kt` and `BioRouteBindings.kt` so signing in / syncing refreshes live `GameRepository` state immediately and shows offline-friendly status when signed out or offline.

### Task 2: Full Verification & Release
- [ ] **2.1** Run `:shared:testAndroidHostTest :app:testDebugUnitTest --no-daemon` and confirm 0 failures.
- [ ] **2.2** Delete stale APKs, build `:app:assembleDebug :app:assembleFullAccess --no-daemon`, verify `zipalign -c 4` and `apksigner verify`.
- [ ] **2.3** Boot `Small_Phone`, install `app-debug.apk`, open Settings → Data / Cloud, capture screenshot and visually inspect via `read_file` (`CRASH=False`), stop emulator cleanly.
- [ ] **2.4** Commit, push on `y-tuong/quangtri`, publish GitHub release with both APKs, delete superseded release + tag, confirm `REMAINING_COUNT=1`.
