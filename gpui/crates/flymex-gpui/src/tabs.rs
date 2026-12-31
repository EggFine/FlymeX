use std::{cell::Cell, rc::Rc};

use gpui_kit::{
    App, Bounds, ElementId, Hsla, InteractiveElement, IntoElement, ParentElement, Pixels,
    RenderOnce, Role, ScrollHandle, SharedString, StatefulInteractiveElement, StyleRefinement,
    Styled, Window,
    base::{Button, Easing, StyledExt as _},
    div, linear_color_stop, linear_gradient, point,
    prelude::FluentBuilder,
    px, size,
};

use crate::{
    anim::{How, Motion, bezier, follow, lerp, ms, now, sine_in_out, sub, sub_n},
    basics::{Change, medium, styled},
    glyph::drawing,
    menu::anchor,
    scaffold::along,
    theme::{FlymeTheme, argb, mix},
    touch::Touch,
};

/// AloneTabContainer: separate capsules. Their fill fades over, the words change at once.
#[derive(IntoElement)]
pub struct FlymeTabs {
    id: ElementId,
    names: Vec<SharedString>,
    selected: usize,
    style: StyleRefinement,
    on_select: Option<Change<usize>>,
}

impl FlymeTabs {
    pub fn new(
        id: impl Into<ElementId>,
        names: impl IntoIterator<Item = impl Into<SharedString>>,
        selected: usize,
    ) -> Self {
        Self {
            id: id.into(),
            names: names.into_iter().map(Into::into).collect(),
            selected,
            style: StyleRefinement::default(),
            on_select: None,
        }
    }

    pub fn on_select(mut self, on: impl Fn(&usize, &mut Window, &mut App) + 'static) -> Self {
        self.on_select = Some(Rc::new(on));
        self
    }
}

styled!(FlymeTabs, FlymeSlideTabs);

impl RenderOnce for FlymeTabs {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let side = match self.names.len() {
            2 => 47.0,
            3 => 25.0,
            _ => 20.0,
        };
        let mut focus = Vec::new();
        let mut tabs = Vec::new();
        for (i, name) in self.names.into_iter().enumerate() {
            let on = i == self.selected;
            let id = sub_n(&self.id, "tab", i);
            let touch = Touch::new(&id, window, cx);
            focus.push(Some(touch.focus.clone()));
            let fill = follow(
                sub(&id, "fill"),
                if on { 1.0 } else { 0.0 },
                |_| How::Curve(ms(300), sine_in_out()),
                window,
                cx,
            );
            let select = self.on_select.clone();
            tabs.push(
                Button::new(id)
                    .track_focus(&touch.focus)
                    .role(Role::Tab)
                    .aria_selected(on)
                    .tab_stop(on)
                    .accessibility_label(name.clone())
                    .on_click(move |_, window, cx| {
                        if let Some(select) = &select {
                            select(&i, window, cx);
                        }
                    })
                    .relative()
                    .min_w_0()
                    .px(px(side))
                    .py(px(10.0))
                    .rounded_full()
                    .bg(mix(look.tones.track, look.colors.accent, fill))
                    .child(touch.ring(20.0, 2.0, look.colors.accent))
                    .child(
                        medium(
                            name,
                            if on {
                                argb(0xFFFFFFFF)
                            } else {
                                look.colors.primary_text
                            },
                            13.0,
                            19.0,
                        )
                        .truncate(),
                    ),
            );
        }
        let row = div()
            .w_full()
            .min_h(px(55.0))
            .px(px(15.0))
            .py(px(8.0))
            .flex()
            .items_center()
            .justify_center()
            .gap(px(16.0));
        along(row, focus, self.selected, self.on_select)
            .refine_style(&self.style)
            .id(self.id)
            .role(Role::TabList)
            .children(tabs)
    }
}

/// The line begins right below the names.
const TAB_FOOT: f32 = 9.0;

#[derive(Clone, Copy, Debug, PartialEq)]
struct TabLine {
    left: f32,
    right: f32,
}

fn line_move() -> Easing {
    bezier(0.17, 0.17, 0.2, 1.0)
}

/// The end that leads takes the way, the other one follows, so that the line grows by up to `stretch` at first.
fn slide_tab_line(time: f32, from: TabLine, to: TabLine, wide: f32, stretch: f32) -> TabLine {
    let more = if time < 0.325 {
        bezier(0.33, 0.0, 0.83, 0.83).sample(time / 0.325)
    } else {
        line_move().sample((1.0 - time) / 0.675)
    };
    let long = wide + more * stretch;
    let way = line_move().sample(time);
    if to.left >= from.left {
        let right = lerp(from.right, to.right, way);
        TabLine {
            left: right - long,
            right,
        }
    } else {
        let left = lerp(from.left, to.left, way);
        TabLine {
            left,
            right: left + long,
        }
    }
}

