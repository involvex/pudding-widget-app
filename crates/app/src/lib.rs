#![forbid(unsafe_code)]

mod store;
mod view;

use companion_core::{CareAction, CompanionKind, SystemClock, WidgetBackground};
use companion_view::ViewModel;
use rune::AppSpec;

pub use store::StudioState;
pub use view::view;

pub const TITLE: &str = "Pudding";

pub fn spec() -> AppSpec<StudioState> {
    AppSpec {
        poll: Some(store::poll),
        scenes: &[("happy", |s| {
            s.apply(CareAction::Pet);
        })],
        ..AppSpec::new(TITLE, (390.0, 844.0), StudioState::load, view::view)
    }
}

impl StudioState {
    pub fn model(&self) -> ViewModel {
        ViewModel {
            companion: self.file.companion.clone(),
            settings: self.file.settings.clone(),
            now_secs: self.now_secs,
            show_care: true,
        }
    }

    pub fn apply(&mut self, action: CareAction) {
        self.file
            .companion
            .apply_care(action, &SystemClock, self.now_secs);
        self.persist_and_publish();
    }

    pub fn set_kind(&mut self, kind: CompanionKind) {
        self.file.settings.companion = kind;
        self.file.companion.kind = kind;
        self.persist_and_publish();
    }

    pub fn set_sleep(&mut self, enabled: bool) {
        self.file.settings.sleep_enabled = enabled;
        self.file.settings = self.file.settings.clone().clamp();
        self.file
            .companion
            .tick(&self.file.settings, &SystemClock, self.now_secs);
        self.persist_and_publish();
    }

    pub fn set_sleep_start(&mut self, hour: u8) {
        self.file.settings.sleep_start = hour;
        self.file.settings = self.file.settings.clone().clamp();
        self.file
            .companion
            .tick(&self.file.settings, &SystemClock, self.now_secs);
        self.persist_and_publish();
    }

    pub fn set_sleep_end(&mut self, hour: u8) {
        self.file.settings.sleep_end = hour;
        self.file.settings = self.file.settings.clone().clamp();
        self.file
            .companion
            .tick(&self.file.settings, &SystemClock, self.now_secs);
        self.persist_and_publish();
    }

    pub fn set_widget_background(&mut self, bg: WidgetBackground) {
        self.file.settings.widget_background = bg;
        self.persist_and_publish();
    }

    pub fn set_widget_clock(&mut self, show: bool) {
        self.file.settings.widget_clock = show;
        self.persist_and_publish();
    }

    pub fn set_gaze(&mut self, x: f32, y: f32, active: bool) {
        self.file.companion.set_gaze(x, y, active);
    }

    pub fn persist_and_publish(&mut self) {
        let _ = companion_core::save(&self.dir, &self.file);
        store::publish_widget(&self.dir, &self.file);
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use rune::{Env, Runtime};

    #[test]
    fn studio_shows_pet_and_care_buttons() {
        let mut rt = Runtime::new(
            StudioState::ephemeral(),
            view::view,
            (390.0, 844.0),
            Env::new(true, 2.0),
        );
        rt.frame(0.0);
        assert!(rt.find("studio").is_some());
        assert!(rt.find("pet-stage").is_some());
        assert!(rt.find("care-feed").is_some());
        assert!(rt.find("care-pet").is_some());
    }

    #[test]
    fn tapping_pet_makes_the_companion_happy() {
        let mut rt = Runtime::new(
            StudioState::ephemeral(),
            view::view,
            (390.0, 844.0),
            Env::new(true, 2.0),
        );
        rt.frame(0.0);
        let (x, y) = rt.find("care-pet").expect("pet");
        rt.pointer_down(x, y);
        rt.pointer_up(x, y);
        rt.frame(1.0 / 60.0);
        assert_eq!(rt.state.file.companion.mood, companion_core::Mood::Happy);
    }
}

#[cfg(target_os = "android")]
pub fn start() {
    rune::App::new(spec()).run();
}

#[cfg(target_os = "android")]
rune::android_main!(start);
