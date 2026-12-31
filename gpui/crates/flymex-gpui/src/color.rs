use crate::theme::argb;
use gpui_kit::Hsla;

/// Hue in degrees, saturation and brightness from 0 to 1.
pub(crate) fn hsv(h: f32, s: f32, v: f32) -> Hsla {
    let part = |n: f32| {
        let k = (n + h / 60.0).rem_euclid(6.0);
        let x = v - v * s * k.min(4.0 - k).clamp(0.0, 1.0);
        (x * 255.0).round() as u32
    };
    argb(0xFF000000 | part(5.0) << 16 | part(3.0) << 8 | part(1.0))
}
