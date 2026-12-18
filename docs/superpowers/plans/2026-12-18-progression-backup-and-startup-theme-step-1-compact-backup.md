# Step 1 — Compact (<10 KB) Progression Backup/Export & Full-Access Save File Plan

> **Goal:** Replace the heavy raw-table backup export with our proposed lightweight progression-only JSON snapshot (`< 10 KB`, no Firebase, tasks/habits preserved untouched), support importing both the new compact JSON format and legacy `MAMXANH/1` backups, and generate `habitree-fullaccess-save.json` to upload alongside `app-debug.apk` on GitHub Releases (stopping `app-fullAccess.apk` builds/uploads).

## Files & Exact Changes

1. **Shared Progression Snapshot, Compact JSON Codec & SQLite Engine (`shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/ProgressionBackup.kt`)**
   - Data models: `ProgressionBackup`, `ProgressionProfile`, `ProgressionPlot`, `ProgressionTree`, `ProgressionSpeciesRecord`, `ProgressionReward`, `ProgressionAchievement`.
   - `ProgressionBackupCodec`:
     - Pure-Kotlin compact JSON serializer & recursive-descent parser (no extra Gradle plugins).
     - `encode(backup: ProgressionBackup): ByteArray` emits compact UTF-8 JSON (`schemaVersion = 1`, minified keys/values so even a 16-species Full-Access garden is `< 5 KB`!).
     - `decode(bytes: ByteArray): ProgressionBackup` validates size (`<= 256 KB`), valid JSON object, `schemaVersion == 1`, and field types.
     - `isProgressionJson(bytes: ByteArray): Boolean` detects leading `{` after optional whitespace.
   - `ProgressionBackupEngine(connection: GameSqlConnection)`:
     - `extract(appVersion: String, createdAt: Long): ProgressionBackup`: reads `meta` progression keys (`coins`, `can_equipped`, `starter_species`, `free_seed_available`, `onboarded`, `selected_home_tree_id`), `garden_sections`, `garden_plots`, `trees` + `boosters_<id>`, `inventory`, `species_records`, `collection_rewards`, `achievement_unlocks`. Skips `tasks`, `logs`, `occurrences`, `sessions`, `reminders`, etc.
     - `restore(backup: ProgressionBackup)`: in one SQLite transaction, restores progression tables (`trees`, `garden_plots`, `garden_sections`, `inventory`, `species_records`, `collection_rewards`, `achievement_unlocks`, progression `meta` keys + `boosters_<id>`), **preserves all local tasks/habits/logs/sessions/reminders untouched**, and clears `tree_anchor_wall`, `tree_anchor_elapsed`, `tree_clock_high` so imported saves never trigger false anti-clock-cheat lockouts!
   - `buildFullAccessProgressionBackup(nowMillis: Long): ProgressionBackup`: builds the canonical Full-Access save (`1,000,000` coins, all 16 production species mature in plots `1..16`, 2 empty unlocked plots `17..18`, all 4 cans with `can_gold` equipped, 10 of each fertilizer/Sunlight Dew/Growth Elixir, 2 seeds of every species, full Plant Guide collection).

2. **Storage & Android Backup Integration**
   - `shared/src/commonMain/kotlin/com/mamxanh/shared/data/GameStorage.kt` & `SqlGameDatabase.kt`: add `exportProgression(appVersion, createdAt): ProgressionBackup` and `restoreProgression(backup: ProgressionBackup)` (notifying `changes` after restore).
   - `data/src/main/java/com/mamxanh/app/data/BackupService.kt` & `app/src/main/java/com/mamxanh/app/di/AndroidBackupOperations.kt`:
     - `export(uri)` writes compact JSON via `ProgressionBackupCodec.encode(storage.exportProgression(...))`.
     - `inspect(uri)` auto-detects compact JSON (`ProgressionBackupCodec`) OR legacy `MAMXANH/1` (`GameBackupCodec`), validates against an in-memory SQLite DB, and returns a unified `BackupPayload` (`Progression` or `Legacy`) so `restore(...)` works seamlessly for both!
   - `app/src/main/java/com/mamxanh/app/presentation/bio/BioAndroidBackup.kt`:
     - Update export SAF launcher to `CreateDocument("application/json")` with default filename `HabiTree-save-<timestamp>.json`.
     - Keep `OpenDocument` accepting `application/json`, `application/octet-stream`, `text/plain`, `application/zip`, `*/*` fallback? (Keep `application/json`, `text/plain`, `application/octet-stream`, `application/zip` so Android file picker always allows selecting `.json` and legacy `.mamxanh` files!).

3. **Unit Tests & Full-Access Save File Generation**
   - `shared/src/androidHostTest/kotlin/com/mamxanh/shared/model/ProgressionBackupTest.kt`:
     - Round-trip test `decode(encode(backup)) == backup`.
     - Asserts `encode(buildFullAccessProgressionBackup(...)).size < 10_240` (< 10 KB!).
     - Verifies SQLite extract → restore preserves existing local `tasks` untouched while restoring all 16 trees, coins, inventory, collection, and achievements.
   - Generate `E:\Workspace\habitree-architecture-evidence\habitree-fullaccess-save.json` (verified `< 10 KB` and valid via `ProgressionBackupCodec.decode`).

## Verification Checklist
- [x] **1.1:** Implement `ProgressionBackup.kt` (`ProgressionBackup`, `ProgressionBackupCodec` with unreadable binary `.htsave` + SHA-256 + plain `.json` import fallback, `ProgressionBackupEngine`, `buildFullAccessProgressionBackup`).
- [x] **1.2:** Wire `exportProgression` / `restoreProgression` in `GameStorage` + `SqlGameDatabase` + `BackupService` + `AndroidBackupOperations` + `BioAndroidBackup`.
- [x] **1.3:** Add `ProgressionBackupTest.kt` and run `:shared:testAndroidHostTest` (0 failures, `habitree-fullaccess-save.htsave` = `4,915 bytes` / `4.8 KB` < 10 KB, 1-bit tamper rejected, plain `.json` import supported, local tasks preserved on SQLite restore).
- [ ] **1.4:** Generate `habitree-fullaccess-save.htsave` (`4,915 bytes` — generated & unit-verified) and verify live SAF import on `Small_Phone` (blocked in this host session: Windows WHPX guest kernel stalls at `early console in extract_kernel` across both `Small_Phone` and `Pixel_10_Pro_XL`).
