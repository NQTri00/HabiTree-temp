# Mandatory Superpowers skill workflow

At the start of **every turn and before every action or response**, read and check this `AGENTS.md` file in full and enforce every constraint in it without exception. Do not rely on memory of previous turns.

Before any action, file exploration, or response, check applicable skills and read their `SKILL.md` first (starting with `using-superpowers`). Run process skills first (`brainstorming` / `systematic-debugging` / `writing-plans`), then domain/implementation skills (`plant-growth-layers`, `ui-ux-pro-max`, `ui-styling`, `compose-preview`), and always finish with `verification-before-completion` (fresh evidence before any claim). Announce `"Using [skill] to [purpose]"` and track every checklist step explicitly.

Whenever a task is split into multiple steps (for example, 5 steps), apply the full Superpowers workflow (`using-superpowers` → `brainstorming`/`systematic-debugging` → `writing-plans` → `executing-plans` → applicable domain skills → `verification-before-completion`) for **each individual step** — NEVER combine all steps into one minimal plan file. Create a **separate, detailed plan file for each step** (`docs/superpowers/plans/YYYY-MM-DD-<task>-step-N-<name>.md`) with exact file paths, exact symbol/behavior changes, concrete verification commands, and granular `- [ ]` checkboxes **before** executing that step. Follow each step's plan strictly in order without skipping items, and update every checkbox (`- [ ]` → `- [x]`) immediately after verifying it.

For any plant animation or motion change, static Compose previews alone NEVER verify animation (Compose inspection mode freezes animation). You MUST capture real multi-frame animation renders (at minimum `t=0`, peak+, peak- on the real Android runtime or identical offscreen Canvas/Bitmap renderer) and visually inspect a pixel-diff motion heatmap proving: (1) soil and anchored trunk stay static (zero soil sway), (2) mature branches/leaves move independently with coherent small phase lags matching `E:\Workspace\plant-growth-layers\habitree-true-components-9stages.html`, and (3) early stages have zero horizontal stretch and zero detached static tips.

# Autonomous execution

Do not ask the user for confirmation or next-step choices. If a required fix, verification step, or improvement is identified within scope, execute it directly, verify it, and report the verified result.

# Workspace map & web-first UI workflow

Treat all of `E:\Workspace` as one project space:
- `E:\Workspace\mamxanh-redesign`: UI/UX design source of truth (phone-only web prototype using `ui-ux-pro-max` + `MASTER.md`). For any UI change, update `mamxanh-redesign` first, run `package-html.py`, render and visually inspect the browser screenshot, then align Android in `E:\Workspace\thuc-tap-sinh` and visually inspect fresh `android preview render` PNGs side by side.
- `E:\Workspace\plant-growth-layers` & `E:\Workspace\scripts`: plant growth GIF extraction, matting, per-species wind/motion components, and interactive HTML asset pipeline.
- `E:\Workspace\thuc-tap-sinh`: Android + KMP codebase under `.agent/` Clean Architecture + MVI + KMP.
- `E:\Workspace\habitree-architecture-evidence`: verified build, hierarchy, and visual comparison evidence.

# Android project rules

Read [the Android agent guide](.agent/README.md) and the relevant guides under
`.agent/android/` before changing the Android project. Use those guides as the
target architecture for migrations and as the rules for new Android work.

# Stop condition for the current Android architecture migration

The active task is the full Android migration against `.agent/`. iOS is out of
scope. Carry this scope across follow-up turns, including a request to continue.

Before ending a work turn, review the remaining requirements and their
verification evidence in [the migration status](docs/android-architecture-migration.md).
For each requirement still open, take the next authorized implementation or
verification step. After a successful build, image comparison, commit, push, or
APK release, resume the migration in the same turn while any such step remains.
Record the evidence and any remaining gaps as work progresses.

Declare the migration complete only after every applicable Android requirement
has been implemented and verified. If a dependency blocks one part, continue
independent work. An early stop requires an explicit user instruction or a
concrete blocker that prevents all remaining authorized work after available
recovery paths have been tried. In the latter case, report the blocker, what
was tried, and what remains, and keep the migration marked unfinished.

# Schedule migration verification after implementation

Group related file moves, package and import updates, resource references, and
Gradle wiring so the full migration can be reviewed coherently. During
implementation, use lightweight source inspection and Git checks. Defer
Gradle builds, test suites, emulator runs, and Compose preview batches until
all available migration implementation is integrated. Earlier checks are
reserved for a concrete blocker that requires execution to make further edits.

