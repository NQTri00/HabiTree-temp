# Shop, Coin & UX Upgrade — Step 3: Standalone Coin Store Screen (USD Bundles & Watch Ads)

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Add a `+` action inside the top-right coin pill that opens a dedicated standalone **Coin Store** screen with NO bottom navigation bar (close/back only), featuring a **Watch Ads for Coins** (`+50` coins, `3/3` white button) card and 4 USD (`$`) coin bundles with custom painterly artwork (`coin_pack_ads`, `coin_pack_1..4`), all clickable no-ops for now.

**Architecture:**
- `shop/src/main/java/com/mamxanh/app/feature/shop/presentation/ui/shop/CoinStoreScreen.kt`: standalone full-screen composable with its own top bar (Close/Back button, title, compact coin balance pill), `Watch Ads` reward card (`+50` coins, `Watch Ads (3/3)` white button), and 2-column USD bundle grid (`$0.99`, `$2.99`, `$5.99`, `$12.99`), using `BioShopItemArtwork("coin_pack_*")` and `BioCoinAmount`.
- `app/src/main/java/com/mamxanh/app/presentation/bio/BioApplication.kt`: pass `onOpenCoinStore = { coinStoreOpen = true }` to `BioHeader` and render `CoinStoreScreen` as a full-screen overlay (covering bottom nav, handling system Back via `BackHandler`).

---

### Task 1: Build Standalone `CoinStoreScreen`
- [x] **1.1** Create `shop/src/main/java/com/mamxanh/app/feature/shop/presentation/ui/shop/CoinStoreScreen.kt` with Watch Ads for Coins card and 4 USD coin bundle cards (`$0.99`, `$2.99`, `$5.99`, `$12.99`), all clickable no-ops.

### Task 2: Wire `+` Button on Top-Right Coin Pill in `BioApplication.kt`
- [x] **2.1** Pass `onOpenCoinStore = { coinStoreOpen = true }` to `BioHeader` in `BioApplication.kt` and render `CoinStoreScreen` full-screen with `BackHandler` and no bottom navigation bar.
