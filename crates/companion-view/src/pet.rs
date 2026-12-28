use companion_core::{CareAction, CompanionKind, Mood, Pose};
use rune::{Color, El, Spring, col, el, hex, row};

use crate::ViewModel;

const BOB: Spring = Spring::new(0.9, 0.0);

#[derive(Clone, Copy, Debug)]
pub struct PetLook {
    pub kind: CompanionKind,
    pub pose: Pose,
    pub mood: Mood,
    pub reaction: Option<CareAction>,
    pub reaction_t: f32,
    pub gaze_x: f32,
    pub gaze_y: f32,
    pub gaze_active: bool,
    pub bob: f32,
    pub blink: f32,
    pub sleeping: bool,
    pub size: f32,
    pub now_secs: f32,
}

impl PetLook {
    pub fn from_model(model: &ViewModel) -> Self {
        let sleeping = model.companion.mood == Mood::Sleeping;
        let bob = if sleeping {
            (model.now_secs * 0.7).sin() * 1.2
        } else {
            (model.now_secs * 1.15).sin() * 3.4
        };
        let blink_cycle = (model.now_secs * 0.55).sin();
        let blink = if sleeping {
            1.0
        } else if blink_cycle > 0.92 {
            ((blink_cycle - 0.92) / 0.08).clamp(0.0, 1.0)
        } else {
            0.0
        };
        let mut gaze_x = if sleeping {
            0.0
        } else {
            model.companion.gaze_x
        };
        let mut gaze_y = if sleeping {
            0.2
        } else {
            model.companion.gaze_y
        };
        if !sleeping && !model.companion.gaze_active {
            match model.companion.mood {
                Mood::Bored => {
                    gaze_x = (model.now_secs * 0.35).sin() * 0.55;
                    gaze_y = (model.now_secs * 0.22).cos() * 0.18;
                }
                Mood::Hungry => {
                    gaze_y = 0.28;
                }
                _ => {}
            }
        }
        let reaction = model.companion.reaction;
        let reaction_t = reaction
            .map(|action| {
                let duration = action.reaction_secs().max(0.01);
                let left = (model.companion.reaction_until - model.now_secs).max(0.0);
                (1.0 - left / duration).clamp(0.0, 1.0)
            })
            .unwrap_or(0.0);
        Self {
            kind: model.companion.kind,
            pose: Pose::from_companion(&model.companion),
            mood: model.companion.mood,
            reaction,
            reaction_t,
            gaze_x,
            gaze_y,
            gaze_active: model.companion.gaze_active,
            bob,
            blink,
            sleeping,
            size: model.settings.size,
            now_secs: model.now_secs,
        }
    }
}

#[derive(Clone, Copy)]
struct Palette {
    body: Color,
    shade: Color,
    blush: Color,
    ink: Color,
    accent: Color,
    cream: Color,
}

fn palette(kind: CompanionKind) -> Palette {
    match kind {
        CompanionKind::Pudding => Palette {
            body: hex("#F4E7C8").unwrap_or(Color::WHITE),
            shade: hex("#E2CFA3").unwrap_or(Color::WHITE),
            blush: hex("#F0B7A4").unwrap_or(Color::WHITE),
            ink: hex("#3A2A24").unwrap_or(Color::BLACK),
            accent: hex("#C9846A").unwrap_or(Color::WHITE),
            cream: hex("#FFF6E4").unwrap_or(Color::WHITE),
        },
        CompanionKind::Biscuit => Palette {
            body: hex("#D9A066").unwrap_or(Color::WHITE),
            shade: hex("#B57945").unwrap_or(Color::WHITE),
            blush: hex("#E7B089").unwrap_or(Color::WHITE),
            ink: hex("#3B2416").unwrap_or(Color::BLACK),
            accent: hex("#8C4E2A").unwrap_or(Color::WHITE),
            cream: hex("#F3D7B0").unwrap_or(Color::WHITE),
        },
        CompanionKind::Momo => Palette {
            body: hex("#E8D5C4").unwrap_or(Color::WHITE),
            shade: hex("#C9B09A").unwrap_or(Color::WHITE),
            blush: hex("#E7A8B0").unwrap_or(Color::WHITE),
            ink: hex("#2F2420").unwrap_or(Color::BLACK),
            accent: hex("#7A5A4A").unwrap_or(Color::WHITE),
            cream: hex("#F7EBE1").unwrap_or(Color::WHITE),
        },
        CompanionKind::Byte => Palette {
            body: hex("#C5D4C0").unwrap_or(Color::WHITE),
            shade: hex("#8FA58A").unwrap_or(Color::WHITE),
            blush: hex("#A9C7D6").unwrap_or(Color::WHITE),
            ink: hex("#1E2A24").unwrap_or(Color::BLACK),
            accent: hex("#4F7C72").unwrap_or(Color::WHITE),
            cream: hex("#E7F0E4").unwrap_or(Color::WHITE),
        },
    }
}