type Place = Rc<Cell<Bounds<Pixels>>>;

struct Strip {
    places: Vec<Place>,
    whole: Place,
    scroll: ScrollHandle,
    target: usize,
    from: Option<TabLine>,
    time: Motion,
    last: Rc<Cell<Option<TabLine>>>,
    /// The room in which the chosen one stands in the middle, or nothing where that is not done yet.
    centred: Rc<Cell<Option<f32>>>,
    names: Vec<SharedString>,
    slide: Option<Motion>,
}

/// MzActionBarTabContainer: names side by side, with a short line that slides below the chosen one. Where there are more than
/// fit, they scroll and the chosen one moves to the middle.
#[derive(IntoElement)]
pub struct FlymeSlideTabs {
    id: ElementId,
    names: Vec<SharedString>,
    selected: usize,
    ground: Option<Hsla>,
    style: StyleRefinement,
    on_select: Option<Change<usize>>,
}

impl FlymeSlideTabs {
    pub fn new(
        id: impl Into<ElementId>,
        names: impl IntoIterator<Item = impl Into<SharedString>>,
        selected: usize,
    ) -> Self {
        Self {
            id: id.into(),
            names: names.into_iter().map(Into::into).collect(),
            selected,
            ground: None,
            style: StyleRefinement::default(),
            on_select: None,
        }
    }

    /// The colour the names fade into at the ends, for tabs that do not lie on the page itself.
    pub fn ground(mut self, ground: Hsla) -> Self {
        self.ground = Some(ground);
        self
    }

