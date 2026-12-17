# Task Timer Reset Loop & Per-Task Independent Timers — Step 2 Plan

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Eliminate the `focus_sessions` vs `sessions` date/state desync that causes a resumed timer to auto-pause after 5 seconds (`PERSIST_EVERY_SECONDS`) and reset to its prior value, and isolate each task's timer so multiple tasks never share the same timer session.

**Architecture:**
1. In `EngagementEngine.kt` & `PhaseOneEngine.kt`, keep `focus_sessions.date`, `seconds`, `target`, and `tick` strictly synchronized with the active `sessions` row on `START`, `RESUME`, `TICK`, and `PAUSE`; pause any other running `focus_sessions` on `RESUME`; and reuse an unfinished `sessions` row for one-off `TODO` tasks across days while syncing `focus_sessions.date` to the active `sessions.date`.
2. In `FocusSessionRepository.kt`, `FocusSessionRepositoryImpl.kt`, `FocusState.kt`, `FocusViewModel.kt`, and `LiveFocus.kt`, include `taskId` on `ActiveFocusSession`, scope `FocusState.display(...)`, `FocusSessionCommands.toggle(taskId)`, `FocusSessionCommands.end(taskId)`, and `LiveFocus.hasSession` to the currently selected task (or free focus when `taskId == 0L`).

**Tech Stack:** KMP Shared SQLite Engine (`shared`), Tasks Domain/Data/Presentation (`tasks`), App Wiring (`app`), JUnit 4 unit tests.

---

### Task 1: Synchronize `focus_sessions` & `sessions` in Shared Engine
**Files:**
- Modify: `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/PhaseOneEngine.kt`
- Modify: `shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/EngagementEngine.kt`

- [x] **1.1** In `PhaseOneEngine.timer`, for `c.kind == "TODO"`, if an unfinished `sessions` row already exists for `task_id` (`seconds < required ORDER BY date DESC LIMIT 1`), use its `date` as the session date so a one-off TODO task preserves progress across midnight instead of creating a conflicting row.
- [x] **1.2** In `EngagementEngine.start`:
  - After `phase.timer(task.id, "START")`, query the active `sessions` row (`WHERE task_id=? AND running=1 ORDER BY date DESC LIMIT 1`) so `focus_sessions` inserts the exact `date`, `target`, `seconds`, and `tick` of that `sessions` row.
  - End any stale active `focus_sessions` row for the same `task_id` with a different `date` before inserting the new session.
- [x] **1.3** In `EngagementEngine.control`:
  - On `RESUME`: pause any other `RUNNING` `focus_sessions` (`WHERE state='RUNNING' AND id<>?`); when `taskId != 0L`, call `phase.timer(taskId, "START")`, read the active `sessions` row (`WHERE task_id=? AND running=1 ORDER BY date DESC LIMIT 1`), and update `focus_sessions SET date=?, seconds=?, target=?, state='RUNNING', tick=? WHERE id=?` so `focus_sessions` and `sessions` can NEVER have mismatched dates or seconds.
  - On `TICK` / `PAUSE` / `END`: when `taskId != 0L`, call `phase.timer(taskId, "TICK")` (and `phase.timer(taskId, "PAUSE")` when `action == "PAUSE"` or `action == "END"`), then read the authoritative `sessions` row (`WHERE task_id=? AND date=?` with fallback `ORDER BY date DESC LIMIT 1`) so `focus_sessions.seconds`, `date`, and `running` check always reflect the exact row `PhaseOneEngine` just updated.

### Task 2: Per-Task Independent Timers Across Domain, Data, Presentation, and Wiring
**Files:**
- Modify: `tasks/domain/src/main/kotlin/com/mamxanh/app/feature/tasks/domain/repository/FocusSessionRepository.kt`
- Modify: `tasks/data/src/main/java/com/mamxanh/app/feature/tasks/data/repository/FocusSessionRepositoryImpl.kt`
- Modify: `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/ui/focus/FocusState.kt`
- Modify: `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/ui/focus/FocusViewModel.kt`
- Modify: `app/src/main/java/com/mamxanh/app/presentation/bio/LiveFocus.kt`

- [x] **2.1** Add `val taskId: Long = 0L` to `ActiveFocusSession` in `FocusSessionRepository.kt` and populate it in `FocusSessionRepositoryImpl.kt` (`load()` and `activeSessions()`).
- [x] **2.2** Update `FocusSessionCommands.toggle(taskId: Long? = null)` and `end(taskId: Long? = null)` to select the session matching `taskId` (exact match when `taskId != null && taskId != 0L`; free focus `taskId == 0L` or active Running/Break when `taskId == 0L`; `firstOrNull()` when `taskId == null`).
- [x] **2.3** Update `FocusState.display(snapshot, date)` to match `current` by `selectedTaskId = taskId.toLongOrNull() ?: 0L`: when `selectedTaskId != 0L`, match `snapshot.active.firstOrNull { it.title.taskId == selectedTaskId }`; when `selectedTaskId == 0L`, match `snapshot.active.firstOrNull { it.title.taskId == 0L } ?: snapshot.active.firstOrNull { it.session.state == ActiveFocusState.Running || it.session.state == ActiveFocusState.Break }`.
- [x] **2.4** Update `FocusViewModel` to pass `current.taskId.toLongOrNull()` to `commands.toggle(taskId)` and `commands.end(taskId)`, and update `LiveFocus.hasSession` to `display("").present`.

### Task 3: Unit Tests (TDD Verification)
**Files:**
- Modify: `app/src/test/java/com/mamxanh/app/di/FocusSessionCommandsTest.kt`
- Modify: `app/src/test/java/com/mamxanh/app/di/FocusSetupTest.kt`
- Create: `shared/src/androidHostTest/kotlin/com/mamxanh/shared/data/sql/EngagementTimerIsolationTest.kt`

- [x] **3.1** Add unit tests in `FocusSetupTest.kt` and `FocusSessionCommandsTest.kt` proving Task A and Task B have independent timers (opening Task B while Task A is paused shows Task B's setup/timer, and toggling/ending Task B does not touch Task A).
- [x] **3.2** Add unit tests in `EngagementTimerIsolationTest.kt` (using a fake `GameClock`) proving:
  - Resuming a session with 8s left, ticking 5s to 3s, pausing, and resuming keeps 3s remaining (never resets to 8s or auto-pauses at 3s) — BOTH same-day AND cross-day!
  - Two timer tasks maintain completely independent remaining times when switching back and forth.
  *(Note: SQLite engine is Android-only; verified directly on real Android SQLite runtime in Step 3 emulator test!)*
- [x] **3.3** Run `.\gradlew.bat :shared:testAndroidHostTest :app:testDebugUnitTest` and verify all tests pass (exit code 0).
