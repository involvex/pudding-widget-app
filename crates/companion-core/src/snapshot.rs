use serde::{Deserialize, Serialize};

use crate::kind::CompanionKind;
use crate::mood::Mood;
use crate::persist::SaveFile;
use crate::settings::WidgetBackground;
use crate::state::Companion;

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "lowercase")]
pub enum Pose {
    #[default]
    Idle,
    Look,
    Happy,
    Sleep,
    Eat,
    Hungry,
}

impl Pose {
    pub fn id(self) -> &'static str {
        match self {
            Self::Idle => "idle",
            Self::Look => "look",
            Self::Happy => "happy",
            Self::Sleep => "sleep",
            Self::Eat => "eat",
            Self::Hungry => "hungry",
        }
    }

    pub fn from_companion(companion: &Companion) -> Self {
        if companion.mood == Mood::Sleeping {
            return Self::Sleep;
        }
        match companion.reaction {
            Some(crate::care::CareAction::Feed) => Self::Eat,
            Some(_) => Self::Happy,
            None if companion.mood == Mood::Happy => Self::Happy,
            None if companion.mood == Mood::Hungry => Self::Hungry,
            None if companion.gaze_active => Self::Look,
            None => Self::Idle,
        }
    }
}

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
#[serde(default)]
pub struct WidgetSnapshot {
    pub companion: String,
    pub display_name: String,
    pub mood: String,
    pub pose: String,
    pub headline: String,
    pub sleeping: bool,
    pub level: u32,
    pub hunger: u8,
    pub widget_background: String,
    pub widget_clock: bool,
}

impl WidgetSnapshot {
    pub fn from_companion(companion: &Companion) -> Self {
        Self::from_parts(companion, WidgetBackground::Soft, true)
    }

    pub fn from_save(file: &SaveFile) -> Self {
        Self::from_parts(
            &file.companion,
            file.settings.widget_background,
            file.settings.widget_clock,
        )
    }

    fn from_parts(companion: &Companion, background: WidgetBackground, widget_clock: bool) -> Self {
        let kind = companion.kind;
        Self {
            companion: kind.id().to_string(),
            display_name: kind.display_name().to_string(),
            mood: companion.mood.id().to_string(),
            pose: Pose::from_companion(companion).id().to_string(),
            headline: headline(kind, companion.mood),
            sleeping: companion.mood == Mood::Sleeping,
            level: companion.level,
            hunger: companion.hunger,
            widget_background: background.id().to_string(),
            widget_clock: widget_clock,
        }
    }
}

impl Default for WidgetSnapshot {
    fn default() -> Self {
        Self::from_companion(&Companion::default())
    }
}

fn headline(kind: CompanionKind, mood: Mood) -> String {
    let name = kind.display_name();
    match mood {
        Mood::Sleeping => format!("{name} is sleeping"),
        Mood::Hungry => format!("{name} would like a snack"),
        Mood::Happy => format!("{name} is happy"),
        Mood::Bored => format!("{name} is looking around"),
        Mood::Idle => format!("{name} is resting"),
    }
}
