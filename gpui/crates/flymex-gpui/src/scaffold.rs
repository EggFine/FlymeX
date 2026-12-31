use std::{cell::Cell, rc::Rc};

use gpui_kit::{
    AnyElement, App, Bounds, ClickEvent, Div, ElementId, InteractiveElement, IntoElement,
    ParentElement, Pixels, RenderOnce, Role, ScrollHandle, SharedString,
    StatefulInteractiveElement, Styled, Window, base::Button, div, prelude::FluentBuilder, px,
};

use crate::{
    FlymeBadge, FlymeBadgeBox, FlymeGlyph, FlymeMenu, FlymeMenuItem,
    anim::{How, Motion, bezier, ms, now, sub, sub_n},
    basics::{Change, Click, icon_button, medium, parent, text_button},
    glyph::icons,
    menu::anchor,
    theme::{FlymeLook, FlymeTheme},
    toast::toast_host,
    touch::Touch,
};

type Place = Rc<Cell<Bounds<Pixels>>>;

fn place(id: ElementId, window: &mut Window, cx: &mut App) -> Place {
    window
        .use_keyed_state(id, cx, |_, _| Place::default())
        .read(cx)
        .clone()
}

/// A page with its title bar. The actions are in the menu behind the three dots. Its children scroll below the title and run
/// on behind the bottom bar, with room at the end that keeps them clear of it. It also shows what [`crate::FlymeToast`] says.
#[derive(IntoElement)]
pub struct FlymeScaffold {
    id: ElementId,
    title: SharedString,
    on_back: Option<Click>,
    actions: Vec<FlymeMenuItem>,
    bottom_bar: Option<AnyElement>,
    title_bar: Option<AnyElement>,
    scroll: Option<ScrollHandle>,
    fixed: bool,
    children: Vec<AnyElement>,
}

parent!(FlymeScaffold);

impl FlymeScaffold {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            on_back: None,
            actions: Vec::new(),
            bottom_bar: None,
            title_bar: None,
            scroll: None,
            fixed: false,
            children: Vec::new(),
        }
    }

    /// The way back in front of the title. Without it the title starts at the edge.
    pub fn on_back(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_back = Some(Rc::new(on));
        self
    }

    pub fn actions(mut self, actions: impl IntoIterator<Item = FlymeMenuItem>) -> Self {
        self.actions = actions.into_iter().collect();
        self
    }

    pub fn bottom_bar(mut self, bar: impl IntoElement) -> Self {
        self.bottom_bar = Some(bar.into_any_element());
        self
    }

    /// Stands in place of the title, the way back and the menu for a while, as [`FlymeSelectBar`] does.
    pub fn title_bar(mut self, bar: impl IntoElement) -> Self {
        self.title_bar = Some(bar.into_any_element());
        self
    }

    pub fn track_scroll(mut self, scroll: &ScrollHandle) -> Self {
        self.scroll = Some(scroll.clone());
        self
    }

    /// The children fill the page and scroll by themselves, if at all.
    pub fn fixed(mut self) -> Self {
        self.fixed = true;
        self
    }
}

