# Step 4: Add Language Switch in Top Right of Onboarding — Plan

> **For agentic workers:** REQUIRED SUB-SKILL: `using-superpowers`, `writing-plans`, `executing-plans`, `verification-before-completion`.

**Goal:** Add a clean `VI / EN` language switch button in the top-right corner of the Onboarding header on both Web (`E:\Workspace\mamxanh-redesign`) and Android (`E:\Workspace\thuc-tap-sinh`) so users can switch languages immediately during onboarding.

## Checklist

- [x] **4.1 (Web — `E:\Workspace\mamxanh-redesign\bio.js` & `bio-theme.css`):** Render a compact `VI / EN` toggle pill in `#topbar` right when `route === 'onboard'`, wired to toggle `state.language` and re-render immediately. Package via `package-html.py`.
- [x] **4.2 (Android — `core-ui/.../BioComponents.kt` & `app/.../BioApplication.kt`):** Add optional `trailing: (@Composable () -> Unit)? = null` parameter to `BioHeader` and render a compact botanical `VI / EN` pill button on `ui.route == "onboard"` that calls `AppLanguageController.select(context, nextTag)`.
