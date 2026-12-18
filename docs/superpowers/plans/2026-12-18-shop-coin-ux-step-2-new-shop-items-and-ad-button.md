# Shop, Coin & UX Upgrade — Step 2: Growth Elixir, Stackable Sunlight Dew & Shop Modal Buttons

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:**
1. Add 2 high-priced care items to the Shop with custom painterly matted PNG art:
   - **Growth Elixir** (`growth_elixir`, `1200` coins): instantly advances a growing plant by **+1 full stage**, usable repeatedly until max stage (`MATURE`).
   - **Sunlight Dew** (`sunlight_dew`, `600` coins, `6h` duration): stackable growth booster adding **`+1.1×`** (`+1100` rate units/ms) per active stack, stacking both with itself and with active fertilizer (e.g. `1.35× + 1.1× + 1.1× = 3.55×`), plus a daily **Watch Ads (`3/3`)** option in the Shop modal.
2. Remove the **Cancel** button from the Shop purchase modal (`ShopCheckoutActions.kt`):
   - Coin-only items show only the **Buy** button (seeds keep **Buy & Plant** + **Buy**).
   - Ad-eligible items (`sunlight_dew`) show a **white** `Watch Ads (3/3)` button on the left (clickable no-op for now; grays out when `0/3`) and **Buy** on the right.

**Architecture:**
- **Assets:** Matte `growth_elixir` and `sunlight_dew` generated JPGs onto transparent 384×384 PNGs in `core-ui/src/main/assets/shop_items/{growth_elixir,sunlight_dew}.png` and register both IDs in `BioShopItemArtwork.kt`.
- **Shared Engine:**
  - `TreeLifecycle.kt`: add `GROWTH_ELIXIR_ID`, `SUNLIGHT_DEW_ID`, `SUNLIGHT_DEW_PRICE = 600`, `GROWTH_ELIXIR_PRICE = 1200`, `SUNLIGHT_DEW_RATE_ADD = 1100L`, `SUNLIGHT_DEW_HOURS = 6`, append both to `careProducts`, and add `activeBoosterCount` / `boosterEndsAt` to `TreeStatus`.
  - `TreeSimulation.kt`: add `boosterEndsAt: List<Long> = emptyList()` to `TreeSimulation`; add `activeBoosters * SUNLIGHT_DEW_RATE_ADD` to `rate` in `simulateTree()` and include each active booster expiration in `end` step boundaries.
  - `TreeLifecycleEngine.kt` + `GameDatabase.kt` + `SqlGameDatabase.kt` + `TreeRepository`: persist per-tree booster stacks in `meta` (`boosters_<treeId>`) and implement `applyGrowthElixir(treeId)` (instant +1 stage jump until max stage) and `applySunlightDew(treeId)` (stackable +1.1× for 6h).
- **UI:**
  - `ShopCheckoutActions.kt`: remove Cancel button; add white `Watch Ads (3/3)` left button for `sunlight_dew` (clickable no-op, disabled/gray when `0/3`).
  - `BioTreeScreen.kt` + `BioLiveTreeContent.kt` + `TreeViewModel.kt`: display Growth Elixir & Sunlight Dew cards in the Tree Care tab so players can use them on growing plants (showing active stack count & countdown for Sunlight Dew).

---

### Task 1: Matte & Register New Shop Item Artwork
- [x] **1.1** Matte `growth_elixir_icon_*.jpg` and `sunlight_dew_icon_*.jpg` to clean transparent 384×384 PNGs at `core-ui/src/main/assets/shop_items/growth_elixir.png` and `sunlight_dew.png`; visually inspect both PNGs.
- [x] **1.2** Register `"growth_elixir"` and `"sunlight_dew"` in `BioShopItemArtwork.kt`.

### Task 2: Shared Engine for Growth Elixir (+1 Stage) & Stackable Sunlight Dew (+1.1×)
- [x] **2.1** Add constants, `careProducts` entries, and `TreeStatus` booster fields in `TreeLifecycle.kt`.
- [x] **2.2** Update `TreeSimulation.kt` (`boosterEndsAt: List<Long>`, additive `+1100L` per stack, exact stack-end stepping) and `TreeLifecycleEngine.kt` (`applyGrowthElixir(id)`, `applySunlightDew(id)`, `boosters_<id>` persistence).
- [x] **2.3** Wire `applyGrowthElixir` and `applySunlightDew` through `SqlGameDatabase`, `TreeScreenState`, `BioLiveTreeContent`, and `BioTreeScreen`.
- [x] **2.4** Add unit tests in `FertilizerGrowthSpeedTest.kt` and `AntiClockCheatTest.kt` proving `1.35× + 1.1× + 1.1× = 3.55×` growth speed and +1 stage jump until `MATURE`.

### Task 3: Shop Purchase Modal Buttons (Remove Cancel, Add White Watch Ads 3/3)
- [x] **3.1** Update `ShopCheckoutActions.kt` to remove the Cancel button on non-seed items, and render a white left `Watch Ads (3/3)` button (grays out at `0/3`, clickable no-op for `sunlight_dew`) alongside the primary **Buy** button.
- [x] **3.2** Update `BioPurchaseDetails.kt` so `growth_elixir` and `sunlight_dew` show accurate names, prices, and descriptions in the Shop purchase modal.
