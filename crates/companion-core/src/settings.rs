use serde::{Deserialize, Serialize};

use crate::kind::CompanionKind;

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "kebab-case")]
pub enum Placement {
    #[default]
    Taskbar,
    BottomRight,
    BottomLeft,
    TopRight,
    TopLeft,
    Free,
}

impl Placement {
    pub const PRESETS: [Self; 5] = [
        Self::Taskbar,
        Self::BottomRight,
        Self::BottomLeft,
        Self::TopRight,
        Self::TopLeft,
    ];

    pub fn label(self) -> &'static str {
        match self {
            Self::Taskbar => "Taskbar",
            Self::BottomRight => "Bottom right",
            Self::BottomLeft => "Bottom left",
            Self::TopRight => "Top right",
            Self::TopLeft => "Top left",
            Self::Free => "Custom",
        }
    }
}

#[derive(Clone, Copy, Debug, Default, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "kebab-case")]
pub enum WidgetBackground {
    Solid,
    #[default]
    Soft,
    Clear,
}

impl WidgetBackground {
    pub const ALL: [Self; 3] = [Self::Solid, Self::Soft, Self::Clear];

    pub fn id(self) -> &'static str {
        match self {
            Self::Solid => "solid",
            Self::Soft => "soft",
            Self::Clear => "clear",
        }
    }

    pub fn label(self) -> &'static str {
        match self {
            Self::Solid => "Solid",
            Self::Soft => "Soft",
            Self::Clear => "Clear",
        }
    }
}

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
#[serde(default)]
pub struct Settings {
    pub companion: CompanionKind,
    pub sleep_enabled: bool,
    pub sleep_start: u8,
    pub sleep_end: u8,
    pub always_on_top: bool,
    pub size: f32,
    pub opacity: f32,
    pub placement: Placement,
    pub free_x: i32,
    pub free_y: i32,
    pub movement_mode: bool,
    pub click_through: bool,
    pub widget_background: WidgetBackground,
    pub widget_clock: bool,
}

impl Default for Settings {
    fn default() -> Self {
        Self {
            companion: CompanionKind::Pudding,
            sleep_enabled: true,
            sleep_start: 23,
            sleep_end: 6,
            always_on_top: true,
            size: 1.0,
            opacity: 1.0,
            placement: Placement::Taskbar,
            free_x: 0,
            free_y: 0,
            movement_mode: false,
            click_through: false,
            widget_background: WidgetBackground::Soft,
            widget_clock: true,
        }
    }
}

impl Settings {
    pub fn clamp(mut self) -> Self {
        self.sleep_start %= 24;
        self.sleep_end %= 24;
        self.size = self.size.clamp(0.7, 1.6);
        self.opacity = self.opacity.clamp(0.35, 1.0);
        if self.movement_mode {
            self.click_through = false;
        }
        self
    }

    pub fn hour_in_sleep(&self, hour: u8) -> bool {
        if !self.sleep_enabled {
            return false;
        }
        let start = self.sleep_start;
        let end = self.sleep_end;
        if start == end {
            return false;
        }
        if start < end {
            hour >= start && hour < end
        } else {
            hour >= start || hour < end
        }
    }
}
