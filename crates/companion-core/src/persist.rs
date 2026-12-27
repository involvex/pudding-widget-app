use std::fs;
use std::path::{Path, PathBuf};

use serde::{Deserialize, Serialize};

use crate::SAVE_FILE;
use crate::settings::Settings;
use crate::state::Companion;

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct SaveFile {
    pub companion: Companion,
    pub settings: Settings,
}

impl Default for SaveFile {
    fn default() -> Self {
        Self {
            companion: Companion::default(),
            settings: Settings::default(),
        }
    }
}

impl SaveFile {
    pub fn normalize(mut self) -> Self {
        self.settings = self.settings.clamp();
        self.companion.kind = self.settings.companion;
        self.companion.hunger = self.companion.hunger.min(100);
        self.companion.level = self.companion.level.max(1);
        self
    }
}

pub fn default_data_dir() -> PathBuf {
    if let Ok(dir) = std::env::var("PUDDING_DATA_DIR") {
        return PathBuf::from(dir);
    }
    if let Some(local) = std::env::var_os("LOCALAPPDATA") {
        return PathBuf::from(local).join("pudding");
    }
    if let Some(home) = std::env::var_os("HOME") {
        return PathBuf::from(home)
            .join(".local")
            .join("share")
            .join("pudding");
    }
    PathBuf::from("pudding-data")
}

pub fn save_path(dir: &Path) -> PathBuf {
    dir.join(SAVE_FILE)
}

pub fn load(dir: &Path) -> SaveFile {
    let path = save_path(dir);
    let Ok(bytes) = fs::read(&path) else {
        return SaveFile::default();
    };
    serde_json::from_slice::<SaveFile>(&bytes)
        .map(SaveFile::normalize)
        .unwrap_or_else(|_| {
            let backup = path.with_extension("json.invalid");
            let _ = fs::rename(&path, backup);
            SaveFile::default()
        })
}

pub fn save(dir: &Path, file: &SaveFile) -> Result<(), String> {
    fs::create_dir_all(dir).map_err(|e| e.to_string())?;
    let path = save_path(dir);
    let json = serde_json::to_vec_pretty(&file.clone().normalize()).map_err(|e| e.to_string())?;
    let tmp = path.with_extension("json.tmp");
    fs::write(&tmp, json).map_err(|e| e.to_string())?;
    fs::rename(&tmp, &path).map_err(|e| e.to_string())?;
    Ok(())
}