    pub fn on_select(mut self, on: impl Fn(&usize, &mut Window, &mut App) + 'static) -> Self {
        self.on_select = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeSlideTabs {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (selected, count) = (self.selected, self.names.len());
        let strip = window.use_keyed_state(sub(&self.id, "strip"), cx, |_, _| Strip {
            places: Vec::new(),
            whole: Place::default(),
            scroll: ScrollHandle::new(),
            target: selected,
            from: None,
            time: Motion::at(1.0),
            last: Rc::default(),
            centred: Rc::default(),
            names: self.names.clone(),
            slide: None,
        });
        let time = now(cx);
        let (renamed, moved) = strip.update(cx, |s, _| {
            s.places.resize_with(count, Place::default);
            let renamed = s.names != self.names;
            if renamed {
                s.names = self.names.clone();
            }
            if s.target == selected {
                return (renamed, false);
            }
            // Another touch takes the line from where it just was
            s.target = selected;
            s.from = s.last.get();
            s.time.snap(0.0);
            s.time.go(1.0, How::Curve(ms(400), Easing::Linear), time);
            (renamed, true)
        });
        let (mut motion, places, whole, scroll, from, last, centred, mut slide) = {
            let s = strip.read(cx);
            (
                s.time.clone(),
                s.places.clone(),
                s.whole.clone(),
                s.scroll.clone(),
                s.from,
                s.last.clone(),
                s.centred.clone(),
                s.slide.clone(),
            )
        };
        let t = motion.sample(window, cx);
        // Where the chosen one stands in the middle
        let wanted = {
            let (places, whole, scroll) = (places.clone(), whole.clone(), scroll.clone());
            move || {
                let tab = places.get(selected)?.get();
                let room = f32::from(scroll.bounds().size.width);
                let most = f32::from(scroll.max_offset().x).max(0.0);
                let middle = f32::from(tab.center().x - whole.get().left());
                (room > 0.0).then_some((middle - room / 2.0).clamp(0.0, most))
            }
        };
        if renamed {
            // The places are only known when it is drawn
            centred.set(None);
            slide = None;
        } else if moved && let Some(to) = wanted() {
            let mut way = Motion::at(-f32::from(scroll.offset().x));
            way.go(to, How::Curve(ms(250), sine_in_out()), time);
            slide = Some(way);
        }
        if let Some(way) = &mut slide {
            let x = way.sample(window, cx);
            scroll.set_offset(point(px(-x), px(0.0)));
        }
        let slide = slide.filter(Motion::moves);
        strip.update(cx, |s, _| {
            s.time = motion;
            s.slide = slide;
        });

        // As in the firmware: two names stand further apart, three to five share the room evenly
        let side = if count == 2 { 42.0 } else { 17.0 };
        let least = match count {
            3 => 108.0,
            4 => 81.0,
            5 => 63.0,
            _ => 46.0,
        };
        let mut focus = Vec::new();
        let mut tabs = Vec::new();
        for (i, name) in self.names.into_iter().enumerate() {
            let on = i == selected;
            let id = sub_n(&self.id, "tab", i);
            let touch = Touch::new(&id, window, cx);
            focus.push(Some(touch.focus.clone()));
            let select = self.on_select.clone();
            let ink = if on {
                look.colors.accent
            } else {
                look.colors.primary_text
            };
            tabs.push(
                Button::new(id)
                    .track_focus(&touch.focus)
                    .role(Role::Tab)
                    .aria_selected(on)
                    .tab_stop(on)
                    .accessibility_label(name.clone())
                    .on_click(move |_, window, cx| {
                        if let Some(select) = &select {
                            select(&i, window, cx);
                        }
                    })
                    .relative()
                    .flex_none()
                    .min_w(px(least))
                    .min_h(px(39.0))
                    .px(px(side))
                    .py(px(TAB_FOOT))
                    .child(anchor(places[i].clone()))
                    .child(touch.ring(6.0, -3.0, look.colors.accent))
                    .child(medium(name, ink, 16.0, 21.0).max_w(px(180.0)).truncate()),
            );
        }
        let accent = look.colors.accent;
        let line = drawing({
            let (whole, scroll, kept) = (whole.clone(), scroll.clone(), strip.clone());
            move |bounds, window, cx| {
                let Some(tab) = places.get(selected) else {
                    return;
                };
                let middle = f32::from(tab.get().center().x - whole.get().left());
                let to = TabLine {
                    left: middle - 5.0,
                    right: middle + 5.0,
                };
                let now = match from {
                    Some(from) if t < 1.0 => slide_tab_line(t, from, to, 10.0, 14.0),
                    _ => to,
                };
                last.set(Some(now));
                let area = Bounds::new(
                    point(bounds.left() + px(now.left), bounds.bottom() - px(TAB_FOOT)),
                    size(px(now.right - now.left), px(3.0)),
                );
                window.paint_quad(gpui_kit::fill(area, accent).corner_radii(px(1.5)));
                // At first, and in another width or with other names, the chosen one is simply there
                let room = f32::from(scroll.bounds().size.width);
                if centred.replace(Some(room)) != Some(room)
                    && let Some(to) = wanted()
                    && (to + f32::from(scroll.offset().x)).abs() > 0.5
                {
                    scroll.set_offset(point(px(-to), px(0.0)));
                    kept.update(cx, |strip, _| strip.slide = None);
                    window.request_animation_frame();
                }
            }
        })
        .absolute()
        .inset_0();
        let ground = self.ground.unwrap_or(look.colors.page_background);
        // Names that go on beyond an edge fade there over 25
        let fade = drawing({
            let scroll = scroll.clone();
            move |bounds, window, _| {
                let before = (-f32::from(scroll.offset().x) / 25.0).clamp(0.0, 1.0);
                let after =
                    ((f32::from(scroll.max_offset().x + scroll.offset().x)) / 25.0).clamp(0.0, 1.0);
                for (much, left) in [(before, true), (after, false)] {
                    if much <= 0.0 {
                        continue;
                    }
                    let x = if left {
                        bounds.left()
                    } else {
                        bounds.right() - px(25.0)
                    };
                    let area =
                        Bounds::new(point(x, bounds.top()), size(px(25.0), bounds.size.height));
                    let (a, b) = if left { (much, 0.0) } else { (0.0, much) };
                    let paint = linear_gradient(
                        90.0,
                        linear_color_stop(ground.opacity(a), 0.0),
                        linear_color_stop(ground.opacity(b), 1.0),
                    );
                    window.paint_quad(gpui_kit::fill(area, paint));
                }
            }
        })
        .absolute()
        .inset_0();
        let row = div()
            .relative()
            .flex_none()
            .min_w_full()
            .flex()
            .items_center()
            .justify_center();
        div()
            .relative()
            .w_full()
            .child(
                div()
                    .id(sub(&self.id, "scroll"))
                    .w_full()
                    .flex()
                    .overflow_x_scroll()
                    .track_scroll(&scroll)
                    .child(
                        along(row, focus, selected, self.on_select)
                            .id(self.id)
                            .role(Role::TabList)
                            .child(anchor(whole))
                            .children(tabs)
                            .child(line),
                    ),
            )
            .child(fade)
            .refine_style(&self.style)
            .when(count == 0, |el| el.min_h(px(39.0)))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn the_line_leaves_and_arrives_ten_wide_and_is_longer_between() {
        let from = TabLine {
            left: 0.0,
            right: 10.0,
        };
        let to = TabLine {
            left: 100.0,
            right: 110.0,
        };
        let start = slide_tab_line(0.0, from, to, 10.0, 14.0);
        let end = slide_tab_line(1.0, from, to, 10.0, 14.0);
        assert!((start.left - 0.0).abs() < 0.1 && (start.right - 10.0).abs() < 0.1);
        assert!((end.left - 100.0).abs() < 0.1 && (end.right - 110.0).abs() < 0.1);
        let between = slide_tab_line(0.325, from, to, 10.0, 14.0);
        assert!(between.right - between.left > 20.0);
        let home = slide_tab_line(0.5, to, from, 10.0, 14.0);
        assert!(home.left < 100.0 && home.right > home.left + 10.0);
    }
}
