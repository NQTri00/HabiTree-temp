# Step 7: Real-Time Language Switching Without Dark Screen Flash — Plan

> **For agentic workers:** REQUIRED SUB-SKILL: `using-superpowers`, `systematic-debugging`, `writing-plans`, `executing-plans`, `verification-before-completion`.

**Goal:** Make language switching update the entire UI instantaneously in real time with ZERO black/dark screen flash (no Activity recreation).

## Root Cause
`AppLanguageController.select(context, tag)` called `LocaleManager.applicationLocales = ...` (API 33+) or `activity(context)?.recreate()` (API < 33), both of which destroy and recreate `MainActivity`, causing a visible black window flash.

## Checklist

- [x] **7.1 (`core-ui/src/main/java/com/mamxanh/app/core/components/localization/AppLanguageController.kt`):**
  - Add Compose observable `var activeLanguage by mutableStateOf(AppLanguage.Vietnamese)` synced in `wrap(context)` and updated in `select(context, tag)` alongside SharedPreferences + `AppText.language` + `Locale.setDefault(...)` WITHOUT recreating the Activity.
  - Add `LocalizedContextWrapper(base: Context, private val localized: Context) : ContextWrapper(base)` overriding `getResources()` and `getAssets()` so `LocalContext.current` serves live localized resources while still unwrapping to `MainActivity`.
  - Add `@Composable fun ProvideAppLanguage(content: @Composable () -> Unit)` providing `LocalContext` and `LocalConfiguration` keyed on `activeLanguage`.
- [x] **7.2 (`app/src/main/java/com/mamxanh/app/presentation/ui/MamXanhApp.kt` & `BioNativeHost.kt`):** Wrap `MamXanhApp` content in `ProvideAppLanguage { ... }`, and trigger `refresh()` when `AppLanguageController.activeLanguage` changes so all KMP/SQL-backed labels (tasks, plants, timelines, achievements) refresh immediately in real time!