impl RenderOnce for FlymeScaffold {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let c = look.colors;
        let bar = place(sub(&self.id, "bar"), window, cx);
        let foot = if self.bottom_bar.is_some() {
            bar.get().size.height
        } else {
            px(0.0)
        };
        let title = match self.title_bar {
            Some(title) => title,
            None => {
                let back = self.on_back.map(|on| {
                    let id = sub(&self.id, "back");
                    let touch = Touch::new(&id, window, cx);
                    let button = Button::new(id)
                        .flex_none()
                        .size(px(48.0))
                        .accessibility_label(look.texts.back.clone())
                        .on_click(move |e, window, cx| on(e, window, cx));
                    icon_button(
                        &touch,
                        button,
                        &icons::back(),
                        24.0,
                        c.primary_text,
                        &look,
                        window,
                        cx,
                    )
                });
                let menu = (!self.actions.is_empty()).then(|| {
                    let open = window.use_keyed_state(sub(&self.id, "open"), cx, |_, _| false);
                    let shown = *open.read(cx);
                    let id = sub(&self.id, "more");
                    let touch = Touch::new(&id, window, cx);
                    let set = |to: bool| {
                        let open = open.clone();
                        move |_: &ClickEvent, _: &mut Window, cx: &mut App| {
                            open.update(cx, |open, cx| {
                                *open = to;
                                cx.notify();
                            })
                        }
                    };
                    let button = Button::new(id)
                        .size(px(48.0))
                        .accessibility_label(look.texts.more.clone())
                        .aria_expanded(shown)
                        .on_click(set(true));
                    let ink = c.primary_text.opacity(if shown { 0.2 } else { 1.0 });
                    div()
                        .relative()
                        .flex_none()
                        .child(icon_button(
                            &touch,
                            button,
                            &icons::more(),
                            24.0,
                            ink,
                            &look,
                            window,
                            cx,
                        ))
                        .child(
                            FlymeMenu::new(
                                sub(&self.id, "menu"),
                                look.texts.more.clone(),
                                self.actions,
                            )
                            .show(shown)
                            .on_dismiss(set(false)),
                        )
                });
                let edge = if back.is_some() { 2.0 } else { 16.0 };
                div()
                    .w_full()
                    .min_h(px(64.0))
                    .px(px(8.0))
                    .flex()
                    .items_center()
                    .children(back)
                    .child(
                        medium(self.title.clone(), c.primary_text, 20.0, 26.0)
                            .id(sub(&self.id, "title"))
                            .role(Role::Heading)
                            .aria_level(1)
                            .aria_label(self.title)
                            .flex_1()
                            .min_w_0()
                            .pl(px(edge))
                            .pr(px(12.0))
                            .py(px(8.0))
                            .line_clamp(2),
                    )
                    .children(menu)
                    .into_any_element()
            }
        };
        let content = div()
            .id(sub(&self.id, "content"))
            .absolute()
            .inset_0()
            .flex()
            .flex_col()
            .map(|el| {
                if self.fixed {
                    el.pb(foot).children(self.children)
                } else {
                    el.overflow_y_scroll()
                        .when_some(self.scroll, |el, scroll| el.track_scroll(&scroll))
                        .child(div().flex_none().w_full().pb(foot).children(self.children))
                }
            });
        let toast = toast_host(f32::from(foot), window, cx);
        div()
            .id(self.id)
            .relative()
            .size_full()
            .flex()
            .flex_col()
            .bg(c.page_background)
            .child(div().flex_none().w_full().child(title))
            .child(
                div()
                    .relative()
                    .flex_1()
                    .min_h_0()
                    .w_full()
                    .child(content)
                    .when_some(self.bottom_bar, |el, inner| {
                        let measured = bar.clone();
                        el.child(
                            div()
                                .absolute()
                                .left_0()
                                .right_0()
                                .bottom_0()
                                .child(
                                    gpui_kit::canvas(
                                        move |bounds, window, _| {
                                            if measured.replace(bounds).size != bounds.size {
                                                // What was drawn did not know this height yet
                                                window.request_animation_frame();
                                            }
                                        },
                                        |_, _, _, _| (),
                                    )
                                    .absolute()
                                    .inset_0(),
                                )
                                .child(inner),
                        )
                    }),
            )
            .children(toast)
    }
}

/// A section of the app in a [`FlymeBottomBar`].
pub struct FlymeBottomItem {
    text: SharedString,
    icon: FlymeGlyph,
    selected_icon: Option<FlymeGlyph>,
    enabled: bool,
    badge: Option<FlymeBadge>,
}

impl FlymeBottomItem {
    pub fn new(text: impl Into<SharedString>, icon: FlymeGlyph) -> Self {
        Self {
            text: text.into(),
            icon,
            selected_icon: None,
            enabled: true,
            badge: None,
        }
    }

    /// Shows while the section is open.
    pub fn selected_icon(mut self, icon: FlymeGlyph) -> Self {
        self.selected_icon = Some(icon);
        self
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    /// Lies on the upper outer corner of the icon: a dot within it, a number around it.
    pub fn badge(mut self, badge: FlymeBadge) -> Self {
        self.badge = Some(badge);
        self
    }
}

/// BottomNavigationView: the main sections of an app, for the foot of a [`FlymeScaffold`]. In a window that is wider than high,
/// the name stands beside the icon. The arrow keys go from one to the next.
#[derive(IntoElement)]
pub struct FlymeBottomBar {
    id: ElementId,
    items: Vec<FlymeBottomItem>,
    selected: usize,
    on_select: Option<Change<usize>>,
}

impl FlymeBottomBar {
    pub fn new(
        id: impl Into<ElementId>,
        items: impl IntoIterator<Item = FlymeBottomItem>,
        selected: usize,
    ) -> Self {
        Self {
            id: id.into(),
            items: items.into_iter().collect(),
            selected,
            on_select: None,
        }
    }

