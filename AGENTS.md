# AGENTS.md

## Commands

- `rune dev` — desktop overlay with hot reload / watch-and-restart
- `rune check` — verify pins and `cargo check`
- `rune check --pins-only` — offline pin check (`.rune-pin.json`)
- `cargo test` — companion-core, desktop placement, and studio runtime tests
- `rune bundle` — desktop release bundle
- `rune android build --abi arm64-v8a` — build APK (no adb)

## Layout

- `src/main.rs` — thin desktop binary (`desktop::run`)
- `crates/companion-core` — pet state, care, sleep, snapshot, JSON save
- `crates/companion-view` — shared Rune-drawn companions and studio UI
- `crates/desktop` — transparent overlay, tray, settings, work-area placement
- `crates/app` — Android studio (`lib` name `pudding`)
- `mobile/android` — `RuneActivity` manifest, widget provider, still poses
- `legacy/` — previous Compose / Glance app
- `.agents/skills` — project Rune skills

## Conventions

- Keep `#![forbid(unsafe_code)]`.
- Keep `rune`, `rune-kit`, and `rune-theme-opencode` on one URL + rev.
- Persist one JSON file in the app data dir, not Glance prefs.
- Prefer `rune_theme_opencode::kit` semantic colors in settings and studio.
- Pad Android studio with `Cx::safe_area()` and `Cx::keyboard_inset()`.

## Gotchas

- Home-screen widgets cannot host Rune's GPU surface. The widget reads `companion.json` (then `widget_snapshot.json`) in Kotlin.
- Widget updates must not load the Rust `.so` on a cold broadcast.
- `AppSpec.min_size` defaults to 420×400; the pet overlay overrides it to `(0.0, 0.0)`.
- Placement uses `Display::work_area()` so the pet sits above the taskbar.
- Windows debug transparent windows need the 8 MiB stack in `.cargo/config.toml`.
- Do not run `adb install` / `am start` from agents; print the commands instead.
- Do not vendor Rune Kotlin sources; `rune android` loads them from the workspace pin.
- Sleep hours use the local clock (`chrono::Local`).

## Current work

- Calm Rune rebuild: desktop companion, Android studio, snapshot widget. See `README.md`.
- Out of scope: iOS, web, floating Android overlay, cloud sync, shop, Live2D, keyboard mirroring.

## Skills

- `.agents/skills/rune-ui/SKILL.md`
- `.agents/skills/rune-cli/SKILL.md`
- `.agents/skills/rune-kit/SKILL.md`
- `.agents/skills/rune-android/SKILL.md`

## Learned preferences

## Learned workspace facts

- Default desktop placement is above the taskbar.
- Click-through is off by default; movement mode turns it off while dragging.
- Desktop movement mode drags with `on_drag`; `on_press` would keep the hit and block the move.
- Companions: Pudding, Biscuit, Momo, Byte.
- The Android widget can show a `TextClock` and Solid / Soft / Clear backgrounds.
- Desktop nearby gaze uses Rune `observe_desktop_pointer` for pointer position only, including click-through.
- Desktop Size resizes the overlay (`resize_instant`) and keeps the taskbar gap.
- Cold widget updates tick hunger and sleep from `companion.json` in Kotlin.
- Hunger keeps `last_tick_unix` until a point is applied, so live studio and overlay ticks still raise hunger.
