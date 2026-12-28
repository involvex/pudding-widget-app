//! Shared glance rules for the widget and tests.
//!
//! Hunger rises by [`HUNGER_PER_HOUR`] while the studio is closed. The Android
//! widget mirrors these constants in Kotlin and must not load the Rust `.so`.

use crate::clock::Clock;
use crate::persist::SaveFile;
use crate::snapshot::WidgetSnapshot;

pub const HUNGER_PER_HOUR: f32 = 4.0;
pub const HUNGRY_AT: u8 = 70;
pub const BORED_AFTER_HOURS: i64 = 8;
pub const HAPPY_HOLD_SECS: i64 = 12;

/// Tick a saved companion to `clock` and return the widget snapshot.
pub fn glance_save(file: &SaveFile, clock: &dyn Clock) -> WidgetSnapshot {
    let mut file = file.clone();
    file.companion.tick(&file.settings, clock, 0.0);
    WidgetSnapshot::from_save(&file)
}
