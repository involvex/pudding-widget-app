//! Map a desktop pointer to a calm nearby gaze.

pub const NEARBY: f32 = 260.0;

pub fn window_center_logical(placement: &rune::WindowPlacement) -> (f32, f32) {
    let scale = placement.scale.max(0.01) as f32;
    let (x, y) = placement.content_position;
    let (w, h) = placement.content_size;
    (
        (x as f32 + w as f32 * 0.5) / scale,
        (y as f32 + h as f32 * 0.5) / scale,
    )
}

pub fn from_pointer(
    pointer: (f32, f32),
    window_center: (f32, f32),
    nearby: f32,
) -> (f32, f32, bool) {
    let nearby = nearby.max(1.0);
    let dx = pointer.0 - window_center.0;
    let dy = pointer.1 - window_center.1;
    let distance = (dx * dx + dy * dy).sqrt();
    if distance > nearby {
        return (0.0, 0.0, false);
    }
    (
        (dx / nearby).clamp(-1.0, 1.0),
        (dy / nearby).clamp(-1.0, 1.0),
        true,
    )
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn nearby_pointer_looks_toward_the_mouse() {
        let (gx, gy, active) = from_pointer((160.0, 80.0), (100.0, 100.0), 200.0);
        assert!(active);
        assert!(gx > 0.2);
        assert!(gy < 0.0);
    }

    #[test]
    fn far_pointer_returns_to_a_resting_look() {
        let (gx, gy, active) = from_pointer((800.0, 40.0), (100.0, 100.0), 200.0);
        assert!(!active);
        assert_eq!((gx, gy), (0.0, 0.0));
    }
}
