# Cloud Progression Sync Design Spec (Firebase Auth + Cloud Firestore)

**Date:** 2026-12-17
**Status:** Proposed (awaiting user approval before implementation)
**Target Platforms:** Android (KMP shared core in `:shared`, domain/data ports in `:core-domain` / `:core-data`, Firebase adapters in `:app`, UI in `:settings`). iOS is out of scope.

---

## 1. Intent & Why
Users can spend weeks collecting plants, growing them through 6–12 stages, unlocking garden plots, earning coins/inventory, and unlocking achievements. Storing a lightweight progression snapshot (~3–10 KB) in Cloud Firestore lets users keep their plant progression across reinstalls or new devices while keeping the app **100% offline-first** (SQLite stays the primary local database).

## 2. Scope (Goals, Non-Goals, Anti-Goals)

### Goals (Synced to Cloud)
- **Economy & Profile (`meta` subset):** `coins`, `can_equipped`, `starter_species`, `free_seed_available`, `onboarded`, `selected_home_tree_id`.
- **Inventory (`inventory`):** all `item -> quantity` entries (seeds, watering cans, fertilizers).
- **Planted Garden (`trees`, `garden_plots`, `garden_sections`):** every living/mature/dead planted tree (species, name, growth units, credited days, stage progress, water/fertilizer windows, life state, planted/matured timestamps, plot assignment, unlocked sections/plots).
- **Plant Guide / Collection (`species_records`, `collection_rewards`):** discovered species, `highest_stage`, `first_planted`, `first_matured`, `flourished`, claimed collection milestone rewards.
- **Achievements (`achievement_unlocks`):** unlocked achievement IDs, timestamps, sources.

### Non-Goals (Explicitly Skipped)
- **Tasks & Habits are NOT synced:** `tasks`, `logs`, `occurrences`, `plans`, `obligations`, `sessions`, `timer_intervals`, `focus_sessions`, `focus_intervals`, `reminder_preferences`, `reminder_deliveries`, `rest_days`, `protection_uses`, `memory_events`, `weekly_reflections` stay strictly local in SQLite and are **never overwritten or wiped** when restoring cloud progression.
- **No media/images in cloud:** all plant artwork remains bundled in the APK.

### Anti-Goals
- Never require internet to launch, plant, water, fertilize, or grow trees.
- Never allow a sync restore to lose an already-discovered species, a higher unlocked stage, or an unlocked achievement.
- Never crash when `app/google-services.json` is absent (graceful offline fallback).

## 3. Architecture & Data Model

### Firestore Document Path
`users/{uid}/progression/current` — **1 document per user** (~3–10 KB, well under Firestore's 1 MiB limit; 1 read + 1 write per sync).

```json
{
  "schemaVersion": 1,
  "revision": 42,
  "updatedAt": 1766000000000,
  "deviceId": "uuid-v4",
  "payloadSha256": "<64-hex>",
  "profile": {
    "coins": 1250,
    "equippedCan": "can_silver",
    "starterSpecies": "aloe",
    "freeSeedAvailable": false,
    "onboarded": true,
    "selectedHomeTreeId": 2
  },
  "unlockedSections": [1, 2],
  "plots": [{ "id": 1, "unlocked": true, "treeId": 1 }],
  "trees": [{ "id": 1, "speciesId": "aloe", "name": "Juicy aloe", "growthUnits": 403200000000, "..." : "..." }],
  "inventory": { "can_basic": 1, "can_silver": 1, "cherry": 2, "fertilizer": 3 },
  "collection": [
    { "speciesId": "aloe", "discoveredAt": 1765000000000, "highestStage": 6, "firstPlanted": 1765000000000, "firstMatured": 1766000000000, "flourished": 1 }
  ],
  "collectionRewards": [{ "id": "milestone_3", "at": 1766000000000, "sku": "badge_3" }],
  "achievements": [{ "id": "first_mature", "profileId": "local", "at": 1766000000000, "source": "TREE" }]
}
```

### Offline-First Conflict Resolution (`mergeProgressionSnapshots`)
1. **Monotonic unions (never lose progress):**
   - `collection` (`species_records`): union by `speciesId` taking `max(highestStage)`, `max(flourished)`, earliest non-zero `discoveredAt` / `firstPlanted` / `firstMatured`.
   - `achievements` & `collectionRewards`: union by `id` (keeping earliest `at`).
   - `unlockedSections` & `plots.unlocked`: union (`local.unlocked || remote.unlocked`).
   - Permanent watering cans in `inventory`: `max(localQty, remoteQty)`.
2. **State winner for mutable garden (`trees`, `plots.treeId`, `coins`, consumable `inventory`):**
   - Compare `(revision, updatedAt)`: higher `revision` (tie-break by `updatedAt`) wins by default (`SyncConflictStrategy.NEWEST_WINS`), while supporting explicit `PREFER_LOCAL` / `PREFER_REMOTE` overrides.
3. **Anti-clock-cheat safety on restore:**
   - Clearing `tree_anchor_wall` / `tree_anchor_elapsed` on cloud restore re-anchors cleanly on the target device without false tamper lockouts.

### Security Rules (`firestore.rules`)
- Authored via `firestore-rules-author` subagent.
- Strict owner-only access: `request.auth != null && request.auth.uid == uid`.
- Validates `schemaVersion == 1`, non-negative `revision`, `coins >= 0`, bounded array/map sizes (prevents abuse/exhaustion), and `keys().hasOnly(...)`.

## 4. Implementation Steps (Separate Plans)
1. **Step 1:** Shared KMP `ProgressionSnapshot`, JSON codec, SQLite extract/restore engine (preserving tasks/habits), and monotonic merge engine + unit tests.
2. **Step 2:** Firebase project & Firestore setup (`firebase.json`, `firestore.rules` via `firestore-rules-author`, edition detection, optional `google-services.json` wiring).
3. **Step 3:** `FirebaseGoogleAuthPort` (Credential Manager + Firebase Auth) & `FirestoreProgressionTransport` (`RemoteSyncTransportPort`) wired in `AppModule.kt` with offline fallback.
4. **Step 4:** Settings Cloud UI updates (sync summary, auto-sync on sign-in, manual sync), tests, compact APKs, `Small_Phone` verification, commit, push & release.