After implementation, run required verification sequentially and reuse verified
outputs where they cover the same source revision. Rerun affected checks after
fixes, and publish the exact verified source and APK.

# UI design verification

For UI changes, compare fresh Android Studio Compose previews directly with the approved web design in `E:/Workspace/mamxanh-redesign` before declaring the work complete. If the layouts are visibly different, continue refining and rendering until they are similar. A successful build alone does not satisfy this requirement.

Render the real composables. Do not crop components out of a screen image or use emulator screenshots as substitutes for Compose previews.

Keep task files, downloads, build caches, and temporary files on E: or the existing tools under D:. Do not install tools or create temporary files on C:.

# Memory and responsiveness

Always monitor memory pressure and computer responsiveness during Android Studio, Compose preview, Gradle, Kotlin compiler, and emulator work. Check available RAM and task-owned process memory before starting heavy work, periodically during sustained work, and immediately if the computer starts lagging or Android Studio reports heap exhaustion. Treat lag as a reason to inspect memory pressure; do not assume every slowdown is a heap overflow.

When memory pressure causes lag or heap errors, pause additional heavy work and release resources promptly. Stop unnecessary task-owned emulators, preview/render jobs, browser instances, duplicate builds, and idle Gradle/Kotlin daemons. Run builds, emulator tests, and large preview batches sequentially when memory is constrained. Save work before gracefully closing or restarting a task-owned Android Studio instance to release its heap.

Only stop processes confirmed to belong to this task. Preserve the user's applications, active work, and unsaved changes; do not indiscriminately kill Java or Android Studio processes. Do not increase heap limits automatically: first remove unnecessary workloads and check available system memory. Resume heavy work only after memory and responsiveness recover, then rerun any interrupted required checks. Release unnecessary task-owned processes when the task is finished.

If RAM is healthy but the computer or tools remain slow, inspect disk activity and queue length before starting more work. E: has shown severe latency during concurrent Studio, emulator, Gradle, and artifact-copy operations. Keep these workloads sequential while storage is congested. Preserve existing caches and user AVD data; any temporary tool/cache relocation must stay under the permitted D:/Program Files location or E:, with originals retained and copied artifacts verified.

# GitHub checkpoints

Periodically commit and push coherent, validated code checkpoints during ongoing work. Upload the matching verified APK as a GitHub release asset and provide the code and APK links. When publishing a new APK release to GitHub, delete the superseded old release and its tag once the new release assets are verified uploaded. Use the authorized working branch, preserve unrelated work, and describe any verification limits. Keep APK binaries out of Git history.

Treat publishing as part of ongoing work. Apply the migration stop condition
above after each checkpoint.

# Plant rendering & asset architecture

- **Two renderers only:** Type 1 (`MATTED_LAYERS` for legacy species) and Type 2 (`MODULAR_SPRITE_RIG` for modular HTML rigs). Every Type 2 species MUST run on the single 100% plant-agnostic `ModularSpriteRigRenderer.kt` + `ModularRigPrimitives.kt` engine driven purely by `core-ui/src/main/assets/plant_rigs/<id>/rig_scene.json` and WebP sprites. Never add per-species Kotlin driver classes or species-name branches.
- **Data-driven species config:** Stage count, price, rarity, render type, `rigAssetDir`, and theme palette (`SpeciesThemeSpec`) live in `TreeLifecycle.kt` (never hardcoded in UI). When adding any species, register it in `TreeLifecycle.kt`, `GameModels.kt`, `HomeSpecies.kt`, `AppText.kt`, `localization/strings/common.yaml` (`tools/localization/generate.py`), `bio_reference.json`, `HabiTreeLauncherIcon.kt`, and regenerate launcher icons + manifest aliases via `tools/localization/generate_launcher_icons.py`.
- **Type 2 motion, glow & framing invariants:**
  - Default Type 2 `timeScale` is `0.5` (half HTML speed). Crucible glow uses a 3.0s smooth glow-up/fade-out + 2.0s completely faded rest gap with `additive: false` (additive blending washes out on light pastel cards).
  - Keep `rigPackCache` capacity >= total Type 2 species count (currently `12`) to prevent cache eviction while browsing; never flash a differently framed static `plant_growth` PNG placeholder inside `ModularSpriteRigCanvas`; initialize `runtime.step(0f, ...)` before frame 0.
  - Composite static `plant_growth/<id>/stage_1..N.png` at the exact rig canvas framing (downscaled to 512x512) so soil mounds align horizontally. Animate plants ONLY on Home, Plant Detail, and Collection (static in Garden grid). Keep click-to-poke disabled and accessories removed.

