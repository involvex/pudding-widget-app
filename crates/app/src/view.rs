//! Hot-patchable Android/studio view.

use companion_core::{CareAction, CompanionKind, WidgetBackground};
use companion_view::studio_view;
use rune::{Cx, El};

use crate::StudioState;

pub fn view(state: &StudioState, cx: &mut Cx<StudioState>) -> El {
    studio_view(
        &state.model(),
        cx,
        on_care,
        on_kind,
        on_sleep,
        on_sleep_start,
        on_sleep_end,
        on_widget_bg,
        on_widget_clock,
        on_gaze,
    )
}

fn on_care(state: &mut StudioState, action: CareAction) {
    state.apply(action);
}

fn on_kind(state: &mut StudioState, kind: CompanionKind) {
    state.set_kind(kind);
}

fn on_sleep(state: &mut StudioState, enabled: bool) {
    state.set_sleep(enabled);
}

fn on_sleep_start(state: &mut StudioState, hour: u8) {
    state.set_sleep_start(hour);
}

fn on_sleep_end(state: &mut StudioState, hour: u8) {
    state.set_sleep_end(hour);
}

fn on_widget_bg(state: &mut StudioState, bg: WidgetBackground) {
    state.set_widget_background(bg);
}

fn on_widget_clock(state: &mut StudioState, show: bool) {
    state.set_widget_clock(show);
}

fn on_gaze(state: &mut StudioState, x: f32, y: f32, active: bool) {
    state.set_gaze(x, y, active);
}
