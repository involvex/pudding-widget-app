use std::path::PathBuf;
use std::sync::{Arc, Mutex, MutexGuard};
use std::time::Duration;

use companion_core::{
    CareAction, SaveFile, Settings, SystemClock, WidgetSnapshot, default_data_dir, load, save,
};
use rune::{Tx, WindowHandle};

#[derive(Clone)]
pub struct Shared {
    inner: Arc<Mutex<Inner>>,
}

struct Inner {
    file: SaveFile,
    dir: PathBuf,
    pet_window: Option<WindowHandle>,
    settings_window: Option<WindowHandle>,
    pet_visible: bool,
    display: Option<PlaceDisplay>,
}

#[derive(Clone, Copy, Debug)]
pub struct PlaceDisplay {
    pub work: ((i32, i32), (u32, u32)),
    pub scale: f64,
}

impl Shared {
    pub fn load() -> Self {
        let dir = data_dir();
        let mut file = load(&dir);
        file.companion.tick(&file.settings, &SystemClock, 0.0);
        let shared = Self {
            inner: Arc::new(Mutex::new(Inner {
                file,
                dir,
                pet_window: None,
                settings_window: None,
                pet_visible: true,
                display: None,
            })),
        };
        shared.persist();
        shared
    }

    pub fn snapshot(&self) -> SaveFile {
        self.lock().file.clone()
    }

    pub fn settings(&self) -> Settings {
        self.lock().file.settings.clone()
    }

    pub fn mutate(&self, f: impl FnOnce(&mut SaveFile)) {
        let mut inner = self.lock();
        f(&mut inner.file);
        inner.file = inner.file.clone().normalize();
    }

    pub fn update(&self, f: impl FnOnce(&mut SaveFile)) {
        self.mutate(f);
        self.persist();
        self.apply_window_flags();
    }

    pub fn persist(&self) {
        let inner = self.lock();
        let _ = save(&inner.dir, &inner.file);
        publish_snapshot(&inner.dir, &inner.file);
    }

    pub fn set_display(&self, display: PlaceDisplay) {
        self.lock().display = Some(display);
    }

    pub fn set_pet_window(&self, handle: WindowHandle) {
        self.lock().pet_window = Some(handle);
        self.apply_window_flags();
        self.apply_placement();
    }

    pub fn set_settings_window(&self, handle: WindowHandle) {
        self.lock().settings_window = Some(handle);
    }

    pub fn show_settings(&self) {
        if let Some(window) = self.lock().settings_window.clone() {
            window.show();
        }
    }

    pub fn toggle_pet(&self) {
        let mut inner = self.lock();
        inner.pet_visible = !inner.pet_visible;
        if let Some(window) = inner.pet_window.clone() {
            window.set_visible(inner.pet_visible);
        }
    }

    pub fn pet_visible(&self) -> bool {
        self.lock().pet_visible
    }

    pub fn pet_window(&self) -> Option<WindowHandle> {
        self.lock().pet_window.clone()
    }

    pub fn move_pet_logical(&self, x: f64, y: f64) {
        if let Some(window) = self.pet_window() {
            window.set_logical_position((x, y));
        }
    }

    pub fn apply_window_flags(&self) {
        let inner = self.lock();
        if let Some(window) = inner.pet_window.clone() {
            window.set_always_on_top(inner.file.settings.always_on_top);
            let click_through =
                inner.file.settings.click_through && !inner.file.settings.movement_mode;
            let _ = window.set_click_through(click_through);
        }
    }

    pub fn apply_placement(&self) {
        let inner = self.lock();
        if inner.file.settings.placement == companion_core::Placement::Free {
            return;
        }
        let Some(window) = inner.pet_window.clone() else {
            return;
        };
        let Some(display) = inner.display else {
            return;
        };
        let ((x, y), _) = crate::place::physical_placement(
            display,
            &inner.file.settings,
            crate::PET_W,
            crate::PET_H,
        );
        window.set_logical_position((
            f64::from(x) / display.scale.max(0.01),
            f64::from(y) / display.scale.max(0.01),
        ));
    }

    fn lock(&self) -> MutexGuard<'_, Inner> {
        self.inner
            .lock()
            .unwrap_or_else(std::sync::PoisonError::into_inner)
    }
}

fn data_dir() -> PathBuf {
    if let Some(dirs) = rune::dirs::AppDirs::new(companion_core::APP_ID) {
        return dirs.data().to_path_buf();
    }
    default_data_dir()
}

fn publish_snapshot(dir: &std::path::Path, file: &SaveFile) {
    let snap = WidgetSnapshot::from_save(file);
    if let Ok(json) = serde_json::to_vec_pretty(&snap) {
        let _ = std::fs::create_dir_all(dir);
        let _ = std::fs::write(dir.join(companion_core::SNAPSHOT_FILE), json);
    }
}

#[derive(Clone)]
pub struct PetWindowState {
    pub shared: Shared,
    pub now_secs: f32,
    pub last_physical: (i32, i32),
    pub scale: f64,
    pub drag_origin: Option<(f64, f64)>,
}

impl PetWindowState {
    pub fn new(shared: Shared) -> Self {
        Self {
            shared,
            now_secs: 0.0,
            last_physical: (0, 0),
            scale: 1.0,
            drag_origin: None,
        }
    }

    pub fn placeholder() -> Self {
        Self::new(Shared::load())
    }

    pub fn remember_placement(&mut self, x: i32, y: i32, scale: f64) {
        self.last_physical = (x, y);
        self.scale = scale.max(0.01);
    }

    pub fn logical_position(&self) -> (f64, f64) {
        if let Some(window) = self.shared.pet_window()
            && let Some(placement) = window.placement()
        {
            let scale = placement.scale.max(0.01);
            return (
                f64::from(placement.position.0) / scale,
                f64::from(placement.position.1) / scale,
            );
        }
        let scale = self.scale.max(0.01);
        (
            f64::from(self.last_physical.0) / scale,
            f64::from(self.last_physical.1) / scale,
        )
    }

    pub fn persist_free_placement(&mut self) {
        let (x, y) = self.logical_position();
        let scale = self.scale.max(0.01);
        self.shared.update(|file| {
            file.settings.placement = companion_core::Placement::Free;
            file.settings.free_x = (x * scale).round() as i32;
            file.settings.free_y = (y * scale).round() as i32;
        });
    }
}

pub fn poll_pet(state: &mut PetWindowState, now: f64, tx: &mut Tx) -> bool {
    state.now_secs = now as f32;
    let before = state.shared.snapshot();
    let settings = before.settings.clone();
    state.shared.mutate(|file| {
        file.companion
            .tick(&settings, &SystemClock, state.now_secs);
    });
    let after = state.shared.snapshot();
    if after.companion.mood != before.companion.mood
        || after.companion.hunger != before.companion.hunger
        || after.companion.reaction != before.companion.reaction
    {
        state.shared.persist();
    }
    tx.set_window_opacity(after.settings.opacity);
    state.shared.apply_window_flags();
    let interval = after.companion.frame_interval_secs();
    tx.wake_after(Duration::from_secs_f32(interval));
    true
}

pub fn care(state: &mut PetWindowState, action: CareAction) {
    let now = state.now_secs;
    state.shared.update(|file| {
        file.companion.apply_care(action, &SystemClock, now);
    });
}
