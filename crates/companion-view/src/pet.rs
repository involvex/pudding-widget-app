use companion_core::{CompanionKind, Mood, Pose};
use rune::{Color, El, Spring, col, el, hex, row};

use crate::ViewModel;

const BOB: Spring = Spring::new(0.9, 0.0);

#[derive(Clone, Copy, Debug)]
pub struct PetLook {
    pub kind: CompanionKind,
    pub pose: Pose,
    pub mood: Mood,
    pub gaze_x: f32,
    pub gaze_y: f32,
    pub bob: f32,
    pub sleeping: bool,
    pub size: f32,
}

impl PetLook {
    pub fn from_model(model: &ViewModel) -> Self {
        let sleeping = model.companion.mood == Mood::Sleeping;
        let bob = if sleeping {
            (model.now_secs * 0.7).sin() * 1.2
        } else {
            (model.now_secs * 1.15).sin() * 3.0
        };
        Self {
            kind: model.companion.kind,
            pose: Pose::from_companion(&model.companion),
            mood: model.companion.mood,
            gaze_x: if sleeping { 0.0 } else { model.companion.gaze_x },
            gaze_y: if sleeping { 0.2 } else { model.companion.gaze_y },
            bob,
            sleeping,
            size: model.settings.size,
        }
    }
}

struct Palette {
    body: Color,
    shade: Color,
    blush: Color,
    ink: Color,
    accent: Color,
}

fn palette(kind: CompanionKind) -> Palette {
    match kind {
        CompanionKind::Pudding => Palette {
            body: hex("#F4E7C8").unwrap_or(Color::WHITE),
            shade: hex("#E2CFA3").unwrap_or(Color::WHITE),
            blush: hex("#F0B7A4").unwrap_or(Color::WHITE),
            ink: hex("#3A2A24").unwrap_or(Color::BLACK),
            accent: hex("#C9846A").unwrap_or(Color::WHITE),
        },
        CompanionKind::Biscuit => Palette {
            body: hex("#D9A066").unwrap_or(Color::WHITE),
            shade: hex("#B57945").unwrap_or(Color::WHITE),
            blush: hex("#E7B089").unwrap_or(Color::WHITE),
            ink: hex("#3B2416").unwrap_or(Color::BLACK),
            accent: hex("#8C4E2A").unwrap_or(Color::WHITE),
        },
        CompanionKind::Momo => Palette {
            body: hex("#E8D5C4").unwrap_or(Color::WHITE),
            shade: hex("#C9B09A").unwrap_or(Color::WHITE),
            blush: hex("#E7A8B0").unwrap_or(Color::WHITE),
            ink: hex("#2F2420").unwrap_or(Color::BLACK),
            accent: hex("#7A5A4A").unwrap_or(Color::WHITE),
        },
        CompanionKind::Byte => Palette {
            body: hex("#C5D4C0").unwrap_or(Color::WHITE),
            shade: hex("#8FA58A").unwrap_or(Color::WHITE),
            blush: hex("#A9C7D6").unwrap_or(Color::WHITE),
            ink: hex("#1E2A24").unwrap_or(Color::BLACK),
            accent: hex("#4F7C72").unwrap_or(Color::WHITE),
        },
    }
}

