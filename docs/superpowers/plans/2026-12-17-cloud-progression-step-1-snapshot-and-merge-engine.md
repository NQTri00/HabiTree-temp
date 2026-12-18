# Cloud Progression Sync — Step 1: Shared KMP Snapshot, SQLite Engine & Merge Logic

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Build the pure, testable KMP progression snapshot data model, JSON codec, SQLite extractor/non-destructive restorer (skipping tasks/habits), and monotonic conflict-merge engine in `:shared`.

**Architecture:**
- `ProgressionSnapshot.kt` defines immutable data classes for profile, plots, trees, inventory, collection records, collection rewards, and achievements (explicitly excluding tasks/habits).
- `ProgressionSnapshotCodec.kt` encodes/decodes compact JSON with SHA-256 integrity digest and strict size/bounds validation.
- `ProgressionSnapshotEngine.kt` extracts a snapshot from `GameSqlConnection` and applies a merged snapshot inside a single SQLite transaction **without touching** `tasks`, `logs`, `occurrences`, `focus_sessions`, or any habit tables, and resets `tree_anchor_*` on restore so anti-clock-cheat re-anchors cleanly on a new device.
- `ProgressionMerge.kt` merges local + remote snapshots monotonically for collection/achievements/unlocked plots and by revision/strategy for mutable garden state.

**Spec:** `docs/superpowers/specs/2026-12-17-cloud-progression-sync-design.md`

---

### Task 1: Model & JSON Codec
**Files:**
- Create: `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/ProgressionSnapshot.kt`
- Create: `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/ProgressionSnapshotCodec.kt`
- Create: `shared/src/androidHostTest/kotlin/com/mamxanh/shared/model/ProgressionSnapshotTest.kt`

- [ ] **1.1** Write failing unit tests in `ProgressionSnapshotTest.kt` covering:
  - Round-trip `encode()` → `decode()` preserves every field (profile, plots, trees, inventory, collection, collectionRewards, achievements) and rejects tampered checksums or oversized payloads.
  - Monotonic merge preserves higher `highestStage`, discovered species, achievements, unlocked plots, and owned watering cans from BOTH devices even when the other device has a newer `revision`.
  - Non-destructive SQLite restore updates progression tables (`trees`, `garden_plots`, `garden_sections`, `inventory`, `species_records`, `collection_rewards`, `achievement_unlocks`, progression `meta` keys) while leaving `tasks`, `logs`, `focus_sessions`, and `rest_days` 100% untouched.
- [ ] **1.2** Run `:shared:testAndroidHostTest --no-daemon --tests com.mamxanh.shared.model.ProgressionSnapshotTest` to confirm TDD Red.
- [ ] **1.3** Implement `ProgressionSnapshot.kt`, `ProgressionSnapshotCodec.kt`, `ProgressionMerge.kt`, and `ProgressionSnapshotEngine.kt` in `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/`.
- [ ] **1.4** Expose `exportProgression(deviceId: String): ProgressionSnapshot` and `applyProgression(snapshot: ProgressionSnapshot)` on `GameDatabase` / `SqlGameDatabase`.
- [ ] **1.5** Run `:shared:testAndroidHostTest --no-daemon` and confirm all `ProgressionSnapshotTest`, `AntiClockCheatTest`, `FertilizerGrowthSpeedTest`, and `FullAccessTestSpeciesTest` pass.