pub fn pet_stage(look: PetLook) -> El {
    let pal = palette(look.kind);
    let scale = look.size.clamp(0.7, 1.6);
    let stage = 156.0 * scale;
    let body_w = match look.kind {
        CompanionKind::Pudding => 98.0,
        CompanionKind::Biscuit => 92.0,
        CompanionKind::Momo => 86.0,
        CompanionKind::Byte => 88.0,
    } * scale;
    let body_h = match look.kind {
        CompanionKind::Pudding => 78.0,
        CompanionKind::Biscuit => 80.0,
        CompanionKind::Momo => 78.0,
        CompanionKind::Byte => 76.0,
    } * scale;
    let radius = match look.kind {
        CompanionKind::Byte => 16.0 * scale,
        CompanionKind::Pudding => 42.0 * scale,
        CompanionKind::Biscuit => 38.0 * scale,
        CompanionKind::Momo => 36.0 * scale,
    };
    let eye_shift_x = look.gaze_x * 5.0 * scale;
    let eye_shift_y = look.gaze_y * 3.5 * scale;
    let open_eye = if look.mood == Mood::Hungry {
        9.0 * scale
    } else {
        11.0 * scale
    };
    let shut = look.sleeping || look.pose == Pose::Happy || look.blink > 0.55;
    let eye_h = if shut { 3.0 * scale } else { open_eye };
    let chewing = look.reaction == Some(CareAction::Feed);
    let mouth_w = if look.pose == Pose::Eat {
        16.0 * scale
    } else if look.mood == Mood::Hungry || look.pose == Pose::Hungry {
        8.0 * scale
    } else if look.pose == Pose::Happy {
        14.0 * scale
    } else {
        11.0 * scale
    };
    let mouth_h = if chewing {
        (5.0 + (look.now_secs * 10.0).sin().abs() * 4.0) * scale
    } else if look.pose == Pose::Eat {
        8.0 * scale
    } else if look.pose == Pose::Happy {
        6.0 * scale
    } else {
        4.0 * scale
    };
    let eye_top = 26.0 * scale + eye_shift_y;
    let blush_top = 44.0 * scale;
    let mouth_top = 56.0 * scale;
    let hop = if look.reaction == Some(CareAction::Trick) {
        (look.reaction_t * std::f32::consts::PI).sin() * 10.0 * scale
    } else {
        0.0
    };
    let tilt = if look.reaction == Some(CareAction::Trick) {
        (look.reaction_t * std::f32::consts::TAU).sin() * 0.12
    } else {
        0.0
    };
    let squash = if look.reaction == Some(CareAction::Pet) {
        1.04
    } else {
        1.0
    };

    let mut body = el().size(body_w, body_h).radius(radius).fill(pal.body);
    if look.kind == CompanionKind::Byte {
        body = body.child(
            el().size(body_w * 0.62, 18.0 * scale)
                .radius(8.0 * scale)
                .fill(pal.cream.alpha(0.9))
                .absolute(body_w * 0.19, 22.0 * scale + eye_shift_y * 0.3),
        );
    }
    let mut body = body
        .child(
            eye(pal, look, 10.0 * scale, eye_h, shut)
                .absolute(body_w * 0.27 + eye_shift_x, eye_top),
        )
        .child(
            eye(pal, look, 10.0 * scale, eye_h, shut)
                .absolute(body_w * 0.58 + eye_shift_x, eye_top),
        )
        .child(
            el().size(11.0 * scale, 6.0 * scale)
                .radius(5.0 * scale)
                .fill(pal.blush.alpha(0.75))
                .absolute(body_w * 0.16, blush_top),
        )
        .child(
            el().size(11.0 * scale, 6.0 * scale)
                .radius(5.0 * scale)
                .fill(pal.blush.alpha(0.75))
                .absolute(body_w * 0.68, blush_top),
        )
        .child(
            el().size(mouth_w, mouth_h)
                .radius(mouth_h * 0.5)
                .fill(pal.ink.alpha(0.78))
                .absolute((body_w - mouth_w) * 0.5, mouth_top),
        );

    body = match look.kind {
        CompanionKind::Pudding => body
            .child(
                el().size(body_w * 0.72, 16.0 * scale)
                    .radius(10.0 * scale)
                    .fill(pal.accent.alpha(0.9))
                    .absolute(body_w * 0.14, 6.0 * scale),
            )
            .child(
                el().size(10.0 * scale, 14.0 * scale)
                    .radius(5.0 * scale)
                    .fill(pal.accent)
                    .absolute(body_w * 0.62, 14.0 * scale),
            ),
        CompanionKind::Biscuit => body.child(
            el().size(28.0 * scale, 18.0 * scale)
                .radius(10.0 * scale)
                .fill(pal.cream)
                .absolute((body_w - 28.0 * scale) * 0.5, 48.0 * scale),
        ),
        CompanionKind::Momo => body
            .child(
                el().size(16.0 * scale, 2.0 * scale)
                    .radius(1.0 * scale)
                    .fill(pal.ink.alpha(0.45))
                    .absolute(4.0 * scale, 46.0 * scale),
            )
            .child(
                el().size(16.0 * scale, 2.0 * scale)
                    .radius(1.0 * scale)
                    .fill(pal.ink.alpha(0.45))
                    .absolute(body_w - 20.0 * scale, 46.0 * scale),
            ),
        CompanionKind::Byte => body,
    };

    let face = col()
        .items_center()
        .gap(2.0 * scale)
        .child(topper(look.kind, pal, scale, look.bob))
        .child(body)
        .child(footer(look.kind, pal, scale, look.bob));

    col()
        .key("pet-stage")
        .size(stage, stage)
        .items_center()
        .justify_center()
        .opacity(if look.sleeping { 0.74 } else { 1.0 })
        .offset(0.0, look.bob - hop)
        .offset_motion(BOB)
        .scale(squash)
        .rotate(tilt)
        .child(face)
}

