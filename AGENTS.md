# Mandatory Superpowers skill workflow

At the start of **every turn and before every action or response**, read and check this `AGENTS.md` file in full and enforce every constraint in it without exception. Do not rely on memory of previous turns.

Before any action, file exploration, or response, check applicable skills and read their `SKILL.md` first (starting with `using-superpowers`). Run process skills first (`brainstorming` / `systematic-debugging` / `writing-plans`), then domain/implementation skills (`plant-growth-layers`, `ui-ux-pro-max`, `ui-styling`, `compose-preview`), and always finish with `verification-before-completion` (fresh evidence before any claim). Announce `"Using [skill] to [purpose]"` and track every checklist step explicitly.

Whenever a task is split into multiple steps (for example, 5 steps), apply the full Superpowers workflow (`using-superpowers` → `brainstorming`/`systematic-debugging` → `writing-plans` → `executing-plans` → applicable domain skills → `verification-before-completion`) for **each individual step** — NEVER combine all steps into one minimal plan file. Create a **separate, detailed plan file for each step** (`docs/superpowers/plans/YYYY-MM-DD-<task>-step-N-<name>.md`) with exact file paths, exact symbol/behavior changes, concrete verification commands, and granular `- [ ]` checkboxes **before** executing that step. Follow each step's plan strictly in order without skipping items, and update every checkbox (`- [ ]` → `- [x]`) immediately after verifying it.

For any plant animation or motion change, static Compose previews alone NEVER verify animation (Compose inspection mode freezes animation). You MUST capture real multi-frame animation renders (at minimum `t=0`, peak+, peak- on the real Android runtime or identical offscreen Canvas/Bitmap renderer) and visually inspect a pixel-diff motion heatmap proving: (1) soil and anchored trunk stay static (zero soil sway), (2) mature branches/leaves move independently with coherent small phase lags matching `E:\Workspace\plant-growth-layers\habitree-true-components-9stages.html`, and (3) early stages have zero horizontal stretch and zero detached static tips.

# Systemic auditing (no example-only patching)

Never search only for the user's single cited example, patch that one spot, and declare completion. Whenever a defect class is reported (empty-state flashes on navigation, language leaks, legacy asset fallbacks, card misalignment, countdown jitter, timer drift, or unused code/assets), audit **every** screen, repository, state owner, and asset path in the codebase for the full class of issue before implementing fixes.

When accuracy and visual/motion fidelity are critical (such as plant animation, stage transitions, or asset alignment), work **one plant at a time and one phase at a time** rather than batching unchecked assumptions across many species.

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

# Data-driven & generic plant architecture

- **Single source of truth for species metadata:** Species palettes, stage counts, pricing, render types, localization (`localization/strings/*.yaml` → `tools/localization/generate.py`), and dynamic launcher icon aliases (`tools/localization/generate_launcher_icons.py`) MUST be driven from canonical data and generators, never hardcoded per species in UI screens or ViewModels.
- **One generic renderer per render type:** Plants sharing a render type MUST share one plant-agnostic renderer (`ModularSpriteRigRenderer` + `rig_scene.json` + WebP sprites for Type 2; `MattedGrowthPlantArtwork` for Type 1). When a new plant needs a new visual or motion mechanic, add a **reusable generic primitive** to the shared engine rather than creating a per-species Kotlin file.
- **Zero-glitch rig loading & caching:** Size rig sprite caches (`LruCache`) above the active Type 2 species count so browsing plants never evicts and reloads packs; avoid flashing mismatched static placeholders over live rigs, and pre-step frame 0 before the first draw.

# Single-owner state & timer discipline

- **One owner per mutable timer/session:** Never allow two background tickers or ViewModels to tick or pause the same persisted session concurrently.
- **Monotonic live snapshots:** Compute live running countdowns from monotonic elapsed time (`SystemClock.elapsedRealtime()` / `clock.elapsed()`) on every snapshot read so mid-run refreshes never snap backward to a stale periodic DB write. Flush exact elapsed time on pause/recovery without artificial small-second clamps.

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

# Real-runtime visual, layout & motion verification