    pub fn on_select(mut self, on: impl Fn(&usize, &mut Window, &mut App) + 'static) -> Self {
        self.on_select = Some(Rc::new(on));
        self
    }
}

/// What [`FlymeBottomBar`] and [`FlymeSelectActions`] stand on.
fn foot_bar(look: &FlymeLook) -> Div {
    div()
        .w_full()
        .flex()
        .items_center()
        .px(px(20.0))
        .bg(look.colors.page_background)
}

#[allow(clippy::too_many_arguments)]
fn bar_item(
    id: ElementId,
    text: SharedString,
    icon: &FlymeGlyph,
    ink: gpui_kit::Hsla,
    enabled: bool,
    badge: Option<FlymeBadge>,
    look: &FlymeLook,
    window: &mut Window,
    cx: &mut App,
) -> (Button, Touch) {
    let touch = Touch::new(&id, window, cx);
    let hold = touch.hold(window, cx);
    let ink = ink.opacity(1.0 - 0.4 * hold);
    let s = 1.0 - 0.05 * hold;
    let screen = window.viewport_size();
    let wide = screen.width > screen.height;
    let picture = div()
        .size(px(24.0))
        .flex()
        .items_center()
        .justify_center()
        .child(icon.show(24.0 * s, ink));
    let picture = match badge {
        Some(badge) => FlymeBadgeBox::new(badge)
            .at_corner()
            .child(picture)
            .into_any_element(),
        None => picture.into_any_element(),
    };
    let button = touch
        .wire(Button::new(id), enabled, false)
        .track_focus(&touch.focus)
        .disabled(!enabled)
        .accessibility_label(text.clone())
        .relative()
        .flex_1()
        .min_w_0()
        .min_h(px(64.0))
        .gap(px(if wide { 8.0 } else { 2.0 }))
        .when(!wide, |el| el.flex_col())
        .child(touch.ring(10.0, -4.0, look.colors.accent))
        .child(picture)
        .child(
            medium(text, ink, 10.0 * s, 13.0)
                .px(px(5.0))
                .max_w_full()
                .truncate(),
        );
    (button, touch)
}

/// Left and right go to the neighbour that can be chosen, and take the focus along.
pub(crate) fn along(
    el: Div,
    focus: Vec<Option<gpui_kit::FocusHandle>>,
    selected: usize,
    on: Option<Change<usize>>,
) -> Div {
    el.on_key_down(move |event, window, cx| {
        let step: isize = match event.keystroke.key.as_str() {
            "left" => -1,
            "right" => 1,
            _ => return,
        };
        let mut next = selected as isize + step;
        while let Some(there) = usize::try_from(next).ok().and_then(|i| focus.get(i)) {
            if let Some(there) = there {
                cx.stop_propagation();
                there.focus(window, cx);
                if let Some(on) = &on {
                    on(&(next as usize), window, cx);
                }
                return;
            }
            next += step;
        }
    })
}

impl RenderOnce for FlymeBottomBar {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let mut focus = Vec::new();
        let mut items = Vec::new();
        for (i, item) in self.items.into_iter().enumerate() {
            let on = i == self.selected;
            let ink = match (item.enabled, on) {
                (false, _) => look.tones.hint,
                (true, true) => look.colors.accent,
                (true, false) => look.colors.primary_text,
            };
            let icon = item.selected_icon.filter(|_| on).unwrap_or(item.icon);
            let id = sub_n(&self.id, "item", i);
            let (button, touch) = bar_item(
                id,
                item.text,
                &icon,
                ink,
                item.enabled,
                item.badge,
                &look,
                window,
                cx,
            );
            focus.push(item.enabled.then(|| touch.focus.clone()));
            let select = self.on_select.clone();
            items.push(
                button
                    .role(Role::Tab)
                    .aria_selected(on)
                    .tab_stop(on)
                    .on_click(move |_, window, cx| {
                        if let Some(select) = &select {
                            select(&i, window, cx);
                        }
                    }),
            );
        }
        along(foot_bar(&look), focus, self.selected, self.on_select)
            .id(self.id)
            .role(Role::TabList)
            .children(items)
    }
}

/// Something that [`FlymeSelectActions`] can do with everything that is chosen.
pub struct FlymeSelectAction {
    text: SharedString,
    icon: FlymeGlyph,
    enabled: bool,
    on_click: Click,
}

impl FlymeSelectAction {
    pub fn new(
        text: impl Into<SharedString>,
        icon: FlymeGlyph,
        on_click: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static,
    ) -> Self {
        Self {
            text: text.into(),
            icon,
            enabled: true,
            on_click: Rc::new(on_click),
        }
    }

    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }
}

/// The split action bar: what can be done with the chosen things, for the foot of a [`FlymeScaffold`]. It rises as it appears.
#[derive(IntoElement)]
pub struct FlymeSelectActions {
    id: ElementId,
    actions: Vec<FlymeSelectAction>,
}

impl FlymeSelectActions {
    pub fn new(
        id: impl Into<ElementId>,
        actions: impl IntoIterator<Item = FlymeSelectAction>,
    ) -> Self {
        Self {
            id: id.into(),
            actions: actions.into_iter().collect(),
        }
    }
}