fn topper(kind: CompanionKind, pal: Palette, scale: f32, sway: f32) -> El {
    match kind {
        CompanionKind::Pudding => row()
            .gap(28.0 * scale)
            .items_center()
            .child(
                el().size(12.0 * scale, 8.0 * scale)
                    .radius(6.0 * scale)
                    .fill(pal.shade)
                    .offset(sway * 0.2, 0.0),
            )
            .child(
                el().size(12.0 * scale, 8.0 * scale)
                    .radius(6.0 * scale)
                    .fill(pal.shade)
                    .offset(-sway * 0.2, 0.0),
            ),
        CompanionKind::Biscuit => row()
            .gap(42.0 * scale)
            .items_end()
            .child(floppy_ear(pal.accent, scale, false, sway))
            .child(floppy_ear(pal.accent, scale, true, sway)),
        CompanionKind::Momo => row()
            .gap(30.0 * scale)
            .items_end()
            .child(cat_ear(pal.shade, pal.blush, scale, sway))
            .child(cat_ear(pal.shade, pal.blush, scale, -sway)),
        CompanionKind::Byte => col()
            .items_center()
            .gap(2.0 * scale)
            .child(
                el().size(8.0 * scale, 8.0 * scale)
                    .radius(4.0 * scale)
                    .fill(pal.accent)
                    .offset(sway * 0.35, 0.0),
            )
            .child(
                el().size(3.0 * scale, 10.0 * scale)
                    .radius(1.5 * scale)
                    .fill(pal.shade),
            ),
    }
}

fn footer(kind: CompanionKind, pal: Palette, scale: f32, sway: f32) -> El {
    match kind {
        CompanionKind::Biscuit => el()
            .size(18.0 * scale, 10.0 * scale)
            .radius(6.0 * scale)
            .fill(pal.shade)
            .offset(10.0 * scale + sway, 0.0),
        CompanionKind::Momo => el()
            .size(22.0 * scale, 8.0 * scale)
            .radius(5.0 * scale)
            .fill(pal.accent)
            .offset(14.0 * scale + sway * 1.2, 0.0),
        CompanionKind::Byte => row().gap(18.0 * scale).children([
            el().size(16.0 * scale, 6.0 * scale)
                .radius(3.0 * scale)
                .fill(pal.shade),
            el().size(16.0 * scale, 6.0 * scale)
                .radius(3.0 * scale)
                .fill(pal.shade),
        ]),
        CompanionKind::Pudding => el()
            .size(54.0 * scale, 8.0 * scale)
            .radius(4.0 * scale)
            .fill(pal.shade.alpha(0.85)),
    }
}

fn eye(pal: Palette, look: PetLook, w: f32, h: f32, shut: bool) -> El {
    let mut eye = el().size(w, h).radius(h * 0.5).fill(pal.ink);
    if !shut {
        let pupil = (w * 0.28).max(2.0);
        eye = eye.child(
            el().size(pupil, pupil)
                .radius(pupil * 0.5)
                .fill(pal.cream)
                .absolute(w * 0.28 + look.gaze_x * 1.6, h * 0.22 + look.gaze_y * 1.2),
        );
    }
    eye
}

fn floppy_ear(color: Color, scale: f32, flip: bool, sway: f32) -> El {
    el().size(16.0 * scale, 28.0 * scale)
        .radius(10.0 * scale)
        .fill(color)
        .offset(
            if flip { 2.0 * scale } else { -2.0 * scale } + sway * 0.25,
            6.0 * scale,
        )
}

fn cat_ear(outer: Color, inner: Color, scale: f32, sway: f32) -> El {
    el().size(18.0 * scale, 22.0 * scale)
        .radius(4.0 * scale)
        .fill(outer)
        .offset(sway * 0.2, 0.0)
        .child(
            el().size(8.0 * scale, 10.0 * scale)
                .radius(3.0 * scale)
                .fill(inner.alpha(0.85))
                .absolute(5.0 * scale, 8.0 * scale),
        )
}
