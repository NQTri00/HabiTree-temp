# Step 2: Fix Water Countdown Pill Horizontal Jitter Next to Plant Name

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Prevent the water/fertilizer countdown badge (`Đủ nước · HH:MM:SS`) next to the plant name in `TreeHero` from changing width as digits tick each second, which previously caused 3-word 2-line plant names (e.g., `Cụm Nấm Tán Sương`) to bounce between `2+1` and `1+2` words.

**Root Cause (Verified):**
- `TreeHero.kt:213-226` renders the countdown inside `BioTag`, which calls `Bt(..., size = SIZE_11)` using proportional numerals (`GardenFontFamily` without `fontFeatureSettings = "tnum"`).
- As seconds tick (`1` vs `8`/`0`), `BioTag`'s width fluctuates by 2–4dp every second, shrinking/growing the sibling `Column(Modifier.weight(1f))` holding the plant name right across its line-wrap boundary.

## Exact Changes

- [x] **2.1 (`core-ui/.../BioContent.kt`):**
  - Add `tabularNums: Boolean = false` parameter to `Bt(...)`, passing `style = if (tabularNums) LocalTextStyle.current.copy(fontFeatureSettings = "tnum") else LocalTextStyle.current` to `Text(...)`.
- [x] **2.2 (`core-ui/.../BioControls.kt`):**
  - Add `tabularNums: Boolean = false` parameter to `BioTag(...)` and forward it to `Bt(..., tabularNums = tabularNums)` with `maxLines = 1`.
- [x] **2.3 (`tree/.../TreeHero.kt`):**
  - Pass `tabularNums = true` to the water countdown `BioTag` and fertilizer countdown `BioTag` so every digit `0`–`9` occupies identical fixed horizontal width (zero jitter).

## Verification

- [x] **2.4:** Inspect diff and confirm `fontFeatureSettings = "tnum"` is wired cleanly through `Bt` -> `BioTag` -> `TreeHero`.
- [x] **2.5:** Verify on `Small_Phone` emulator (Step 4) across consecutive seconds on `Cụm Nấm Tán Sương` (`parasol`) that the badge width and 2-line plant name wrap stay 100% stable.