# Product & UI invariants (user-confirmed)

- **Sorting & economy:** Sort both Shop seeds and Collection (Encyclopedia) by price low → high. Plant sell value is `(seedPrice * currentStage) / 4`. Daily coin cap applies ONLY to daily tasks (never selling plants, purchases, or ads). Custom task reward is user-editable `0 <= n <= 50` (clamped to `50`, leading zeros stripped).
- **Layout & typography stability:**
  - Clamp Garden card plant names to `maxLines = 1` with `TextOverflow.Ellipsis` (`"..."`) so adjacent cards stay horizontally aligned.
  - Render countdown pills (`Đủ nước · HH:MM:SS`, fertilizer countdown) with `mono = true` (`LocalBioMonoFont`) + `tnum` — `GardenFontFamily` lacks an OpenType `tnum` table and proportional digits jitter pill width by ~7px, causing 2-line plant names to bounce word wraps.
  - Show Garden watered/fertilized status as upper-right icon tags, not stacked multi-row text.
- **Navigation, theming, icons & localization:**
  - Plant Detail theme color follows the inspected plant; all other screens follow the Home-pinned plant with smooth ~1s color transitions, and the Android launcher icon alias (`HabiTreeLauncherIcon`) updates to match the Home plant.
  - Plant Detail left/right navigation slides in opposite directions matching arrow direction; screens open at scroll top with smooth horizontal transitions.
  - Share `taskCategoryIcon(category, timer)` across both Task List and Example/Template tasks (distinct icon per category; clock for all timer tasks).
  - Shop actions are `Buy` and `Buy & plant`; basic watering can is inventory-only (not sold in shop); fertilizers in Inventory are unclickable display items.
  - Switching language updates in-place with zero black flash and zero Vietnamese leaks in English mode (including onboarding, templates, timeline, popups, and dynamic task re-translation).

# Timer & state accuracy invariants

- **Single ticker owner:** `TaskTimerViewModel` MUST skip any `sessions` row owned by an active `focus_sessions` row (`FocusRuntimeViewModel`). Running both tickers on the same task emits `storage.changes` every 1s and snaps the UI backward to stale persisted values.
- **No small tick clamps & live snapshots:** Never clamp timer tick deltas to `.coerceIn(0, 2)` (screen-off / Doze / 5s persists exceed 2s). `EngagementEngine.snapshot()` MUST compute exact live seconds via `liveFocusSeconds(...)` on every read and keep `focus_sessions.tick` synced with `sessions.tick` so pause/resume, screen off/on (timer stays live when screen turns off, pauses on app switch/screen change), and mid-run refreshes never reset backward or glitch up/down.
- **Zero empty-state flash:** Preload/retain state across route transitions and adjacent plant browsing so screens never flash 0 coins, empty garden, or "plant left the garden".

# Windows tooling, emulator & slim APK runbook

- **PowerShell guardrails:** Never use `Get-CimInstance` (can hang on WMI); check RAM via `[Microsoft.VisualBasic.Devices.ComputerInfo]`. Always pass `-Recurse -Force` when cleaning `Small_Phone.avd\*.lock` (`hardware-qemu.ini.lock` is a directory and blocks forever without `-Recurse`).
- **Headless emulator:** Cold-boot `Small_Phone` with `-no-window -gpu auto -no-snapshot-load -no-snapshot-save -memory 2048 -no-audio -no-boot-anim` (avoid `-gpu swiftshader_indirect`, which fails `opengl32sw` and hangs QEMU). Always shut down cleanly with `adb emu kill`.
- **Compact APKs & dead-asset hygiene:** Delete stale `app/build/outputs/apk/*/*.apk` before final packaging so AGP's incremental Zipflinger does not leave uncompacted dead holes (prevented ~190 MB of zombie bloat). Verify both APKs with `zipalign -c 4` and `apksigner verify`. Remove dead legacy drawables/code instead of shipping unused files.
- **GitHub releases:** Upload APKs via `curl.exe --data-binary "@$path"` (never `Invoke-RestMethod -InFile`), set `target_commitish` to `y-tuong/quangtri`, confirm `NEW_ASSETS_COUNT=2`, and delete all superseded releases + tags (`REMAINING_COUNT=1`). Exclude `GEMINI.md`, `tools/localization/__pycache__/`, and APK binaries from Git.