/// From 0 to 1 once, from the first time it is drawn.
pub(crate) fn appears(id: ElementId, how: How, window: &mut Window, cx: &mut App) -> f32 {
    let time = now(cx);
    let state = window.use_keyed_state(id, cx, |_, _| {
        let mut motion = Motion::at(0.0);
        motion.go(1.0, how, time);
        motion
    });
    let mut motion = state.read(cx).clone();
    let value = motion.sample(window, cx);
    state.update(cx, |state, _| *state = motion);
    value
}

impl RenderOnce for FlymeSelectActions {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let rise = How::Curve(ms(260), bezier(0.2, 0.028, 0.1, 1.0));
        let there = appears(sub(&self.id, "rise"), rise, window, cx);
        let items: Vec<_> = self
            .actions
            .into_iter()
            .enumerate()
            .map(|(i, action)| {
                let ink = if action.enabled {
                    look.colors.primary_text
                } else {
                    look.tones.hint
                };
                let on = action.on_click;
                bar_item(
                    sub_n(&self.id, "action", i),
                    action.text,
                    &action.icon,
                    ink,
                    action.enabled,
                    None,
                    &look,
                    window,
                    cx,
                )
                .0
                .on_click(move |e, window, cx| on(e, window, cx))
            })
            .collect();
        foot_bar(&look)
            .id(self.id)
            .role(Role::Toolbar)
            .overflow_hidden()
            .child(
                div()
                    .relative()
                    .top(px(64.0 * (1.0 - there)))
                    .w_full()
                    .flex()
                    .items_center()
                    .children(items),
            )
    }
}

/// MultiChoiceView: stands in place of the title while several things of a list are being chosen, as the title bar of a
/// [`FlymeScaffold`]. The title shows until something is chosen, then the count. Once all are chosen, the words at the end take
/// them back: [`FlymeSelectBar::on_select_all`] gets `false`.
#[derive(IntoElement)]
pub struct FlymeSelectBar {
    id: ElementId,
    title: SharedString,
    count: usize,
    total: usize,
    on_cancel: Option<Click>,
    on_select_all: Option<Change<bool>>,
}

impl FlymeSelectBar {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        count: usize,
        total: usize,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            count,
            total,
            on_cancel: None,
            on_select_all: None,
        }
    }

    pub fn on_cancel(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_cancel = Some(Rc::new(on));
        self
    }

    pub fn on_select_all(mut self, on: impl Fn(&bool, &mut Window, &mut App) + 'static) -> Self {
        self.on_select_all = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeSelectBar {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let texts = look.texts.clone();
        let all = self.total > 0 && self.count >= self.total;
        let there = appears(
            sub(&self.id, "there"),
            How::Curve(ms(200), bezier(0.4, 0.0, 0.2, 1.0)),
            window,
            cx,
        );
        let mut side = |part, words: SharedString, enabled: bool, on: Option<Click>| {
            let ink = if enabled {
                look.colors.primary_text
            } else {
                look.tones.hint
            };
            let pad = gpui_kit::Edges {
                top: px(13.0),
                bottom: px(13.0),
                left: px(6.0),
                right: px(6.0),
            };
            text_button(
                sub(&self.id, part),
                words,
                ink,
                (17.0, 22.0),
                pad,
                enabled,
                &look,
                on,
                window,
                cx,
            )
        };
        let cancel = side("cancel", texts.cancel.clone(), true, self.on_cancel);
        let words = if all {
            texts.select_none.clone()
        } else {
            texts.select_all.clone()
        };
        let every: Option<Click> = self.on_select_all.map(|on| {
            Rc::new(move |_: &ClickEvent, window: &mut Window, cx: &mut App| on(&!all, window, cx))
                as Click
        });
        let every = side("all", words, self.total > 0, every);
        let title = if self.count > 0 {
            (texts.selected)(self.count)
        } else {
            self.title
        };
        // Both ends grow alike, so the title stands in the middle unless it would touch one of them
        div()
            .w_full()
            .min_h(px(64.0))
            .flex()
            .items_center()
            .opacity(there)
            .child(
                div()
                    .flex_1()
                    .flex()
                    .justify_start()
                    .pl(px(12.0))
                    .pr(px(7.0))
                    .child(cancel),
            )
            .child(
                medium(title.clone(), look.colors.primary_text, 20.0, 26.0)
                    .id(sub(&self.id, "title"))
                    .role(Role::Heading)
                    .aria_label(title)
                    .min_w_0()
                    .text_center()
                    .line_clamp(2),
            )
            .child(
                div()
                    .flex_1()
                    .flex()
                    .justify_end()
                    .pl(px(7.0))
                    .pr(px(12.0))
                    .child(every),
            )
    }
}

/// Tells where `el` lies.
pub(crate) fn watched(el: Div, place: Place) -> Div {
    el.relative().child(anchor(place))
}
