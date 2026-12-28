#![forbid(unsafe_code)]

mod gaze;
mod place;
mod settings;
mod shared;
mod tray;
mod view;

use companion_core::Settings;
use rune::{App, AppSpec, CloseResponse, WindowOptions, WindowSpec};

pub use shared::PetWindowState;
pub use view::view;

pub const PET_W: f32 = 196.0;
pub const PET_H: f32 = 220.0;

pub fn pet_logical_size(size: f32) -> (f32, f32) {
    let size = size.clamp(0.7, 1.6);
    (PET_W * size, PET_H * size)
}
pub const SETTINGS_W: f32 = 420.0;
pub const SETTINGS_H: f32 = 680.0;

pub fn run() {
    let shared = shared::Shared::load();
    let _tray = if rune::is_headless() {
        None
    } else {
        tray::create(shared.clone())
    };

    rune::run_windows({
        let shared = shared.clone();
        move |displays| {
            let display = place::primary_display(displays);
            if let Some(display) = display {
                shared.set_display(place::place_display(display));
            }
            let pet_state = PetWindowState::new(shared.clone());
            let settings_state = settings::SettingsState::new(shared.clone());
            let pet_options = pet_options(display, &shared.settings());
            vec![
                WindowSpec::from_app(
                    "pet",
                    App::new(pet_spec())
                        .on_placement(on_pet_placement)
                        .on_window({
                            let shared = shared.clone();
                            move |handle| shared.set_pet_window(handle.clone())
                        }),
                )
                .state(pet_state)
                .options(pet_options)
                .boxed(),
                WindowSpec::from_app(
                    "settings",
                    App::new(settings_spec())
                        .keep_running()
                        .on_close_request(|_, _| CloseResponse::Close)
                        .on_window({
                            let shared = shared.clone();
                            move |handle| shared.set_settings_window(handle.clone())
                        }),
                )
                .state(settings_state)
                .options(WindowOptions::default().visible(false).resizable(false))
                .boxed(),
            ]
        }
    });
}

fn pet_spec() -> AppSpec<PetWindowState> {
    AppSpec {
        poll: Some(shared::poll_pet),
        min_size: Some((0.0, 0.0)),
        ..AppSpec::new(
            "Pudding",
            (PET_W, PET_H),
            PetWindowState::placeholder,
            view::view,
        )
    }
}

fn settings_spec() -> AppSpec<settings::SettingsState> {
    AppSpec {
        poll: Some(settings::poll),
        ..AppSpec::new(
            "Pudding Settings",
            (SETTINGS_W, SETTINGS_H),
            settings::SettingsState::placeholder,
            settings::view,
        )
    }
}

fn pet_options(display: Option<&rune::Display>, settings: &Settings) -> WindowOptions {
    let mut options = WindowOptions::default()
        .transparent(true)
        .borderless(true)
        .always_on_top(settings.always_on_top)
        .click_through(settings.click_through && !settings.movement_mode)
        .resizable(false)
        .min_size((0.0, 0.0))
        .windows(|w| {
            w.tool_window(true)
                .skip_taskbar(true)
                .undecorated_shadow(false)
        });
    if let Some(display) = display {
        let (width, height) = pet_logical_size(settings.size);
        let ((x, y), (w, h)) =
            place::physical_placement(place::place_display(display), settings, width, height);
        options = options.position((x, y)).physical_size((w, h));
    }
    options
}

fn on_pet_placement(
    state: &mut PetWindowState,
    placement: rune::WindowPlacement,
    _tx: &mut rune::Tx,
) -> bool {
    state.remember_placement(placement.position.0, placement.position.1, placement.scale);
    false
}
