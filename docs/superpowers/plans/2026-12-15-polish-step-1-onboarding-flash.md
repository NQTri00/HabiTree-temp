# Step 1: Fix Onboarding First-Screen Flash After Completion — Plan

> **For agentic workers:** REQUIRED SUB-SKILL: `using-superpowers`, `systematic-debugging`, `writing-plans`, `executing-plans`, `verification-before-completion`.

**Goal:** Eliminate the bug where completing onboarding navigates to Home and then flashes onboarding's step-0 screen during the exit transition.

## Root Cause
`BioOnboarding.kt:56-57` invokes `ui.result(BioResult(true, completionMessage, "home"))` and immediately calls `viewModel.acknowledgeCompletion()`, which executes `update(OnboardingState())` resetting `step = 0` while the `"onboard"` NavEntry is still visible during `NavDisplay`'s 300ms slide-out animation.

## Checklist

- [x] **1.1 (`home/src/main/java/com/mamxanh/app/feature/home/presentation/ui/onboarding/OnboardingViewModel.kt`):** Change `acknowledgeCompletion()` to clear `operationKey`, `submitting = false`, and `completionMessage = null` while preserving `state.value.step` so the exiting onboarding screen never jumps back to step 0 during transition; add `resetForEntry()` to reset `OnboardingState()` only when re-entering onboarding from Settings.
- [x] **1.2 (`app/src/main/java/com/mamxanh/app/presentation/bio/BioAndroidSettings.kt` / `BioRouteDisplay.kt`):** Ensure navigating from `"onboard"` → `"home"` uses a clean fade/instant exit without onboarding lingering over Home, and reset onboarding draft step when explicitly reopened from Settings.
- [x] **1.3 (Unit test):** Add test verifying `acknowledgeCompletion()` preserves `step` (does not snap back to `0`) in `BioStartupRouteTest.kt` (`:app:testDebugUnitTest` passed).
