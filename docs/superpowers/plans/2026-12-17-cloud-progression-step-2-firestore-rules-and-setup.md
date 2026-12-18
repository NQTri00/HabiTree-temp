# Cloud Progression Sync — Step 2: Firebase Project, Firestore Edition & Security Rules

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Provision/verify the Firebase project and Cloud Firestore database edition, author hardened owner-only `firestore.rules` (via the mandatory `firestore-rules-author` subagent), and configure optional `google-services` Gradle wiring so builds succeed even when `app/google-services.json` is absent.

**Architecture:**
- Follow `firebase-basics`, `firebase-firestore`, and `firebase-auth-basics` skills.
- Delegate `firestore.rules` authoring to the `firestore-rules-author` subagent (strict `request.auth.uid == uid`, `schemaVersion == 1`, bounded payload/array sizes, `hasOnly` field allowlist).
- Wire `com.google.gms.google-services` plugin conditionally in `app/build.gradle.kts` (`if (file("google-services.json").exists()) apply(...)`) so local/CI builds without credentials never break.

**Spec:** `docs/superpowers/specs/2026-12-17-cloud-progression-sync-design.md`

---

### Task 1: Firebase CLI Check & Firestore Edition Detection
- [ ] **1.1** Check Firebase CLI availability (`npx -y firebase-tools@latest --version`) and active project / Firestore databases (`firestore:databases:list`). If not logged in or no project exists, document exact 3-command setup for the user and keep `app/google-services.json` optional.
- [ ] **1.2** Create `firebase.json` pointing to `firestore.rules` and `firestore.indexes.json`.

### Task 2: Author & Audit `firestore.rules`
- [ ] **2.1** Delegate `firestore.rules` authoring to the `firestore-rules-author` subagent for `users/{uid}/progression/current` (owner-only read/write, schema validation, size/count bounds, default deny everything else).
- [ ] **2.2** Review generated `firestore.rules` against `firebase-security-rules-auditor` checklist (no privilege escalation, create vs update parity, type/range checks, `hasOnly`).

### Task 3: Conditional Gradle Firebase Dependencies
- [ ] **3.1** Add Firebase BoM (`firebase-auth`, `firebase-firestore`) + AndroidX Credential Manager (`credentials`, `credentials-play-services-auth`, `googleid`) to `gradle/libs.versions.toml` and `app/build.gradle.kts`, with conditional `google-services` plugin application when `app/google-services.json` is present.
- [ ] **3.2** Run `:app:compileDebugKotlin --no-daemon` to verify clean compilation with or without `app/google-services.json`.
