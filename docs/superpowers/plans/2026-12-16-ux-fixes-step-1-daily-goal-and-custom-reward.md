# Step 1: Daily 5-Task Progress Bar & Custom Task Coin Reward (0..50)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix the task screen progress bar so it tracks `completed/5` (including `10/5` if user completes more) with today's reward claimable at `5/5`, and let users set a custom coin reward `0 <= n <= 50` when adding/editing their own task (clamping `> 50` to `50` and stripping leading zeros like `03` -> `3`).

## Files & Exact Changes

1. `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/PhaseOneEngine.kt`
   - Set daily clear target `DAILY_CLEAR_TARGET = 5`.
   - In `snapshot()`: report `eligible = DAILY_CLEAR_TARGET` (`5`) and `completed = COUNT(*) FROM occurrences WHERE date=?` so the bar shows `0/5`, `5/5`, `10/5`, etc.
   - In `clearEligible(date)`: require `plans.cleared == 0` AND `COUNT(*) FROM occurrences WHERE date=? >= DAILY_CLEAR_TARGET` so today's reward unlocks at `5/5` (or higher).
   - Ensure `save(...)` persists `c.reward` (user-chosen `0..50` or default) into `tasks.reward`, and `config(row)` reads `row.int(4)` back into `TaskConfig.customReward`.

2. `shared/src/commonMain/kotlin/com/mamxanh/shared/model/TaskModels.kt` & `tasks/domain/src/main/kotlin/com/mamxanh/app/feature/tasks/domain/model/TaskConfig.kt` & `tasks/data/.../TaskDataModule.kt`
   - Add `val customReward: Int? = null` to `TaskConfig`; compute `reward = customReward?.coerceIn(0, 50) ?: defaultReward`.

3. `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/ui/form/` (`TaskFormField`, `TaskFormScreen.kt`, `TaskFormViewModel.kt`, `TaskFormState.kt`, `TaskConfigFromDraft.kt`)
   - Add `TaskFormField.Reward` (`"reward"`) and `normalizeCustomTaskReward(raw: String): Int` (digits only, leading zeros stripped so `"03"` -> `3`, clamped to `0..50`).
   - Add numeric reward input field (`0–50`) in `TaskFormScreen.kt` that normalizes on focus lost and on Save.

4. `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/ui/list/TaskListScreen.kt`
   - Clamp `BioProgress` fraction to `0f..1f` so `10/5` renders a full 100% bar cleanly.

## Checklist

- [x] **1.1:** Update `PhaseOneEngine.kt` daily target (`5`), `completed` count, and `clearEligible` (`>= 5`).
- [x] **1.2:** Add `customReward: Int?` to `TaskConfig` across `shared`, `tasks/domain`, `tasks/data`, and `PhaseOneEngine.kt`.
- [x] **1.3:** Add `TaskFormField.Reward`, `normalizeCustomTaskReward`, and the editable 0–50 reward field in `TaskFormScreen.kt` + `TaskFormViewModel.kt`.
- [x] **1.4:** Clamp `BioProgress` in `TaskListScreen.kt` to `0f..1f`.
