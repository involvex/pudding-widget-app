use companion_core::{Placement, Settings};

use crate::shared::PlaceDisplay;

pub const TASKBAR_GAP: f32 = 12.0;
pub const MARGIN: f32 = 16.0;

pub fn primary_display(displays: &[rune::Display]) -> Option<&rune::Display> {
    displays.iter().find(|d| d.primary).or(displays.first())
}

pub fn place_display(display: &rune::Display) -> PlaceDisplay {
    PlaceDisplay {
        work: display.work_area(),
        scale: display.scale.max(0.01),
    }
}

pub fn physical_placement(
    display: PlaceDisplay,
    settings: &Settings,
    width: f32,
    height: f32,
) -> ((i32, i32), (u32, u32)) {
    let scale = display.scale.max(0.01) as f32;
    let ((wx, wy), (ww, wh)) = display.work;
    let work_x = wx as f32 / scale;
    let work_y = wy as f32 / scale;
    let work_w = ww as f32 / scale;
    let work_h = wh as f32 / scale;
    let (x, y) = match settings.placement {
        Placement::Free => (
            settings.free_x as f32 / scale,
            settings.free_y as f32 / scale,
        ),
        Placement::Taskbar => (
            work_x + (work_w - width) * 0.5,
            work_y + work_h - height - TASKBAR_GAP,
        ),
        Placement::BottomRight => (
            work_x + work_w - width - MARGIN,
            work_y + work_h - height - MARGIN,
        ),
        Placement::BottomLeft => (work_x + MARGIN, work_y + work_h - height - MARGIN),
        Placement::TopRight => (work_x + work_w - width - MARGIN, work_y + MARGIN),
        Placement::TopLeft => (work_x + MARGIN, work_y + MARGIN),
    };
    let px = (x * scale).round() as i32;
    let py = (y * scale).round() as i32;
    let pw = (width * scale).round().max(1.0) as u32;
    let ph = (height * scale).round().max(1.0) as u32;
    ((px, py), (pw, ph))
}

#[cfg(test)]
mod tests {
    use super::*;
    use companion_core::Settings;

    fn display() -> PlaceDisplay {
        PlaceDisplay {
            work: ((0, 0), (1920, 1080)),
            scale: 1.0,
        }
    }

    #[test]
    fn taskbar_preset_sits_above_the_work_area() {
        let settings = Settings::default();
        let ((x, y), (w, h)) = physical_placement(display(), &settings, 196.0, 220.0);
        assert_eq!((w, h), (196, 220));
        assert!((x as f32 - (1920.0 - 196.0) * 0.5).abs() < 1.0);
        assert!((y as f32 - (1080.0 - 220.0 - TASKBAR_GAP)).abs() < 1.0);
    }

    #[test]
    fn larger_size_keeps_the_taskbar_gap() {
        let settings = Settings::default();
        let (width, height) = (196.0 * 1.6, 220.0 * 1.6);
        let ((x, y), (w, h)) = physical_placement(display(), &settings, width, height);
        assert_eq!((w, h), (314, 352));
        assert!((x as f32 - (1920.0 - width) * 0.5).abs() < 1.0);
        assert!((y as f32 - (1080.0 - height - TASKBAR_GAP)).abs() < 1.0);
    }
}
