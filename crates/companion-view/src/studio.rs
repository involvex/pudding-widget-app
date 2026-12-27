use companion_core::{CareAction, CompanionKind, Mood, WidgetBackground};
use rune::{Cx, El, PointerEvent, ScrollSpec, TextStyle, Tx, col, row, text};
use rune_kit::{Button, Kit, Slider, Switch};

use crate::{ViewModel, care_label, pet_stage};

const FONT_UI: TextStyle = TextStyle::new(13.0, 450.0).lh(18.0);
const FONT_TITLE: TextStyle = TextStyle::new(22.0, 650.0).lh(28.0);
const FONT_MUTED: TextStyle = TextStyle::new(12.0, 430.0).lh(16.0);

pub fn studio_view<S: 'static>(
    model: &ViewModel,
    cx: &mut Cx<S>,
    on_care: fn(&mut S, CareAction),
    on_kind: fn(&mut S, CompanionKind),
    on_sleep: fn(&mut S, bool),
    on_sleep_start: fn(&mut S, u8),
    on_sleep_end: fn(&mut S, u8),
    on_widget_bg: fn(&mut S, WidgetBackground),
    on_widget_clock: fn(&mut S, bool),
    on_gaze: fn(&mut S, f32, f32, bool),
) -> El {
    let k = rune_theme_opencode::kit(cx.system_dark());
    let [top, right, bottom, left] = cx.safe_area();
    let bottom_pad = bottom.max(cx.keyboard_inset());
    let look = model.look();
    let name = model.companion.kind.display_name();
    let mood = mood_line(model.companion.mood);

    let kinds = row().gap(8.0).children(CompanionKind::ALL.map(|kind| {
        let selected = kind == model.companion.kind;
        Button::new(kind.display_name())
            .on_press(move |s: &mut S| on_kind(s, kind))
            .build(&k)
            .opacity(if selected { 1.0 } else { 0.72 })
            .key(format!("kind-{}", kind.id()))
    }));

    let sleeping = model.companion.mood == Mood::Sleeping;
    let sleep_enabled = model.settings.sleep_enabled;
    let sleep_start = model.settings.sleep_start;
    let sleep_end = model.settings.sleep_end;
    let widget_clock = model.settings.widget_clock;
    let widget_bgs = row().gap(8.0).children(WidgetBackground::ALL.map(|bg| {
        let selected = bg == model.settings.widget_background;
        Button::new(bg.label())
            .on_press(move |s: &mut S| on_widget_bg(s, bg))
            .build(&k)
            .opacity(if selected { 1.0 } else { 0.72 })
            .key(format!("widget-bg-{}", bg.id()))
    }));
    let care = if sleeping {
        row().gap(8.0).child(
            Button::new(care_label(CareAction::Wake))
                .on_press(move |s: &mut S| on_care(s, CareAction::Wake))
                .build(&k)
                .key("care-wake"),
        )
    } else {
        row().gap(8.0).children([
            care_button(&k, CareAction::Feed, on_care),
            care_button(&k, CareAction::Pet, on_care),
            care_button(&k, CareAction::Trick, on_care),
        ])
    };

    col()
        .key("studio")
        .w_full()
        .h_full()
        .pt(top)
        .pr(right)
        .pb(bottom_pad)
        .pl(left)
        .fill(k.c.bg_base)
        .child(
            col()
                .w_full()
                .h_full()
                .min_h(0.0)
                .scroll(ScrollSpec::default())
                .padding(20.0)
                .gap(16.0)
                .child(text("Pudding").font(FONT_TITLE).color(k.c.text_base))
                .child(
                    col()
                        .key("hero")
                        .w_full()
                        .items_center()
                        .gap(8.0)
                        .child(
                            col()
                                .key("studio-pet")
                                .items_center()
                                .on_pointer_move_local(
                                    move |s: &mut S, event: PointerEvent, _: &mut Tx| {
                                        let cx = event.w.max(1.0) * 0.5;
                                        let cy = event.h.max(1.0) * 0.5;
                                        let gx = ((event.x - cx) / cx).clamp(-1.0, 1.0);
                                        let gy = ((event.y - cy) / cy).clamp(-1.0, 1.0);
                                        on_gaze(s, gx, gy, true);
                                    },
                                )
                                .on_hover_change(move |s: &mut S, hovered, _: &mut Tx| {
                                    if !hovered {
                                        on_gaze(s, 0.0, 0.0, false);
                                    }
                                })
                                .child(pet_stage(look)),
                        )
                        .child(text(name).font(FONT_TITLE).color(k.c.text_base))
                        .child(text(mood).font(FONT_UI).color(k.c.text_muted))
                        .child(
                            text(format!(
                                "Level {}  ·  hunger {}",
                                model.companion.level, model.companion.hunger
                            ))
                            .font(FONT_MUTED)
                            .color(k.c.text_muted),
                        ),
                )
                .child(care)
                .child(text("Companion").font(FONT_UI).color(k.c.text_muted))
                .child(kinds)
                .child(text("Widget").font(FONT_UI).color(k.c.text_muted))
                .child(widget_bgs)
                .child(
                    Switch::new(widget_clock)
                        .label("Show clock")
                        .on_toggle(move |s: &mut S| on_widget_clock(s, !widget_clock))
                        .build(&k)
                        .key("widget-clock"),
                )
                .child(
                    Switch::new(sleep_enabled)
                        .label("Quiet hours")
                        .on_toggle(move |s: &mut S| on_sleep(s, !sleep_enabled))
                        .build(&k)
                        .key("sleep-toggle"),
                )
                .child(
                    Slider::new("sleep-start", f32::from(sleep_start))
                        .range(0.0..=23.0)
                        .step(1.0)
                        .label("Sleep starts")
                        .fill()
                        .on_change(move |s: &mut S, value, _| {
                            on_sleep_start(s, value.round() as u8);
                        })
                        .build(&k)
                        .key("sleep-start"),
                )
                .child(
                    Slider::new("sleep-end", f32::from(sleep_end))
                        .range(0.0..=23.0)
                        .step(1.0)
                        .label("Sleep ends")
                        .fill()
                        .on_change(move |s: &mut S, value, _| {
                            on_sleep_end(s, value.round() as u8);
                        })
                        .build(&k)
                        .key("sleep-end"),
                ),
        )
}

fn care_button<S: 'static>(k: &Kit, action: CareAction, on_care: fn(&mut S, CareAction)) -> El {
    Button::new(care_label(action))
        .on_press(move |s: &mut S| on_care(s, action))
        .build(k)
        .key(format!("care-{}", care_label(action).to_lowercase()))
}

fn mood_line(mood: Mood) -> &'static str {
    match mood {
        Mood::Idle => "Resting nearby",
        Mood::Happy => "Happy you stopped by",
        Mood::Hungry => "Would like a snack",
        Mood::Sleeping => "Sleeping softly",
        Mood::Bored => "Looking around",
    }
}
