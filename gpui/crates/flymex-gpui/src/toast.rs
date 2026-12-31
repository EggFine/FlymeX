use std::{collections::HashMap, time::Instant};

use gpui_kit::{
    AnyElement, App, Global, InteractiveElement, IntoElement, ParentElement, Role, SharedString,
    StatefulInteractiveElement, Styled, Window, WindowId, anchored, base::TOP_PRIORITY, black,
    deferred, div, point, px, white,
};

use crate::{
    anim::{bezier, lerp, ms, now},
    basics::medium,
    glyph::{drawing, icons, paint_disc},
    menu::shadow,
    theme::{FlymeLook, FlymeTheme},
};

#[derive(Clone)]
struct Note {
    text: SharedString,
    done: bool,
    since: Instant,
}

#[derive(Default)]
struct Notes(HashMap<WindowId, Note>);

impl Global for Notes {}

/// Short messages on the page, one at a time. A [`crate::FlymeScaffold`] in the window shows them.
pub struct FlymeToast;

impl FlymeToast {
    /// A few words at the bottom.
    pub fn show(text: impl Into<SharedString>, window: &mut Window, cx: &mut App) {
        Self::put(text.into(), false, window, cx);
    }

    /// Says that something is done, with a tick in the middle of the window.
    pub fn done(text: impl Into<SharedString>, window: &mut Window, cx: &mut App) {
        Self::put(text.into(), true, window, cx);
    }

    fn put(text: SharedString, done: bool, window: &mut Window, cx: &mut App) {
        let id = window.window_handle().window_id();
        let since = now(cx);
        let note = Note { text, done, since };
        let stays = note.stays();
        cx.default_global::<Notes>().0.insert(id, note);
        window.refresh();
        window
            .spawn(cx, async move |cx| {
                cx.background_executor().timer(ms(stays)).await;
                // The frames of the way out follow by themselves
                cx.update(|window, _| window.refresh()).ok();
            })
            .detach();
    }

    /// What the window shows just now.
    pub fn current(window: &Window, cx: &App) -> Option<SharedString> {
        let id = window.window_handle().window_id();
        Some(cx.try_global::<Notes>()?.0.get(&id)?.text.clone())
    }
}

impl Note {
    fn fading(&self) -> u64 {
        if self.done { 500 } else { 150 }
    }

    /// Until it begins to leave.
    fn stays(&self) -> u64 {
        let arrives = if self.done { 500 } else { 200 };
        arrives
            + if self.text.chars().count() > 24 {
                3500
            } else {
                2000
            }
    }
}

/// Above everything else in the window. `bar` is the height of what stays at the foot of the page.
pub(crate) fn toast_host(bar: f32, window: &mut Window, cx: &mut App) -> Option<AnyElement> {
    let id = window.window_handle().window_id();
    let note = cx.try_global::<Notes>()?.0.get(&id)?.clone();
    let t = now(cx).saturating_duration_since(note.since).as_millis() as f32;
    let (fading, stays) = (note.fading() as f32, note.stays() as f32);
    if t >= stays + fading {
        cx.global_mut::<Notes>().0.remove(&id);
        return None;
    }
    let curve = bezier(0.65, 0.0, 0.35, 1.0);
    let part = |t: f32| (t / fading).clamp(0.0, 1.0);
    let fade = if t < stays {
        let p = part(t);
        if note.done {
            1.0 - (1.0 - p) * (1.0 - p)
        } else {
            curve.sample(p)
        }
    } else {
        let p = part(t - stays);
        1.0 - if note.done { p * p } else { curve.sample(p) }
    };
    let grow = if note.done || t >= 200.0 {
        1.0
    } else {
        lerp(0.8, 1.0, bezier(0.3, 1.15, 0.3, 1.0).sample(t / 200.0))
    };
    if t < fading.max(200.0) || t >= stays {
        window.request_animation_frame();
    }
    let look = FlymeTheme::look(window, cx);
    let screen = window.viewport_size();
    let words = if note.done {
        done(&note, &look)
    } else {
        plain(&note, &look, grow)
    };
    let host = div()
        .w(screen.width)
        .h(screen.height)
        .flex()
        .justify_center()
        .opacity(fade);
    let host = if note.done {
        host.items_center()
    } else {
        host.items_end().pb(px((bar + 12.0).max(70.0)))
    };
    Some(
        deferred(
            anchored()
                .position(point(px(0.0), px(0.0)))
                .child(host.child(words)),
        )
        .with_priority(TOP_PRIORITY)
        .into_any_element(),
    )
}

fn plain(note: &Note, look: &FlymeLook, s: f32) -> AnyElement {
    div()
        .id("flyme-toast")
        .role(Role::Status)
        .aria_label(note.text.clone())
        .min_w(px(128.0 * s))
        .max_w(px(320.0 * s))
        .px(px(18.0 * s))
        .py(px(12.0 * s))
        .flex()
        .justify_center()
        .rounded(px(8.0 * s))
        .bg(look.colors.card_surface)
        .border(px(0.5))
        .border_color(look.colors.divider)
        .shadow(shadow(24.0, 1.0))
        .child(
            medium(
                note.text.clone(),
                if look.is_dark { white() } else { black() },
                14.0 * s,
                20.0 * s,
            )
            .line_clamp(2),
        )
        .into_any_element()
}

fn done(note: &Note, look: &FlymeLook) -> AnyElement {
    let (accent, brand) = (look.colors.accent, look.tones.on_brand);
    div()
        .id("flyme-toast")
        .role(Role::Status)
        .aria_label(note.text.clone())
        .min_w(px(144.0))
        .px(px(16.0))
        .py(px(24.0))
        .flex()
        .flex_col()
        .items_center()
        .gap(px(12.0))
        .rounded(px(16.0))
        .bg(look.colors.card_surface)
        .shadow(shadow(60.0, 1.6))
        .child(
            drawing(move |bounds, window, _| {
                paint_disc(bounds.center(), 15.0, accent, window);
                icons::tick().paint(bounds.origin, 30.0 / 24.0, brand, 0.0, window);
            })
            .size(px(30.0)),
        )
        .child(
            medium(note.text.clone(), look.colors.primary_text, 14.0, 19.0)
                .max_w(px(142.0))
                .text_center()
                .line_clamp(2),
        )
        .into_any_element()
}
