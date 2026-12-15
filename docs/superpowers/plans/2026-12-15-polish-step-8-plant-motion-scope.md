# Step 8: Restrict Plant Motion to Home, Collection Book, and Plant Detail — Plan

> **For agentic workers:** REQUIRED SUB-SKILL: `using-superpowers`, `writing-plans`, `executing-plans`, `verification-before-completion`.

**Goal:** Verify and enforce that plants ONLY animate on Home, Collection Book (`SpeciesScreen`), and Plant Detail (`TreeHero`), and NEVER animate in Garden (or Shop/Inventory/Onboarding/modals) to reduce compute.

## Checklist

- [x] **8.1:** Audit every `BioPlant(...)` and `MattedGrowthPlantArtwork(...)` call site across Android and verify:
  - `TreeHero.kt` (Home + Plant Detail): `animated = true`
  - `SpeciesScreen.kt` (Collection Book hero): `animated = true`
  - `BioGardenScreen.kt` (Garden): `animated = false`
  - All other call sites (Encyclopedia grid, Shop, Inventory, Seed Picker, Planting Form, Onboarding): `animated = false` (default).
- [x] **8.2:** Verify Web (`E:\Workspace\mamxanh-redesign\app.js` & `bio.js`): `bioHero()` (Home + Tree Detail) uses `<canvas class="bio-plant-canvas">`, `speciesPage()` (Collection Book hero) uses static `<img>` on web (Android `SpeciesScreen` animates when discovered), and `plotCard()` (Garden) uses static `<img>`.
