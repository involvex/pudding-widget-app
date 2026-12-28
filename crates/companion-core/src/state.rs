use serde::{Deserialize, Serialize};

use crate::care::CareAction;
use crate::clock::Clock;
use crate::glance::{BORED_AFTER_HOURS, HAPPY_HOLD_SECS, HUNGER_PER_HOUR, HUNGRY_AT};
use crate::kind::CompanionKind;
use crate::mood::Mood;
use crate::settings::Settings;

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct Companion {
    pub kind: CompanionKind,
    pub mood: Mood,
    pub hunger: u8,
    pub xp: u32,
    pub level: u32,
    pub last_care_unix: i64,
    pub last_tick_unix: i64,
    pub reaction: Option<CareAction>,
    pub reaction_until: f32,
    pub gaze_x: f32,
    pub gaze_y: f32,
    pub gaze_active: bool,
    pub awake_override: bool,
}

impl Default for Companion {
    fn default() -> Self {
        Self {
            kind: CompanionKind::Pudding,
            mood: Mood::Idle,
            hunger: 28,
            xp: 0,
            level: 1,
            last_care_unix: 0,
            last_tick_unix: 0,
            reaction: None,
            reaction_until: 0.0,
            gaze_x: 0.0,
            gaze_y: 0.0,
            gaze_active: false,
            awake_override: false,
        }
    }
}

impl Companion {
    pub fn new(kind: CompanionKind, clock: &dyn Clock) -> Self {
        let now = clock.unix_secs();
        Self {
            kind,
            last_care_unix: now,
            last_tick_unix: now,
            ..Self::default()
        }
    }

    pub fn xp_for_level(level: u32) -> u32 {
        level.saturating_mul(100)
    }

    pub fn apply_care(&mut self, action: CareAction, clock: &dyn Clock, now_secs: f32) {
        let now = clock.unix_secs();
        if action == CareAction::Wake {
            self.awake_override = true;
        }
        if self.mood == Mood::Sleeping && action != CareAction::Wake {
            return;
        }
        self.hunger = (i16::from(self.hunger) + action.hunger_delta()).clamp(0, 100) as u8;
        self.xp = self.xp.saturating_add(action.xp());
        while self.xp >= Self::xp_for_level(self.level) {
            self.xp -= Self::xp_for_level(self.level);
            self.level = self.level.saturating_add(1);
        }
        self.last_care_unix = now;
        self.last_tick_unix = now;
        self.reaction = Some(action);
        self.reaction_until = now_secs + action.reaction_secs();
        self.mood = Mood::Happy;
    }

    pub fn clear_reaction(&mut self) {
        self.reaction = None;
        self.reaction_until = 0.0;
    }

    pub fn set_gaze(&mut self, x: f32, y: f32, active: bool) {
        self.gaze_x = x.clamp(-1.0, 1.0);
        self.gaze_y = y.clamp(-1.0, 1.0);
        self.gaze_active = active;
    }

    pub fn tick(&mut self, settings: &Settings, clock: &dyn Clock, now_secs: f32) {
        let now = clock.unix_secs();
        self.advance_hunger(now);
        if self.reaction.is_some() && now_secs >= self.reaction_until {
            self.reaction = None;
        }
        self.refresh_mood(settings, clock, now);
    }

    fn advance_hunger(&mut self, now: i64) {
        if self.last_tick_unix <= 0 {
            self.last_tick_unix = now;
            return;
        }
        if now <= self.last_tick_unix {
            return;
        }
        // Keep last_tick_unix as the hunger anchor. Live polls are often
        // shorter than a second, so advancing the clock here would freeze hunger.
        if self.hunger >= 100 {
            self.last_tick_unix = now;
            return;
        }
        let elapsed = (now - self.last_tick_unix) as f32;
        if elapsed < 1.0 {
            return;
        }
        let gain = (elapsed / 3600.0) * HUNGER_PER_HOUR;
        if gain >= 1.0 {
            self.hunger = (f32::from(self.hunger) + gain).clamp(0.0, 100.0) as u8;
            self.last_tick_unix = now;
        } else if elapsed >= 900.0 {
            self.hunger = self.hunger.saturating_add(1).min(100);
            self.last_tick_unix = now;
        }
    }

    fn refresh_mood(&mut self, settings: &Settings, clock: &dyn Clock, now: i64) {
        let sleeping = settings.hour_in_sleep(clock.hour()) && !self.awake_override;
        if !settings.hour_in_sleep(clock.hour()) {
            self.awake_override = false;
        }
        if sleeping {
            self.mood = Mood::Sleeping;
            self.reaction = None;
            return;
        }
        if self.reaction.is_some() || now - self.last_care_unix <= HAPPY_HOLD_SECS {
            self.mood = Mood::Happy;
            return;
        }
        if self.hunger >= HUNGRY_AT {
            self.mood = Mood::Hungry;
            return;
        }
        let idle_hours = (now - self.last_care_unix).max(0) / 3600;
        if idle_hours >= BORED_AFTER_HOURS {
            self.mood = Mood::Bored;
            return;
        }
        self.mood = Mood::Idle;
    }

    pub fn frame_interval_secs(&self) -> f32 {
        if self.mood == Mood::Sleeping {
            0.5
        } else if self.reaction.is_some() || self.gaze_active {
            1.0 / 24.0
        } else {
            1.0 / 12.0
        }
    }
}
