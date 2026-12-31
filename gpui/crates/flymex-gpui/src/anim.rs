//! Curves and springs with the numbers of the Compose version.

use std::{f32::consts::PI, time::Duration};

use gpui_kit::{App, ElementId, Window, base::Easing};
use std::time::Instant;

/// The id of a part inside the control `id`.
pub(crate) fn sub(id: &ElementId, part: &'static str) -> ElementId {
    ElementId::NamedChild(std::sync::Arc::new(id.clone()), part.into())
}

pub(crate) fn sub_n(id: &ElementId, part: &'static str, n: usize) -> ElementId {
    ElementId::NamedChild(
        std::sync::Arc::new(id.clone()),
        format!("{part}-{n}").into(),
    )
}

pub(crate) fn ms(time: u64) -> Duration {
    Duration::from_millis(time)
}

/// A curve of `CubicBezierEasing`.
pub(crate) fn bezier(x1: f32, y1: f32, x2: f32, y2: f32) -> Easing {
    Easing::cubic_bezier(x1, y1, x2, y2).unwrap_or(Easing::Linear)
}

/// `AccelerateDecelerateInterpolator`, which Android takes where Flyme names no curve.
pub(crate) fn sine_in_out() -> Easing {
    Easing::Custom(std::rc::Rc::new(|t| 0.5 - (t * PI).cos() / 2.0))
}

pub(crate) fn lerp(a: f32, b: f32, t: f32) -> f32 {
    a + (b - a) * t
}

/// How a value gets to its target.
#[derive(Clone)]
pub(crate) enum How {
    Curve(Duration, Easing),
    /// Damping ratio and stiffness, as in Compose's `spring`.
    Spring(f32, f32),
}

/// A number on its way. It lives in keyed state and is asked for its value on every frame.
#[derive(Clone)]
pub(crate) struct Motion {
    from: f32,
    speed: f32,
    to: f32,
    start: Option<Instant>,
    how: How,
}

impl Motion {
    pub fn at(value: f32) -> Self {
        Self {
            from: value,
            speed: 0.0,
            to: value,
            start: None,
            how: How::Spring(1.0, 400.0),
        }
    }

    pub fn target(&self) -> f32 {
        self.to
    }

    pub fn snap(&mut self, value: f32) {
        *self = Self::at(value);
    }

    /// Sets out for `to`, from wherever the value is now. A target it already has changes nothing.
    pub fn go(&mut self, to: f32, how: How, now: Instant) {
        if self.to == to {
            return;
        }
        let (value, speed, _) = self.read(now);
        *self = Self {
            from: value,
            speed,
            to,
            start: Some(now),
            how,
        };
    }

    /// Value, speed per second, and whether it still moves.
    pub fn read(&self, now: Instant) -> (f32, f32, bool) {
        let Some(start) = self.start else {
            return (self.to, 0.0, false);
        };
        let t = now.saturating_duration_since(start).as_secs_f32();
        match &self.how {
            How::Curve(time, easing) => {
                let whole = time.as_secs_f32();
                if t >= whole {
                    (self.to, 0.0, false)
                } else {
                    (
                        lerp(self.from, self.to, easing.sample(t / whole)),
                        0.0,
                        true,
                    )
                }
            }
            How::Spring(ratio, stiffness) => {
                let w = stiffness.sqrt();
                let z = ratio.min(0.9999);
                let wd = w * (1.0 - z * z).sqrt();
                let a = self.from - self.to;
                let b = (self.speed + z * w * a) / wd;
                let e = (-z * w * t).exp();
                let (sin, cos) = (wd * t).sin_cos();
                let off = e * (a * cos + b * sin);
                let speed = e * ((b * wd - z * w * a) * cos - (a * wd + z * w * b) * sin);
                if e * (a.abs() + b.abs()) < 0.001 {
                    (self.to, 0.0, false)
                } else {
                    (self.to + off, speed, true)
                }
            }
        }
    }

    /// The value for this frame. While it moves, the next frame is asked for as well.
    pub fn sample(&mut self, window: &mut Window, cx: &mut App) -> f32 {
        if cx.reduce_motion() {
            self.snap(self.to);
        }
        let (value, _, moves) = self.read(now(cx));
        if moves {
            window.request_animation_frame();
        } else {
            self.start = None;
            self.from = self.to;
        }
        value
    }

    pub fn moves(&self) -> bool {
        self.start.is_some()
    }
}

pub(crate) fn now(cx: &App) -> Instant {
    cx.background_executor().now()
}

/// A value kept under `id` that follows `target`. It starts there without moving.
pub(crate) fn follow(
    id: ElementId,
    target: f32,
    how: impl FnOnce(f32) -> How,
    window: &mut Window,
    cx: &mut App,
) -> f32 {
    let state = window.use_keyed_state(id, cx, |_, _| Motion::at(target));
    let time = now(cx);
    let mut motion = state.read(cx).clone();
    let from = motion.read(time).0;
    motion.go(target, how(from), time);
    let value = motion.sample(window, cx);
    state.update(cx, |state, _| *state = motion);
    value
}

/// Milliseconds since `id` first showed, round and round. For what turns without an end.
pub(crate) fn turning(id: ElementId, period: u64, window: &mut Window, cx: &mut App) -> f32 {
    let time = now(cx);
    let start = *window.use_keyed_state(id, cx, move |_, _| time).read(cx);
    if !cx.reduce_motion() {
        window.request_animation_frame();
    }
    (time.saturating_duration_since(start).as_millis() as u64 % period) as f32
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_spring_starts_and_ends_where_it_should() {
        let now = Instant::now();
        let mut motion = Motion::at(0.0);
        motion.go(1.0, How::Spring(0.69, 570.0), now);
        assert!(motion.read(now).0.abs() < 1e-4);
        let peak = (0..60)
            .map(|i| motion.read(now + ms(i * 10)).0)
            .fold(0.0, f32::max);
        assert!(peak > 1.01 && peak < 1.1, "{peak}");
        assert_eq!(motion.read(now + ms(2000)), (1.0, 0.0, false));
    }

    #[test]
    fn a_new_target_takes_over_from_where_the_value_is() {
        let now = Instant::now();
        let mut motion = Motion::at(0.0);
        motion.go(1.0, How::Curve(ms(200), Easing::Linear), now);
        motion.go(0.0, How::Curve(ms(200), Easing::Linear), now + ms(100));
        assert!((motion.read(now + ms(100)).0 - 0.5).abs() < 0.01);
        assert_eq!(motion.read(now + ms(300)).0, 0.0);
    }
}
