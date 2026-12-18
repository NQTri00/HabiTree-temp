# Shop, Coin & UX Upgrade — Step 1: Default English, Compact Coins (`x,xxk/M/B`) & Shop Coin Icons

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Switch the app's default language to English, add shared compact coin formatting (`formatCompactCoins`: plain `< 100_000`, `x,xxk` / `x,xxM` / `x,xxB` / `x,xxT` at threshold) across all coin displays, and replace `"coin"` / `"xu"` text in Shop cards and Shop purchase modals with the coin icon.

**Architecture:**
1. **Default English:**
   - `shared/src/commonMain/kotlin/com/mamxanh/shared/localization/AppText.kt`: change default `var language: AppLanguage = AppLanguage.English`.
   - `core-ui/src/main/java/com/mamxanh/app/core/components/localization/AppLanguageController.kt`: default to `AppLanguage.English.tag` when no saved language exists (ignoring Vietnamese fallback unless explicitly selected).
2. **Compact Coin Formatting (`formatCompactCoins`):**
   - Create `core-ui/src/main/java/com/mamxanh/app/core/components/design/BioCoinFormat.kt` with `formatCompactCoins(amount: Long): String` (and `Int` overload):
     - `< 100_000` → plain integer (`"99999"`)
     - `100_000 .. 999_999` → `x,xxk` (e.g. `100_000` → `"100,00k"`, `125_400` → `"125,40k"`)
     - `1_000_000 .. 999_999_999` → `x,xxM` (e.g. `1_000_000` → `"1,00M"`, `100_000_000` → `"100,00M"`)
     - `1_000_000_000 .. 999_999_999_999` → `x,xxB` (e.g. `1_500_000_000` → `"1,50B"`)
     - `>= 1_000_000_000_000` → `x,xxT`
   - Create `BioCoinAmount(amount: Long, ...)` composable rendering `Bi("coin", ...)` + `Bt(formatCompactCoins(amount), ...)` for reuse across Shop cards, Purchase modal, and Top Bar.
3. **Shop Coin Icon Prices & Top Bar:**
   - `core-ui/src/main/java/com/mamxanh/app/core/components/design/BioComponents.kt`: use `formatCompactCoins(coins)` in the top-bar coin pill.
   - `core-ui/src/main/java/com/mamxanh/app/core/components/design/BioProductCards.kt`: render `BioCoinAmount(item.price)` with coin icon instead of `copy_0_xu_09a365` (`"200 coins"` / `"200 xu"`).
   - `shop/src/main/java/com/mamxanh/app/feature/shop/presentation/ui/shop/BioPurchaseBody.kt`: render unit price with coin icon (`BioCoinAmount(item.price)` + `"/item"` or pure icon + amount) and format `total`, `coins`, and `remaining/needed` with `formatCompactCoins(...)`.

---

### Task 1: Default English Language
- [x] **1.1** Update `AppText.kt` (`var language = AppLanguage.English`) and `AppLanguageController.kt` (default to `AppLanguage.English.tag`).

### Task 2: Compact Coin Formatter & Unit Tests
- [x] **2.1** Create `BioCoinFormat.kt` with `formatCompactCoins(amount: Long)` and `BioCoinAmount` composable.
- [x] **2.2** Add unit tests in `core-ui/src/test/java/com/mamxanh/app/core/components/design/BioCoinFormatTest.kt` verifying `<100_000`, `100_000` (`100,00k`), `1_000_000` (`1,00M`), `100_000_000` (`100,00M`), `1_500_000_000` (`1,50B`), and negative/zero values.

### Task 3: Apply Compact Coins & Coin Icon Prices Across Top Bar and Shop
- [x] **3.1** Update `BioComponents.kt` top-bar coin pill to display `formatCompactCoins(coins)`.
- [x] **3.2** Update `BioProductCards.kt` and `BioPurchaseBody.kt` to render Shop prices using the coin icon (`Bi("coin")`) + `formatCompactCoins(...)` instead of the word `"coin"`/`"xu"`.
- [ ] **3.3** Run `:core-ui:testDebugUnitTest :app:testDebugUnitTest --no-daemon` to verify Step 1 compiles and passes cleanly.
