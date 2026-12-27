use std::time::Duration;

use companion_core::{CompanionKind, Placement};
use rune::{Cx, El, ScrollSpec, TextStyle, col, row, text};
use rune_kit::{Button, Slider, Switch};

use crate::shared::Shared;

const FONT_TITLE: TextStyle = TextStyle::new(20.0, 620.0).lh(26.0);
const FONT_UI: TextStyle = TextStyle::new(13.0, 450.0).lh(18.0);
const FONT_MUTED: TextStyle = TextStyle::new(12.0, 430.0).lh(16.0);

#[derive(Clone)]
pub struct SettingsState {
    pub shared: Shared,
}

impl SettingsState {
    pub fn new(shared: Shared) -> Self {
        Self { shared }
    }

    pub fn placeholder() -> Self {
        Self::new(Shared::load())
    }
}

pub fn poll(_state: &mut SettingsState, _now: f64, tx: &mut rune::Tx) -> bool {
    tx.wake_after(Duration::from_millis(250));
    false
}

pub fn view(state: &SettingsState, cx: &mut Cx<SettingsState>) -> El {
    let k = rune_theme_opencode::kit(cx.system_dark());
    let file = state.shared.snapshot();
    let settings = file.settings;

    let kinds = row().gap(8.0).children(CompanionKind::ALL.map(|kind| {
        let selected = kind == settings.companion;
        Button::new(kind.display_name())
            .on_press(move |s: &mut SettingsState| {
                s.shared.update(|file| {
                    file.settings.companion = kind;
                    file.companion.kind = kind;
                });
            })
            .build(&k)
            .opacity(if selected { 1.0 } else { 0.72 })
            .key(format!("kind-{}", kind.id()))
    }));

    let preset_button = |preset: Placement| {
        Button::new(preset.label())
            .on_press(move |s: &mut SettingsState| {
                s.shared.update(|file| file.settings.placement = preset);
                s.shared.apply_placement();
            })
            .build(&k)
            .key(format!("place-{}", preset.label()))
    };
    let presets = col().gap(8.0).children([
        row().child(preset_button(Placement::Taskbar)),
        row().gap(8.0).children([
            preset_button(Placement::BottomLeft),
            preset_button(Placement::BottomRight),
        ]),
        row().gap(8.0).children([
            preset_button(Placement::TopLeft),
            preset_button(Placement::TopRight),
        ]),
    ]);

    col()
        .key("settings")
        .w_full()
        .h_full()
        .fill(k.c.bg_base)
        .child(
            col()
                .w_full()
                .h_full()
                .min_h(0.0)
                .scroll(ScrollSpec::default())
                .padding(20.0)
                .gap(14.0)
                .child(text("Settings").font(FONT_TITLE).color(k.c.text_base))
                .child(
                    text("Quiet controls for the desktop companion.")
                        .font(FONT_MUTED)
                        .color(k.c.text_muted),
                )
                .child(text("Companion").font(FONT_UI).color(k.c.text_muted))
                .child(kinds)
                .child(
                    Slider::new("size", settings.size)
                        .range(0.7..=1.6)
                        .label("Size")
                        .fill()
                        .on_change(|s: &mut SettingsState, value, _| {
                            s.shared.update(|file| file.settings.size = value);
                        })
                        .build(&k)
                        .key("size"),
                )
                .child(
                    Slider::new("opacity", settings.opacity)
                        .range(0.35..=1.0)
                        .label("Opacity")
                        .fill()
                        .on_change(|s: &mut SettingsState, value, _| {
                            s.shared.update(|file| file.settings.opacity = value);
                        })
                        .build(&k)
                        .key("opacity"),
                )
                .child(
                    Switch::new(settings.sleep_enabled)
                        .label("Quiet hours")
                        .on_toggle(|s: &mut SettingsState| {
                            s.shared.update(|file| {
                                file.settings.sleep_enabled = !file.settings.sleep_enabled;
                            });
                        })
                        .build(&k)
                        .key("sleep-toggle"),
                )
                .child(
                    Slider::new("sleep-start", f32::from(settings.sleep_start))
                        .range(0.0..=23.0)
                        .step(1.0)
                        .label("Sleep starts")
                        .fill()
                        .on_change(|s: &mut SettingsState, value, _| {
                            s.shared
                                .update(|file| file.settings.sleep_start = value.round() as u8);
                        })
                        .build(&k)
                        .key("sleep-start"),
                )
                .child(
                    Slider::new("sleep-end", f32::from(settings.sleep_end))
                        .range(0.0..=23.0)
                        .step(1.0)
                        .label("Sleep ends")
                        .fill()
                        .on_change(|s: &mut SettingsState, value, _| {
                            s.shared
                                .update(|file| file.settings.sleep_end = value.round() as u8);
                        })
                        .build(&k)
                        .key("sleep-end"),
                )
                .child(
                    Switch::new(settings.always_on_top)
                        .label("Always on top")
                        .on_toggle(|s: &mut SettingsState| {
                            s.shared.update(|file| {
                                file.settings.always_on_top = !file.settings.always_on_top;
                            });
                        })
                        .build(&k)
                        .key("always-on-top"),
                )
                .child(
                    Switch::new(settings.movement_mode)
                        .label("Movement mode")
                        .on_toggle(|s: &mut SettingsState| {
                            s.shared.update(|file| {
                                file.settings.movement_mode = !file.settings.movement_mode;
                            });
                        })
                        .build(&k)
                        .key("movement-mode"),
                )
                .child(
                    Switch::new(settings.click_through)
                        .label("Click-through")
                        .on_toggle(|s: &mut SettingsState| {
                            s.shared.update(|file| {
                                file.settings.click_through = !file.settings.click_through;
                            });
                        })
                        .build(&k)
                        .key("click-through"),
                )
                .child(text("Placement").font(FONT_UI).color(k.c.text_muted))
                .child(presets),
        )
}
