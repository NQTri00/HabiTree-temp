# Step 5: Fix Vietnamese Tasks & Plants Leaking in English Mode — Plan

> **For agentic workers:** REQUIRED SUB-SKILL: `using-superpowers`, `systematic-debugging`, `writing-plans`, `executing-plans`, `verification-before-completion`.

**Goal:** Eliminate every case where built-in/onboarding tasks, default plant names, or timeline/memory/focus entries remain in Vietnamese while the app is in English mode, without altering user-authored custom titles or nicknames.

## Root Causes
1. `GameSchema.kt` seeded tasks and `EngagementEngine.copyTemplates()` onboarding tasks persist `title` in Vietnamese at creation time and are read raw in `PhaseOneEngine.config(r)`, `TaskOccurrence`, and `EngagementEngine.FocusSession`.
2. `AppText.history(value)` only called `builtIn(captured)` for `CopyBoSuuTam0C3b9c2`, leaving plant names and task titles untranslated in all other timeline/memory patterns (`SOLD · `, `REMOVED · `, planting, maturity, task completions).
3. `StatsDataModule.kt` passed raw `WeeklyReview.consistent` / `improve` category keys without `AppText.category(...)`.

## Checklist

- [x] **5.1 (`shared/.../localization/AppText.kt`):** Add `AppText.taskTitle(savedTitle: String): String = builtIn(savedTitle)` and update `AppText.history(value)` to translate ALL captured slots and `SOLD · ` / `REMOVED · ` payloads through `builtIn(...)`.
- [x] **5.2 (`shared/.../sql/PhaseOneEngine.kt` & `EngagementEngine.kt`):** Localize task titles (`AppText.taskTitle(...)`) in `config(r)`, `TaskOccurrence`, and `FocusSession`.
- [x] **5.3 (`stats/data/.../StatsDataModule.kt`):** Localize `WeeklyJournalReview.consistent` and `improve` via `AppText.category(...)`.
- [x] **5.4 (Unit tests):** Add tests in `shared/.../AppTextTest.kt` verifying Vietnamese onboarding tasks, seeded tasks, and timeline entries with Vietnamese plant/task names all translate to English while custom user titles/nicknames stay untouched.
