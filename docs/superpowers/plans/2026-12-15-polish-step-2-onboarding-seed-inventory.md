# Step 2: Match Onboarding Chosen Plant With First Inventory Seed — Plan

> **For agentic workers:** REQUIRED SUB-SKILL: `using-superpowers`, `systematic-debugging`, `writing-plans`, `executing-plans`, `verification-before-completion`.

**Goal:** Ensure the plant seed chosen during onboarding (`snake`, `aloe`, or `lavender`) is the exact starter seed present in the player's inventory.

## Root Cause
`GameSchema.kt:25` inserts `'snake'` into `inventory`, while `GameSchema.kt:154` checked `SELECT quantity FROM inventory WHERE item='succulent'` to set `free_seed_available`, leaving `free_seed_available = '0'`. Consequently, `EngagementEngine.kt:134` never swapped the starter seed for `a.seed`.

## Checklist

- [x] **2.1 (`shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/GameSchema.kt`):** Update `phaseTwo` starter check (`species_id IN ('snake','succulent')` and `inventory.item IN ('snake','succulent')`) so fresh installs set `free_seed_available = '1'`.
- [x] **2.2 (`shared/src/commonMain/kotlin/com/mamxanh/shared/data/sql/EngagementEngine.kt`):** When onboarding finishes (`!a.skip`) with `free_seed_available == "1"` and 0 trees, decrement the existing starter seed (`snake` or `succulent`), add 1 of `a.seed`, clean up 0-quantity rows, and store `starter_species = a.seed`.
- [x] **2.3 (Verification):** Verified `GameSchema.kt` `phaseTwo` checks `IN ('snake', 'succulent')` and `EngagementEngine.kt` swaps starter seed (`snake`/`succulent`) for `a.seed`, removes 0-qty row, and updates `starter_species` (`:shared:testAndroidHostTest` + `:app:assembleDebug` + `:app:assembleFullAccess` passed).
