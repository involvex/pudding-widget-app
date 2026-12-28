use companion_core::{
    CareAction, Clock, Companion, CompanionKind, FixedClock, Mood, Pose, SaveFile, Settings,
    WidgetSnapshot, glance_save, load, save,
};

fn clock(hour: u8, unix: i64) -> FixedClock {
    FixedClock {
        unix_secs: unix,
        hour,
    }
}

#[test]
fn feed_lowers_hunger_and_sets_happy() {
    let clock = clock(14, 1_000);
    let mut pet = Companion::new(CompanionKind::Pudding, &clock);
    pet.hunger = 80;
    pet.apply_care(CareAction::Feed, &clock, 0.0);
    assert_eq!(pet.hunger, 52);
    assert_eq!(pet.mood, Mood::Happy);
    assert_eq!(pet.xp, 10);
}

#[test]
fn sleep_window_puts_the_pet_to_sleep() {
    let settings = Settings::default();
    let day = clock(14, 2_000);
    let night = clock(23, 2_000);
    let mut pet = Companion::new(CompanionKind::Momo, &day);
    pet.tick(&settings, &day, 0.0);
    assert_ne!(pet.mood, Mood::Sleeping);
    pet.tick(&settings, &night, 1.0);
    assert_eq!(pet.mood, Mood::Sleeping);
}

#[test]
fn wrapping_sleep_window_covers_midnight() {
    let settings = Settings {
        sleep_start: 23,
        sleep_end: 6,
        ..Settings::default()
    };
    assert!(settings.hour_in_sleep(23));
    assert!(settings.hour_in_sleep(0));
    assert!(settings.hour_in_sleep(5));
    assert!(!settings.hour_in_sleep(6));
    assert!(!settings.hour_in_sleep(14));
}

#[test]
fn glance_save_advances_hunger_while_the_studio_is_closed() {
    let start = clock(10, 10_000);
    let mut file = SaveFile {
        companion: Companion::new(CompanionKind::Pudding, &start),
        settings: Settings {
            sleep_enabled: false,
            ..Settings::default()
        },
    };
    file.companion.hunger = 20;
    file.companion.last_tick_unix = 10_000;
    file.companion.last_care_unix = 10_000;
    let later = clock(10, 10_000 + 8 * 3600);
    let snap = glance_save(&file, &later);
    assert!(snap.hunger > 20);
    assert_eq!(file.companion.hunger, 20);
}

#[test]
fn hunger_rises_over_time_and_stays_calm() {
    let settings = Settings {
        sleep_enabled: false,
        ..Settings::default()
    };
    let start = clock(10, 10_000);
    let mut pet = Companion::new(CompanionKind::Byte, &start);
    pet.hunger = 20;
    pet.last_tick_unix = 10_000;
    pet.last_care_unix = 10_000;
    let later = clock(10, 10_000 + 8 * 3600);
    pet.tick(&settings, &later, 1.0);
    assert!(pet.hunger > 20);
    assert_ne!(pet.mood, Mood::Sleeping);
    assert!(matches!(pet.mood, Mood::Hungry | Mood::Bored | Mood::Idle));
}

#[test]
fn hunger_rises_across_one_second_ticks() {
    let settings = Settings {
        sleep_enabled: false,
        ..Settings::default()
    };
    let start_unix = 10_000;
    let mut pet = Companion::new(CompanionKind::Pudding, &clock(10, start_unix));
    pet.hunger = 20;
    pet.last_tick_unix = start_unix;
    pet.last_care_unix = start_unix;
    for step in 1..=10 * 60 {
        pet.tick(&settings, &clock(10, start_unix + step), step as f32);
    }
    assert_eq!(pet.hunger, 20);
    assert_eq!(pet.last_tick_unix, start_unix);
    for step in (10 * 60 + 1)..=16 * 60 {
        pet.tick(&settings, &clock(10, start_unix + step), step as f32);
    }
    assert!(pet.hunger > 20);
    assert!(pet.last_tick_unix > start_unix);
}

