# Step 6: Botanical Styled Date Picker Dialog — Plan

> **For agentic workers:** REQUIRED SUB-SKILL: `using-superpowers`, `writing-plans`, `executing-plans`, `verification-before-completion`.

**Goal:** Replace the default Android framework `android.app.DatePickerDialog` in `BioDateField` with a custom botanical HabiTree-styled Compose `BioDatePickerDialog` matching `BioTimePickerDialog`.

## Checklist

- [x] **6.1 (`core-ui/src/main/java/com/mamxanh/app/core/components/design/BioDateInputs.kt`):** Replace `android.app.DatePickerDialog` in `BioDateField` with `@OptIn(ExperimentalMaterial3Api::class) private fun BioDatePickerDialog(...)` using Material3 `DatePicker` themed via `DatePickerDefaults.colors(...)` (`bp.bg`, `bp.surface`, `bp.soft`, `bp.accent`, `bp.deep`, `bp.ink`, `bp.muted`, `bp.line`), `SelectableDates` for `futureOnly`, rounded `bioShape(AppRadii.VALUE_26)` container, and `BioTextAction` (Clear when `!futureOnly`) + `BioButton` (Cancel / Confirm).
