# Shop, Coin & UX Upgrade — Step 4: Redesign HabiTree App Icon

> **For agentic workers:** Follow every checkbox in order and mark `- [x]` immediately after verifying each item.

**Goal:** Replace the simple geometric 3-leaf vector launcher icon with the lush painterly HabiTree bonsai artwork (`habitree_app_icon_v2`) across the default launcher icon and all dynamic plant-theme launcher aliases.

**Architecture:**
1. Convert `habitree_app_icon_v2_1797562315344.jpg` into a 432×432 PNG (`app/src/main/res/drawable-nodpi/ic_habitree_bonsai_fg.png`) with a smooth radial alpha feather outside the central botanical medallion so it blends seamlessly over every species' `<background android:drawable="@color/launcher_<species>_background" />` without hard seams or clipping inside circular/squircle adaptive masks.
2. Update all `app/src/main/res/mipmap-anydpi-v26/ic_habitree_*.xml` adaptive icons to reference `@drawable/ic_habitree_bonsai_fg` as `<foreground>` and all legacy `app/src/main/res/mipmap-anydpi/ic_habitree_*.xml` to use `<layer-list>` combining the species background color + `@drawable/ic_habitree_bonsai_fg`.
3. Update `tools/localization/generate_launcher_icons.py` so future regenerations preserve the redesigned painterly icon.

---

### Task 1: Generate Painterly Adaptive Foreground & Wire All Launcher Aliases
- [x] **1.1** Generate `app/src/main/res/drawable-nodpi/ic_habitree_bonsai_fg.png` (432×432, smooth radial alpha blend, safe-zone centered) and render a preview contact sheet (`E:\Workspace\habitree-architecture-evidence\app_icon_redesign_preview.png`) showing it over 4 species palettes (`succulent`, `cherry`, `crucible`, `tideweaver`).
- [x] **1.2** Update all 19 `mipmap-anydpi-v26/ic_habitree_*.xml`, 19 `mipmap-anydpi/ic_habitree_*.xml`, and `tools/localization/generate_launcher_icons.py`.
