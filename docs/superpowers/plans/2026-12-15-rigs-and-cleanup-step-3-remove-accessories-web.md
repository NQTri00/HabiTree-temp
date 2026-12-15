# Step 3: Remove Accessory Feature & Assets from Web (`E:\Workspace\mamxanh-redesign`)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Completely remove the accessory/decoration feature and its image assets (`tree_ribbon.png`, `tree_flowers.png`, `tree_lantern.png`) from the Web source of truth (`E:\Workspace\mamxanh-redesign`), repackage `mamxanh-redesign.html`, and visually verify Shop, Inventory, Home, and Tree Detail screenshots.

## Checklist

- [x] **3.1 (Delete Web assets):** Deleted `E:\Workspace\mamxanh-redesign\assets\shop_items\tree_ribbon.png`, `tree_flowers.png`, and `tree_lantern.png`.
- [x] **3.2 (`catalog.js`, `bio.js`, `app.js`):** Removed `tree_ribbon`, `tree_flowers`, `tree_lantern` from `CATALOG.cosmetics`, `BIO_SHOP_ITEM_IDS`, and `shopNames`; removed Accessories tabs from Shop & Inventory, Decorate/Accessories buttons from Home, Decor tab from Tree Detail, and accessory overlay from `bioHero`.
- [x] **3.3 (Package & Visual Check):** Packaged `mamxanh-redesign.html` (`112` embedded images) and visually verified `web_shop_no_accessories.png` and `web_home_*_live.png`.
