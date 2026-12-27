//! Hot-patchable desktop pet view.

use companion_core::{CareAction, Mood};
use companion_view::{ViewModel, pet_stage};
use rune::{Cursor, Cx, Drag, El, Phase, PointerEvent, Tx, col, el};

use crate::shared::{self, PetWindowState};

pub fn view(state: &PetWindowState, _cx: &mut Cx<PetWindowState>) -> El {
    let file = state.shared.snapshot();
    let model = ViewModel {
        companion: file.companion.clone(),
        settings: file.settings.clone(),
        now_secs: state.now_secs,
        show_care: false,
    };
    let sleeping = file.companion.mood == Mood::Sleeping;
    let movement = file.settings.movement_mode;
    let mut stage = el()
        .key("pet-hit")
        .w_full()
        .h_full()
        .items_center()
        .justify_center()
        .on_pointer_move_local(on_move)
        .on_hover_change(on_hover)
        .opacity(file.settings.opacity)
        .child(pet_stage(model.look()));
    if movement {
        // `on_press` keeps the hit target and blocks window dragging, so movement
        // mode uses an explicit drag instead of petting.
        stage = stage.cursor(Cursor::Grab).on_drag(on_drag_move);
    } else {
        stage = stage.on_press(on_press);
    }
    col()
        .key("desktop-pet")
        .w_full()
        .h_full()
        .items_center()
        .justify_center()
        .child(stage)
        .child(if sleeping {
            el().key("sleep-hit").size(1.0, 1.0)
        } else {
            el().size(0.0, 0.0)
        })
}

fn on_move(state: &mut PetWindowState, event: PointerEvent, _tx: &mut Tx) {
    if state.shared.has_desktop_pointer() {
        return;
    }
    let cx = event.w.max(1.0) * 0.5;
    let cy = event.h.max(1.0) * 0.5;
    let gx = ((event.x - cx) / cx).clamp(-1.0, 1.0);
    let gy = ((event.y - cy) / cy).clamp(-1.0, 1.0);
    state.shared.mutate(|file| {
        file.companion.set_gaze(gx, gy, true);
    });
}

fn on_hover(state: &mut PetWindowState, hovered: bool, _tx: &mut Tx) {
    if !hovered && !state.shared.has_desktop_pointer() {
        state.shared.mutate(|file| {
            file.companion.set_gaze(0.0, 0.0, false);
        });
    }
}

fn on_press(state: &mut PetWindowState) {
    if state.shared.settings().movement_mode {
        return;
    }
    let mood = state.shared.snapshot().companion.mood;
    if mood == Mood::Sleeping {
        shared::care(state, CareAction::Wake);
    } else {
        shared::care(state, CareAction::Pet);
    }
}

fn on_drag_move(state: &mut PetWindowState, drag: &mut Drag, _tx: &mut Tx) {
    if !state.shared.settings().movement_mode {
        return;
    }
    match drag.phase {
        Phase::Down => {
            state.drag_origin = Some(state.logical_position());
        }
        Phase::Move => {
            if let Some((ox, oy)) = state.drag_origin {
                state
                    .shared
                    .move_pet_logical(ox + f64::from(drag.dx), oy + f64::from(drag.dy));
            }
        }
        Phase::Up => {
            state.drag_origin = None;
            if !drag.cancelled {
                state.persist_free_placement();
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use rune::{Env, Runtime};

    #[test]
    fn desktop_pet_mounts_stage() {
        let mut rt = Runtime::new(
            PetWindowState::placeholder(),
            view,
            (196.0, 220.0),
            Env::new(true, 2.0),
        );
        rt.frame(0.0);
        assert!(rt.find("desktop-pet").is_some());
        assert!(rt.find("pet-stage").is_some());
        assert!(rt.find("pet-hit").is_some());
    }
}
