use std::path::PathBuf;
use std::time::Duration;

use companion_core::{
    SNAPSHOT_FILE, SaveFile, SystemClock, WidgetSnapshot, default_data_dir, load, save,
};
use rune::Tx;

#[derive(Clone, Debug)]
pub struct StudioState {
    pub file: SaveFile,
    pub dir: PathBuf,
    pub now_secs: f32,
}

impl StudioState {
    pub fn load() -> Self {
        let dir = data_dir();
        let mut file = load(&dir);
        file.companion.clear_reaction();
        file.companion.tick(&file.settings, &SystemClock, 0.0);
        let state = Self {
            file,
            dir,
            now_secs: 0.0,
        };
        let _ = save(&state.dir, &state.file);
        publish_widget(&state.dir, &state.file);
        state
    }

    pub fn ephemeral() -> Self {
        Self {
            file: SaveFile::default(),
            dir: std::env::temp_dir().join("pudding-ephemeral"),
            now_secs: 0.0,
        }
    }
}

pub fn poll(state: &mut StudioState, now: f64, tx: &mut Tx) -> bool {
    let now_secs = now as f32;
    let before_mood = state.file.companion.mood;
    let before_hunger = state.file.companion.hunger;
    let before_reaction = state.file.companion.reaction;
    state.now_secs = now_secs;
    state
        .file
        .companion
        .tick(&state.file.settings, &SystemClock, now_secs);
    let changed = state.file.companion.mood != before_mood
        || state.file.companion.hunger != before_hunger
        || state.file.companion.reaction != before_reaction;
    if changed {
        publish_widget(&state.dir, &state.file);
        let _ = save(&state.dir, &state.file);
    }
    tx.wake_after(Duration::from_secs_f32(
        state.file.companion.frame_interval_secs(),
    ));
    true
}

pub fn data_dir() -> PathBuf {
    #[cfg(target_os = "android")]
    if let Some(dir) = rune::android::files_dir() {
        return dir;
    }
    if let Some(dirs) = rune::dirs::AppDirs::new(companion_core::APP_ID) {
        return dirs.data().to_path_buf();
    }
    default_data_dir()
}

pub fn publish_widget(dir: &std::path::Path, file: &SaveFile) {
    let snap = WidgetSnapshot::from_save(file);
    let Ok(json) = serde_json::to_vec_pretty(&snap) else {
        return;
    };
    let dst = dir.join(SNAPSHOT_FILE);
    let tmp = dir.join("widget_snapshot.json.tmp");
    if std::fs::create_dir_all(dir).is_err() {
        return;
    }
    if std::fs::write(&tmp, json).is_ok() {
        let _ = std::fs::rename(&tmp, &dst);
        #[cfg(target_os = "android")]
        {
            let _ = rune::android::request_widget_update(".CompanionWidgetProvider");
        }
    }
}
