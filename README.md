# Pudding

A calm companion on Rune. One pet, three honest surfaces:

- **Desktop** — a small transparent window you can park above the taskbar, in a corner, or wherever you drag it. It idles softly, looks toward the mouse when the pointer is nearby, and can be tapped to pet. Nearby gaze uses pointer position only. Size in settings resizes the overlay.
- **Android studio** — the living phone surface: feed, pet, trick, companion picker, and quiet hours.
- **Android widget** — a glanceable snapshot of the same pet, with the time, a Solid / Soft / Clear background, hunger, and a tap that opens the studio. The widget refreshes hunger and sleep from the saved companion without opening the studio.

Pudding, Biscuit, Momo, and Byte share the same care loop. Sleep hours dim the pet and stop busy motion. There are no default nags, no global keyboard hooks, and no typing stats.

The previous Jetpack Compose / Glance prototype lives in [`legacy/`](legacy/).

## Develop (desktop)

```sh
rune check
rune dev
rune bundle
```

Edit `crates/desktop/src/view.rs` or `crates/companion-view` for live pet drawing. Settings, tray, and placement live in `crates/desktop`.

Tray: show or hide the companion, open settings, toggle movement mode, quit.

## Android

Prerequisites match other local Rune apps: `ANDROID_HOME`, NDK, `kotlinc`, and `keytool`.

```sh
rune android build --abi arm64-v8a
```

This does not install. Run the printed `adb install` / `am start` commands yourself.

The home-screen widget is a Kotlin `AppWidgetProvider`. It reads `companion.json` (then `widget_snapshot.json`) from the app files dir and never loads the Rust `.so` on a cold broadcast. Hunger keeps rising from the saved tick while the studio or overlay is open.

## Verify

```sh
cargo test
rune check
```

## Layout

- `crates/companion-core` — care, sleep, mood, snapshot, JSON persistence
- `crates/companion-view` — shared Rune pet drawing and studio controls
- `crates/desktop` — overlay window, tray, settings, placement
- `crates/app` — Android studio (`pudding` cdylib)
- `mobile/android` — manifest, widget provider, still poses
- `legacy/` — the previous Android app

## Rune pin

Pinned to Rune `fe9b5cfd5409`. Update `rune`, `rune-kit`, and `rune-theme-opencode` together.
