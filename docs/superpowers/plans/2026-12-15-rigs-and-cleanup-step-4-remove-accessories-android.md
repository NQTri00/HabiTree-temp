# Step 4: Remove Accessory Feature & Assets from Android (`E:\Workspace\thuc-tap-sinh`)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Completely remove the accessory UI, navigation, ViewModels, dialogs, preview files, and accessory image assets from Android while preserving SQLite saved-data schema compatibility (`placements`/`cosmetics` tables stay intact so existing installs never crash).

## Checklist

- [x] **4.1 (Delete Android accessory assets & obsolete files):** Deleted `core-ui/src/main/assets/shop_items/tree_{flowers,lantern,ribbon}.png`, `core-ui/src/main/res/drawable-nodpi/design_{decor_tray,lantern,ribbon}.png` (removed from `GardenSourceImage.kt`), and all 21 accessory/decor preview files.
- [x] **4.2 (Remove accessory UI across Shop, Inventory, Home, Tree, Core-UI):** Removed `"accessories"` tab from `BioShopScreen.kt` & `BioInventoryScreen.kt`, removed `Accessories` quick action from `BioHomeScreen.kt`, removed `Decorate` button & accessory badge from `TreeHero.kt`, removed `"decor"` tab from `BioTreeScreen.kt`, and removed `tree_{ribbon,flowers,lantern}` from `BioShopItemArtwork.kt`. SQLite schema preserved for saved-data compatibility.
- [x] **4.3 (Verify references):** Confirmed zero remaining references to deleted drawables or preview files; full unit test suite verified in Step 5.
