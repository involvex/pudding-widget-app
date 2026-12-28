#![forbid(unsafe_code)]

//! Portable companion rules: care, sleep, mood, snapshots, and persistence.

mod care;
mod clock;
mod glance;
mod kind;
mod mood;
mod persist;
mod settings;
mod snapshot;
mod state;

pub use care::CareAction;
pub use clock::{Clock, FixedClock, SystemClock};
pub use glance::{BORED_AFTER_HOURS, HAPPY_HOLD_SECS, HUNGER_PER_HOUR, HUNGRY_AT, glance_save};
pub use kind::CompanionKind;
pub use mood::Mood;
pub use persist::{SaveFile, default_data_dir, load, save, save_path};
pub use settings::{Placement, Settings, WidgetBackground};
pub use snapshot::{Pose, WidgetSnapshot};
pub use state::Companion;

pub const APP_ID: &str = "dev.involvex.pudding";
pub const SNAPSHOT_FILE: &str = "widget_snapshot.json";
pub const SAVE_FILE: &str = "companion.json";
