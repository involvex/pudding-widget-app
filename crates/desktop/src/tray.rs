use companion_core::APP_ID;
use rune::{Tray, TrayEvent, TrayIcon, TrayItem, TraySpec};

use crate::shared::Shared;

pub fn create(shared: Shared) -> Option<Tray> {
    let spec = TraySpec::new(APP_ID, "Pudding", tray_icon())
        .tooltip("Pudding")
        .menu(menu(&shared));
    let tray_shared = shared.clone();
    match Tray::new(spec, move |event| handle(&tray_shared, event)) {
        Ok(tray) => Some(tray),
        Err(_) => None,
    }
}

fn handle(shared: &Shared, event: TrayEvent) {
    match event {
        TrayEvent::Activate { .. } => shared.toggle_pet(),
        TrayEvent::Menu(id) => match id.as_str() {
            "toggle" => shared.toggle_pet(),
            "settings" => shared.show_settings(),
            "movement" => {
                shared.update(|file| {
                    file.settings.movement_mode = !file.settings.movement_mode;
                });
            }
            "top" => {
                shared.update(|file| {
                    file.settings.always_on_top = !file.settings.always_on_top;
                });
            }
            "quit" => std::process::exit(0),
            _ => {}
        },
        TrayEvent::MenuOpened | TrayEvent::HostChanged(_) | TrayEvent::ThemeChanged(_) => {}
        TrayEvent::FilesDropped(_) => {}
        _ => {}
    }
}

fn menu(shared: &Shared) -> Vec<TrayItem> {
    let settings = shared.settings();
    vec![
        TrayItem::Action {
            id: "toggle".into(),
            label: if shared.pet_visible() {
                "Hide companion".into()
            } else {
                "Show companion".into()
            },
            enabled: true,
        },
        TrayItem::Action {
            id: "settings".into(),
            label: "Settings".into(),
            enabled: true,
        },
        TrayItem::Check {
            id: "movement".into(),
            label: "Movement mode".into(),
            enabled: true,
            checked: settings.movement_mode,
        },
        TrayItem::Check {
            id: "top".into(),
            label: "Always on top".into(),
            enabled: true,
            checked: settings.always_on_top,
        },
        TrayItem::Separator,
        TrayItem::Action {
            id: "quit".into(),
            label: "Quit".into(),
            enabled: true,
        },
    ]
}

fn tray_icon() -> TrayIcon {
    let size = 32u32;
    let mut pixels = vec![0u8; (size * size * 4) as usize];
    for y in 0..size {
        for x in 0..size {
            let dx = x as f32 - 15.5;
            let dy = y as f32 - 16.5;
            let inside = dx * dx / 90.0 + dy * dy / 78.0 <= 1.0;
            let eye = ((x as i32 - 11).pow(2) + (y as i32 - 14).pow(2) <= 2)
                || ((x as i32 - 20).pow(2) + (y as i32 - 14).pow(2) <= 2);
            let i = ((y * size + x) * 4) as usize;
            if eye {
                pixels[i] = 58;
                pixels[i + 1] = 42;
                pixels[i + 2] = 36;
                pixels[i + 3] = 255;
            } else if inside {
                pixels[i] = 244;
                pixels[i + 1] = 231;
                pixels[i + 2] = 200;
                pixels[i + 3] = 255;
            }
        }
    }
    TrayIcon::rgba(size, size, pixels)
}
