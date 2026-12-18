# Cloud Progression Sync — Step 3: Firebase Auth & Firestore Sync Transport

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Implement `FirebaseGoogleAuthPort` (Google Sign-In via Credential Manager → Firebase Auth) and `FirestoreProgressionTransport` (`RemoteSyncTransportPort` syncing `users/{uid}/progression/current` via `ProgressionSnapshotEngine` + `mergeProgressionSnapshots`), and wire them into `AppModule.kt` with safe offline fallback.

**Architecture:**
- `FirebaseGoogleAuthPort.kt` in `:app` implements `GoogleAuthPort` from `:core-data`, checking `FirebaseApp.getApps(context).isNotEmpty()` so missing `google-services.json` returns a friendly offline error instead of crashing.
- `FirestoreProgressionTransport.kt` in `:app` implements `RemoteSyncTransportPort`:
  1. Exports local `ProgressionSnapshot` from SQLite via `GameDatabase.exportProgression(deviceId)`.
  2. Fetches `users/{uid}/progression/current` from Firestore (handling first-time empty doc).
  3. Merges local + remote via `mergeProgressionSnapshots(local, remote, strategy)`.
  4. Writes merged snapshot back to Firestore (with `revision + 1`) and applies merged snapshot to local SQLite (leaving tasks/habits untouched).
  5. Persists `cloud_last_sync_at` and `cloud_last_revision` in `meta`.
- `AppModule.kt` wires both ports into `OfflineFirstAuthRepository` and `OfflineFirstCloudSyncRepository`.

**Spec:** `docs/superpowers/specs/2026-12-17-cloud-progression-sync-design.md`

---

### Task 1: Implement Auth & Firestore Transport Adapters
**Files:**
- Create: `app/src/main/java/com/mamxanh/app/cloud/FirebaseGoogleAuthPort.kt`
- Create: `app/src/main/java/com/mamxanh/app/cloud/FirestoreProgressionTransport.kt`
- Modify: `app/src/main/java/com/mamxanh/app/di/AppModule.kt`

- [ ] **1.1** Create `FirebaseGoogleAuthPort.kt` implementing `GoogleAuthPort` (restores existing `FirebaseAuth.currentUser` session on startup, signs in via Credential Manager + `GoogleAuthProvider`, signs out cleanly, degrades safely when Firebase is unconfigured).
- [ ] **1.2** Create `FirestoreProgressionTransport.kt` implementing `RemoteSyncTransportPort` (read → `mergeProgressionSnapshots` → write → `applyProgression`, with network error mapping to `RepositoryResult.Error`).
- [ ] **1.3** Wire `FirebaseGoogleAuthPort` and `FirestoreProgressionTransport` in `AppModule.kt` (including `onGuestUpgraded` hook to trigger initial progression sync right after Google Sign-In).
- [ ] **1.4** Write unit tests in `app/src/test/java/com/mamxanh/app/cloud/CloudProgressionSyncTest.kt` verifying offline fallback, first-upload sync, two-device monotonic merge sync, and tasks/habits preservation.
- [ ] **1.5** Run `:app:testDebugUnitTest --no-daemon` and confirm all tests pass.