- **Never treat a passing build or static preview as proof of runtime visuals or motion.** For UI, icon, sorting, or layout changes, verify on the real Android emulator (`Small_Phone` headless `-no-window -gpu auto`) and visually inspect fresh screenshots (`read_file`) side by side against the reference web/HTML output.
- **Verify dynamic UI metrics, not just one frame:** For live counters or ticking badges, measure rendered `uiautomator` bounds across consecutive seconds. Do not assume custom fonts support OpenType `tnum` — verify 0px width variation and use a true monospace font when needed so sibling text never re-wraps.
- **Verify animation & glow with pixel-diff heatmaps:** Capture multi-frame renders across a full motion/glow cycle on the live emulator and inspect a 3-panel comparison (`frame A | frame B | diff heatmap`) proving `0.0%` soil/root sway, visible upper-body/FX motion matching the HTML reference, and `CRASH=False` in `logcat`.
- **Verify system-level effects directly:** For dynamic launcher icons, check both `dumpsys package` enabled aliases and an actual Android App Drawer screenshot.

# Memory and responsiveness

Always monitor memory pressure and computer responsiveness during Android Studio, Compose preview, Gradle, Kotlin compiler, and emulator work. Check available RAM and task-owned process memory before starting heavy work, periodically during sustained work, and immediately if the computer starts lagging or Android Studio reports heap exhaustion. Treat lag as a reason to inspect memory pressure; do not assume every slowdown is a heap overflow.

When memory pressure causes lag or heap errors, pause additional heavy work and release resources promptly. Stop unnecessary task-owned emulators, preview/render jobs, browser instances, duplicate builds, and idle Gradle/Kotlin daemons. Run builds, emulator tests, and large preview batches sequentially when memory is constrained. Save work before gracefully closing or restarting a task-owned Android Studio instance to release its heap.

Only stop processes confirmed to belong to this task. Preserve the user's applications, active work, and unsaved changes; do not indiscriminately kill Java or Android Studio processes. Do not increase heap limits automatically: first remove unnecessary workloads and check available system memory. Resume heavy work only after memory and responsiveness recover, then rerun any interrupted required checks. Release unnecessary task-owned processes when the task is finished.

If RAM is healthy but the computer or tools remain slow, inspect disk activity and queue length before starting more work. E: has shown severe latency during concurrent Studio, emulator, Gradle, and artifact-copy operations. Keep these workloads sequential while storage is congested. Preserve existing caches and user AVD data; any temporary tool/cache relocation must stay under the permitted D:/Program Files location or E:, with originals retained and copied artifacts verified.

# GitHub checkpoints

Periodically commit and push coherent, validated code checkpoints during ongoing work. Upload the matching verified APK as a GitHub release asset and provide the code and APK links. When publishing a new APK release to GitHub, delete the superseded old release and its tag once the new release assets are verified uploaded. Use the authorized working branch, preserve unrelated work, and describe any verification limits. Keep APK binaries out of Git history.

Treat publishing as part of ongoing work. Apply the migration stop condition
above after each checkpoint.

# Windows tooling, compact APK & release runbook

- **Avoid hanging PowerShell calls:** Never use `Get-CimInstance` for RAM/process checks (WMI can stall); use `.NET` `Microsoft.VisualBasic.Devices.ComputerInfo` and `Get-Process`. Always pass `-Recurse -Force` when removing AVD `*.lock` paths because `hardware-qemu.ini.lock` is a directory and `Remove-Item` without `-Recurse` blocks indefinitely waiting for stdin.
- **Compact APKs & dead-asset hygiene:** AGP's incremental packager can leave large uncompacted dead holes in existing `.apk` files after assets are deleted. Delete stale `app-debug.apk` and `app-fullAccess.apk` before final packaging, verify `zipalign -c 4` and `apksigner verify`, and periodically inspect APK zip entries vs on-disk size to catch unused `drawable-nodpi` or unreachable legacy code.
- **Reliable GitHub APK releases:** Upload APKs with `curl.exe --data-binary` (streaming), set `target_commitish` to the working branch, verify `NEW_ASSETS_COUNT` matches expected assets before deleting superseded releases and tags, and confirm `REMAINING_COUNT=1`.