pub fn pet_stage(look: PetLook) -> El {
    let pal = palette(look.kind);
    let scale = look.size.clamp(0.7, 1.6);
    let stage = 148.0 * scale;
    let body_w = match look.kind {
        CompanionKind::Pudding => 92.0,
        CompanionKind::Biscuit => 96.0,
        CompanionKind::Momo => 88.0,
        CompanionKind::Byte => 84.0,
    } * scale;
    let body_h = match look.kind {
        CompanionKind::Pudding => 86.0,
        CompanionKind::Biscuit => 78.0,
        CompanionKind::Momo => 80.0,
        CompanionKind::Byte => 82.0,
    } * scale;
    let radius = match look.kind {
        CompanionKind::Byte => 18.0 * scale,
        CompanionKind::Pudding => 46.0 * scale,
        _ => 40.0 * scale,
    };
    let eye_shift_x = look.gaze_x * 5.0 * scale;
    let eye_shift_y = look.gaze_y * 3.5 * scale;
    let eye_h = if look.sleeping || look.pose == Pose::Happy {
        3.0 * scale
    } else {
        10.0 * scale
    };
    let mouth = if look.pose == Pose::Eat {
        14.0 * scale
    } else if look.mood == Mood::Hungry {
        8.0 * scale
    } else {
        10.0 * scale
    };
    let eye_top = 24.0 * scale + eye_shift_y;
    let blush_top = 42.0 * scale;
    let mouth_top = 54.0 * scale;

    let ears = match look.kind {
        CompanionKind::Momo => row()
            .gap(28.0 * scale)
            .items_center()
            .child(ear(pal.shade, 16.0 * scale, 22.0 * scale))
            .child(ear(pal.shade, 16.0 * scale, 22.0 * scale)),
        CompanionKind::Biscuit => row()
            .gap(36.0 * scale)
            .items_center()
            .child(ear(pal.accent, 18.0 * scale, 16.0 * scale))
            .child(ear(pal.accent, 18.0 * scale, 16.0 * scale)),
        CompanionKind::Byte => row()
            .gap(40.0 * scale)
            .items_center()
            .child(
                el()
                    .size(8.0 * scale, 8.0 * scale)
                    .radius(4.0 * scale)
                    .fill(pal.accent),
            )
            .child(
                el()
                    .size(8.0 * scale, 8.0 * scale)
                    .radius(4.0 * scale)
                    .fill(pal.accent),
            ),
        CompanionKind::Pudding => row()
            .gap(22.0 * scale)
            .items_center()
            .child(
                el()
                    .size(10.0 * scale, 8.0 * scale)
                    .radius(5.0 * scale)
                    .fill(pal.shade),
            )
            .child(
                el()
                    .size(10.0 * scale, 8.0 * scale)
                    .radius(5.0 * scale)
                    .fill(pal.shade),
            ),
    };

    let body = el()
        .size(body_w, body_h)
        .radius(radius)
        .fill(pal.body)
        .child(
            eye(pal.ink, 10.0 * scale, eye_h)
                .absolute(body_w * 0.28 + eye_shift_x, eye_top),
        )
        .child(
            eye(pal.ink, 10.0 * scale, eye_h)
                .absolute(body_w * 0.58 + eye_shift_x, eye_top),
        )
        .child(
            el()
                .size(10.0 * scale, 6.0 * scale)
                .radius(5.0 * scale)
                .fill(pal.blush.alpha(0.7))
                .absolute(body_w * 0.18, blush_top),
        )
        .child(
            el()
                .size(10.0 * scale, 6.0 * scale)
                .radius(5.0 * scale)
                .fill(pal.blush.alpha(0.7))
                .absolute(body_w * 0.68, blush_top),
        )
        .child(
            el()
                .size(mouth, 4.0 * scale)
                .radius(3.0 * scale)
                .fill(pal.ink.alpha(0.75))
                .absolute((body_w - mouth) * 0.5, mouth_top),
        );

    let face = col()
        .items_center()
        .gap(4.0 * scale)
        .child(ears)
        .child(body);

    col()
        .key("pet-stage")
        .size(stage, stage)
        .items_center()
        .justify_center()
        .opacity(if look.sleeping { 0.72 } else { 1.0 })
        .offset(0.0, look.bob)
        .offset_motion(BOB)
        .child(face)
}

fn eye(ink: Color, w: f32, h: f32) -> El {
    el().size(w, h).radius(h * 0.5).fill(ink)
}

fn ear(color: Color, w: f32, h: f32) -> El {
    el().size(w, h).radius(w * 0.45).fill(color)
}
