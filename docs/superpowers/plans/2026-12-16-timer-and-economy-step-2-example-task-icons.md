# Step 2: Update Example/Template Task Icons to Distinct Category Icons

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the hardcoded `"leaf"` icon in example/template task rows (`TaskTemplatesScreen.kt`) with the same distinct category icon mapping used by `TaskListRow` (`clock` for timer tasks, otherwise `health` / `book` / `lifestyle` / `housework` / `personal`).

## Files & Exact Changes
1. `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/ui/list/TaskListScreen.kt`
   - Extract `internal fun taskCategoryIcon(category: String, timer: Boolean): String` (returns `"clock"` if `timer`, else maps canonical category to `"health"`, `"book"`, `"lifestyle"`, `"housework"`, `"personal"`).
2. `tasks/src/main/java/com/mamxanh/app/feature/tasks/presentation/ui/templates/TaskTemplatesScreen.kt`
   - Line 52: Replace `Bi(if (t.timer)"clock"else "leaf", size = AppIcons.SIZE_20)` with `Bi(taskCategoryIcon(t.category, t.timer), size = AppIcons.SIZE_20)`.

## Checklist
- [x] **2.1:** Extract `taskCategoryIcon(category, timer)` in `TaskListScreen.kt`.
- [x] **2.2:** Use `taskCategoryIcon(t.category, t.timer)` in `TaskTemplatesScreen.kt`.
