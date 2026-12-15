# Step 1: Propagate Language Change Through `GameStorage.changes` & Add Regression Test

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fix the root cause where switching language (VI ↔ EN) leaves `TaskListViewModel` (and other `storage.changes` / `LiveDataVersion` ViewModels) displaying stale task titles in the previous language until a task mutation (e.g. Finish) triggers a refresh.

## Root Cause
- `TaskListViewModel` (and `TaskDetailViewModel`, `TaskTimerViewModel`, `FocusRuntimeViewModel`, `SettingsViewModel`) only call `refresh()` when `repository.changes` (`GameStorage.changes`) emits or when a write mutation occurs.
- `LiveDataVersion`-guarded ViewModels (`Garden`, `Shop`, `Achievements`, `Journal`, `Catalog`) only refresh when `refresh.revision` (`storage.changes.value`) changes.
- `BioNativeHost.kt` reacted to `AppLanguageController.activeLanguage` by calling `refresh()` without incrementing `storage.changes`, leaving `storage.changes` at the same revision so `TaskListViewModel` never re-read `repository.observeSnapshot()`.

## Files & Exact Changes

1. `shared/src/commonMain/kotlin/com/mamxanh/shared/data/GameStorage.kt`
   - Add `fun notifyLocaleChanged() = changed()` so locale changes bump `changes` and wake all `repository.changes` and `LiveDataVersion.revision` observers.

2. `app/src/main/java/com/mamxanh/app/presentation/bio/BioNativeHost.kt`
   - Track `var previousLanguage by remember { mutableStateOf(activeLanguage) }`.
   - In `LaunchedEffect(activeLanguage, storage)`, when `previousLanguage != activeLanguage`, update `previousLanguage = activeLanguage` and call `storage.notifyLocaleChanged()`.

3. `app/src/test/java/com/mamxanh/app/LanguageRefreshTaskListTest.kt` (new unit test)
   - Verify that when `TaskListViewModel` observes a `TaskRepository` backed by `storage.changes`, switching `AppText.language` VI → EN and calling `notifyLocaleChanged()` updates all template task titles in `TaskListViewModel.state.value.items` immediately (without needing to click Finish), and switching EN → VI updates them back immediately.

## Checklist

- [x] **1.1:** Add `notifyLocaleChanged()` to `GameStorage.kt`.
- [x] **1.2:** Update `BioNativeHost.kt` `LaunchedEffect(activeLanguage, storage)` to invoke `storage.notifyLocaleChanged()` when language changes.
- [x] **1.3:** Add regression unit test `LanguageRefreshTaskListTest.kt` covering VI → EN and EN → VI live refresh on `TaskListViewModel`.