#[test]
fn care_resets_the_hunger_clock() {
    let start = clock(14, 4_000);
    let mut pet = Companion::new(CompanionKind::Pudding, &start);
    pet.hunger = 40;
    pet.last_tick_unix = 3_100;
    pet.apply_care(CareAction::Pet, &start, 0.0);
    assert_eq!(pet.last_tick_unix, 4_000);
}

#[test]
fn care_is_ignored_while_sleeping_until_wake() {
    let settings = Settings::default();
    let night = clock(1, 5_000);
    let mut pet = Companion::new(CompanionKind::Biscuit, &night);
    pet.tick(&settings, &night, 0.0);
    assert_eq!(pet.mood, Mood::Sleeping);
    pet.apply_care(CareAction::Pet, &night, 0.0);
    assert_eq!(pet.mood, Mood::Sleeping);
    pet.apply_care(CareAction::Wake, &night, 0.1);
    pet.tick(&settings, &night, 0.2);
    assert_ne!(pet.mood, Mood::Sleeping);
}

#[test]
fn snapshot_is_glanceable_and_roundtrips() {
    let clock = clock(12, 8_000);
    let mut pet = Companion::new(CompanionKind::Pudding, &clock);
    pet.mood = Mood::Idle;
    let snap = WidgetSnapshot::from_companion(&pet);
    assert_eq!(snap.companion, "pudding");
    assert_eq!(snap.pose, Pose::Idle.id());
    assert!(snap.headline.contains("Pudding"));
    assert_eq!(snap.widget_background, "soft");
    assert!(snap.widget_clock);
    assert_eq!(snap.hunger, pet.hunger);
    pet.hunger = 80;
    pet.last_care_unix = 8_000 - 30;
    pet.tick(
        &Settings {
            sleep_enabled: false,
            ..Settings::default()
        },
        &clock,
        1.0,
    );
    let hungry = WidgetSnapshot::from_companion(&pet);
    assert_eq!(hungry.pose, Pose::Hungry.id());
    assert!(hungry.headline.contains("snack"));
    let json = serde_json::to_string(&snap).unwrap();
    let back: WidgetSnapshot = serde_json::from_str(&json).unwrap();
    assert_eq!(back, snap);
}

#[test]
fn old_settings_json_keeps_widget_defaults() {
    let json = r#"{
        "companion":"momo",
        "sleep_enabled":true,
        "sleep_start":23,
        "sleep_end":6,
        "always_on_top":true,
        "size":1.0,
        "opacity":1.0,
        "placement":"taskbar",
        "free_x":0,
        "free_y":0,
        "movement_mode":false,
        "click_through":false
    }"#;
    let settings: Settings = serde_json::from_str(json).unwrap();
    assert_eq!(settings.companion, CompanionKind::Momo);
    assert_eq!(
        settings.widget_background,
        companion_core::WidgetBackground::Soft
    );
    assert!(settings.widget_clock);
}

#[test]
fn save_roundtrip_keeps_settings_and_pet() {
    let dir = std::env::temp_dir().join(format!("pudding-core-{}", std::process::id()));
    let _ = std::fs::remove_dir_all(&dir);
    let clock = clock(9, 9_000);
    let file = SaveFile {
        companion: Companion::new(CompanionKind::Momo, &clock),
        settings: Settings {
            companion: CompanionKind::Momo,
            size: 1.2,
            ..Settings::default()
        },
    };
    save(&dir, &file).unwrap();
    let loaded = load(&dir);
    assert_eq!(loaded.companion.kind, CompanionKind::Momo);
    assert!((loaded.settings.size - 1.2).abs() < f32::EPSILON);
    let _ = std::fs::remove_dir_all(&dir);
}

#[test]
fn level_increases_after_enough_xp() {
    let clock = clock(11, 3_000);
    let mut pet = Companion::new(CompanionKind::Pudding, &clock);
    for _ in 0..10 {
        pet.apply_care(CareAction::Feed, &clock, 0.0);
        pet.reaction = None;
    }
    assert!(pet.level >= 2);
}

// Keep Clock in scope for the FixedClock impl.
#[allow(dead_code)]
fn _clock_hour(clock: &dyn Clock) -> u8 {
    clock.hour()
}
