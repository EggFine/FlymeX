use std::rc::Rc;

use gpui_kit::{
    AnyElement, App, AppContext as _, Bounds, ClickEvent, ElementId, Entity, FontWeight,
    InteractiveElement, IntoElement, ListAlignment, ListOffset, ListState, ParentElement,
    RenderOnce, Role, SharedString, StatefulInteractiveElement, StyleRefinement, Styled,
    Subscription, Window,
    base::{
        Button, Checkbox, CheckboxState, Input, Radio, StyledExt as _,
        input::{InputEvent, InputState},
    },
    div, list,
    prelude::FluentBuilder,
    px,
};
use unicode_normalization::UnicodeNormalization;

use crate::{
    FlymeCheck, FlymeLoading, FlymeScrim,
    anim::{How, Motion, bezier, follow, ms, now, sub, sub_n},
    basics::{Change, Click, medium, styled, text, text_button},
    glyph::{drawing, icons, paint_disc},
    panel::dress,
    slide::{Slide, Step},
    theme::{FlymeTheme, argb, mix},
    touch::Touch,
    window::{Moves, layer},
};

type Content = Box<dyn FnOnce(&mut Window, &mut App) -> AnyElement>;

/// The LitePopup of Flyme Settings: a tall window over the page, rounded at the top, for a [`FlymePicker`] or anything with a
/// [`FlymePickerBar`]. A drag on the bar takes the window along and closes it.
#[derive(IntoElement)]
pub struct FlymePickerWindow {
    id: ElementId,
    label: SharedString,
    show: bool,
    on_dismiss: Option<Click>,
    content: Option<Content>,
}

impl FlymePickerWindow {
    /// The label is what a screen reader calls the window.
    pub fn new(id: impl Into<ElementId>, label: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            label: label.into(),
            show: false,
            on_dismiss: None,
            content: None,
        }
    }

    pub fn show(mut self, show: bool) -> Self {
        self.show = show;
        self
    }

    pub fn on_dismiss(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_dismiss = Some(Rc::new(on));
        self
    }

    /// Made only while the window can be seen, so its state begins anew each time.
    pub fn content<E: IntoElement>(
        mut self,
        content: impl FnOnce(&mut Window, &mut App) -> E + 'static,
    ) -> Self {
        self.content = Some(Box::new(|window, cx| {
            content(window, cx).into_any_element()
        }));
        self
    }
}

impl RenderOnce for FlymePickerWindow {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let shade = |time| How::Curve(ms(time), bezier(0.33, 0.0, 0.67, 1.0));
        let moves = Moves {
            enter: Box::new(|_| How::Spring(0.88, 340.0)),
            leave: Box::new(|_| How::Spring(0.93, 400.0)),
            shade: (shade(100), shade(300)),
            gone: 0.0,
            waits: false,
        };
        let (id, content) = (self.id, self.content);
        layer(
            &id,
            self.label,
            self.show,
            self.on_dismiss,
            moves,
            window,
            cx,
            |stage, window, cx| {
                let high = f32::from(stage.screen.height) - 16.0;
                // How far the hand has pulled it down
                let pull = window.use_keyed_state(sub(&id, "pull"), cx, |_, _| Motion::at(0.0));
                let mut motion = pull.read(cx).clone();
                let pulled = motion.sample(window, cx);
                pull.update(cx, |pull, _| *pull = motion);
                let slide = Slide::new(sub(&id, "slide"), window, cx);
                let grab = window.use_keyed_state(sub(&id, "grab"), cx, |_, _| 0.0f32);
                let close = stage.close.clone();
                let handle = slide.area(
                    0.0,
                    |_, _, _| true,
                    move |hand, window, cx| {
                        if hand.step == Step::Start {
                            grab.update(cx, |grab, _| *grab = hand.top);
                        }
                        let way = (hand.top - *grab.read(cx)).max(0.0);
                        if hand.step != Step::End {
                            pull.update(cx, |pull, _| pull.snap(way));
                        } else if way > 60.0 {
                            close(&ClickEvent::default(), window, cx);
                        } else {
                            let time = now(cx);
                            pull.update(cx, |pull, _| pull.go(0.0, How::Spring(0.98, 300.0), time));
                        }
                    },
                );
                let close = stage.close.clone();
                div()
                    .size_full()
                    .child(
                        FlymeScrim::new(look.tones.picker_dim, stage.shade)
                            .on_dismiss(move |e, window, cx| close(e, window, cx)),
                    )
                    .child(
                        div()
                            .absolute()
                            .left_0()
                            .right_0()
                            .top(px(16.0 + (high * (1.0 - stage.amount)).max(-16.0) + pulled))
                            .h(px(high + 16.0))
                            .flex()
                            .justify_center()
                            .child(
                                div()
                                    .id(sub(&id, "window"))
                                    .relative()
                                    .occlude()
                                    .w_full()
                                    .max_w(px(580.0))
                                    .h_full()
                                    .pb(px(16.0))
                                    .rounded_t(px(24.0))
                                    .bg(look.tones.picker)
                                    .child(
                                        div()
                                            .absolute()
                                            .top_0()
                                            .left_0()
                                            .right_0()
                                            .h(px(64.0))
                                            .child(handle),
                                    )
                                    .children(content.map(|content| content(window, cx))),
                            ),
                    )
                    .into_any_element()
            },
        )
        .unwrap_or_else(|| div().into_any_element())
    }
}

/// The control title bar of a LitePopup.
#[derive(IntoElement)]
pub struct FlymePickerBar {
    id: ElementId,
    title: SharedString,
    enabled: bool,
    ok: Option<SharedString>,
    on_cancel: Option<Click>,
    on_confirm: Option<Click>,
}

impl FlymePickerBar {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            enabled: true,
            ok: None,
            on_cancel: None,
            on_confirm: None,
        }
    }

    /// Whether what is chosen can be confirmed.
    pub fn enabled(mut self, enabled: bool) -> Self {
        self.enabled = enabled;
        self
    }

    /// Another word than [`crate::FlymeTexts::ok`].
    pub fn ok(mut self, ok: impl Into<SharedString>) -> Self {
        self.ok = Some(ok.into());
        self
    }

    pub fn on_cancel(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_cancel = Some(Rc::new(on));
        self
    }

    pub fn on_confirm(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_confirm = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymePickerBar {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let pad = gpui_kit::Edges {
            top: px(14.0),
            bottom: px(14.0),
            left: px(12.0),
            right: px(12.0),
        };
        let mut side = |part, words, enabled: bool, on| {
            let ink = if enabled {
                look.colors.accent
            } else {
                look.tones.hint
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
        let cancel = side("cancel", look.texts.cancel.clone(), true, self.on_cancel);
        let ok = side(
            "ok",
            self.ok.unwrap_or_else(|| look.texts.ok.clone()),
            self.enabled,
            self.on_confirm,
        );
        div()
            .flex_none()
            .w_full()
            .min_h(px(64.0))
            .px(px(6.0))
            .flex()
            .items_center()
            .child(cancel)
            .child(
                medium(self.title.clone(), look.colors.primary_text, 20.0, 26.0)
                    .id(sub(&self.id, "title"))
                    .role(Role::Heading)
                    .aria_label(self.title)
                    .flex_1()
                    .min_w_0()
                    .px(px(6.0))
                    .text_center()
                    .line_clamp(2),
            )
            .child(ok)
    }
}

/// mc_search_layout: a field 38 high in a strip of 64. What is typed belongs to the [`InputState`] of GPUI Kit.
#[derive(IntoElement)]
pub struct FlymeSearchField {
    state: Entity<InputState>,
    style: StyleRefinement,
}

styled!(FlymeSearchField);

impl FlymeSearchField {
    pub fn new(state: &Entity<InputState>) -> Self {
        Self {
            state: state.clone(),
            style: StyleRefinement::default(),
        }
    }
}

impl RenderOnce for FlymeSearchField {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, tones) = (look.colors, look.tones);
        if self.state.read(cx).presentation().placeholder().is_empty() {
            let words = look.texts.search.clone();
            self.state
                .update(cx, |state, cx| state.set_placeholder(words, window, cx));
        }
        dress(
            &self.state,
            Some(look.texts.search.clone()),
            c.primary_text,
            tones.strong,
            c.accent,
            cx,
        );
        let empty = self.state.read(cx).value().is_empty();
        let id: ElementId = ("flyme-search", self.state.entity_id()).into();
        let clear = (!empty).then(|| {
            let id = sub(&id, "clear");
            let touch = Touch::new(&id, window, cx);
            let hold = touch.hold(window, cx);
            let state = self.state.clone();
            touch
                .wire(Button::new(id), true, false, cx)
                .track_focus(&touch.focus)
                .accessibility_label(look.texts.clear.clone())
                .on_click(move |_, window, cx| {
                    state.update(cx, |state, cx| {
                        state.set_value("", window, cx);
                        state.focus(window, cx);
                    })
                })
                .relative()
                .flex_none()
                .w(px(34.0))
                .h(px(38.0))
                .child(touch.ring(8.0, -4.0, c.accent))
                .child(
                    div()
                        .size(px(14.7))
                        .rounded_full()
                        .bg(argb(0x594D4D4D).opacity(1.0 - 0.5 * hold))
                        .flex()
                        .items_center()
                        .justify_center()
                        .child(icons::clear().show(10.3, argb(0xFFFFFFFF))),
                )
        });
        div()
            .flex_none()
            .w_full()
            .min_h(px(64.0))
            .px(px(20.0))
            .flex()
            .items_center()
            .child(
                div()
                    .w_full()
                    .h(px(38.0))
                    .rounded(px(8.0))
                    .bg(tones.track)
                    .pl(px(8.0))
                    .flex()
                    .items_center()
                    .child(icons::search().show(16.0, tones.strong))
                    .child(
                        div()
                            .flex_1()
                            .min_w_0()
                            .pl(px(7.0))
                            .text_size(px(15.0))
                            .line_height(px(21.0))
                            .font_weight(FontWeight::MEDIUM)
                            .text_color(c.primary_text)
                            .child(Input::new(&self.state)),
                    )
                    .when(empty, |el| el.child(div().flex_none().w(px(31.0))))
                    .children(clear),
            )
            .refine_style(&self.style)
    }
}

/// Something to pick, known by its key, which a search finds as well.
#[derive(Clone, Debug, PartialEq)]
pub struct FlymePickerItem {
    key: SharedString,
    label: SharedString,
    shows_key: bool,
}

impl FlymePickerItem {
    pub fn new(key: impl Into<SharedString>, label: impl Into<SharedString>) -> Self {
        Self {
            key: key.into(),
            label: label.into(),
            shows_key: false,
        }
    }

    /// Shows the key below the name, also where nothing else asks for it.
    pub fn shows_key(mut self) -> Self {
        self.shows_key = true;
        self
    }
}

/// The first character of each letter among the common ones of GB 2312, which stand in the order of their pinyin.
const FIRSTS: &str = "啊芭擦搭蛾发噶哈击喀垃妈拿哦啪期然撒塌挖昔压匝";
const LETTERS: &[u8] = b"ABCDEFGHJKLMNOPQRSTWXYZ";

fn gb(c: char) -> u16 {
    let word = c.to_string();
    let (bytes, _, wrong) = encoding_rs::GBK.encode(&word);
    match (&bytes[..], wrong) {
        ([a, b], false) if *a >= 0xA1 && *b >= 0xA1 => u16::from_be_bytes([*a, *b]),
        _ => 0,
    }
}

/// The letter that a name stands at, for Chinese by its pinyin. Rare characters, which GB 2312 sorts by their radical, find none.
fn letter(name: &str) -> Option<char> {
    let c = name.trim_start().chars().next()?;
    let plain = c.nfd().next().and_then(|c| c.to_uppercase().next());
    if let Some(plain) = plain.filter(char::is_ascii_uppercase) {
        return Some(plain);
    }
    let code = gb(c);
    if code == 0 || code > gb('座') {
        return None;
    }
    let place = FIRSTS.chars().rposition(|first| gb(first) <= code)?;
    Some(LETTERS[place] as char)
}

trait Rposition {
    fn rposition(self, is: impl Fn(char) -> bool) -> Option<usize>;
}

impl Rposition for std::str::Chars<'_> {
    fn rposition(self, is: impl Fn(char) -> bool) -> Option<usize> {
        self.enumerate()
            .filter(|(_, c)| is(*c))
            .last()
            .map(|(i, _)| i)
    }
}

#[derive(Clone, Debug, PartialEq)]
struct Group {
    name: SharedString,
    items: Vec<FlymePickerItem>,
}

/// The first choice comes first, then the letters, then what has none.
fn group(items: &[FlymePickerItem], pinned: &[SharedString]) -> Vec<Group> {
    let mut groups = std::collections::BTreeMap::<(u8, char), Vec<FlymePickerItem>>::new();
    for item in items {
        let place = if pinned.contains(&item.key) {
            (0, '★')
        } else {
            letter(&item.label).map_or((2, '#'), |letter| (1, letter))
        };
        groups.entry(place).or_default().push(item.clone());
    }
    let named = |((_, name), items): ((u8, char), Vec<_>)| Group {
        name: name.to_string().into(),
        items,
    };
    groups.into_iter().map(named).collect()
}

fn search(groups: &[Group], query: &str) -> Vec<Group> {
    let query = query.trim().to_lowercase();
    if query.is_empty() {
        return groups.to_vec();
    }
    let hit = |words: &SharedString| words.to_lowercase().contains(&query);
    groups
        .iter()
        .filter_map(|group| {
            let items: Vec<_> = group
                .items
                .iter()
                .filter(|item| hit(&item.label) || hit(&item.key))
                .cloned()
                .collect();
            (!items.is_empty()).then(|| Group {
                name: group.name.clone(),
                items,
            })
        })
        .collect()
}

#[derive(Clone)]
enum Line {
    Letter(SharedString),
    Item(FlymePickerItem, bool),
    Foot,
}

struct Picking {
    selected: Vec<SharedString>,
    initial: Vec<SharedString>,
    query: Entity<InputState>,
    items: Rc<[FlymePickerItem]>,
    all: Vec<Group>,
    groups: Rc<Vec<Group>>,
    lines: Rc<Vec<Line>>,
    list: ListState,
    /// The letter under the hand, which counts until the list moves again.
    touched: Option<usize>,
    finger: f32,
    foot: bool,
    ready: bool,
    _typed: Subscription,
}

impl Picking {
    /// Lines for what the search has left.
    fn refill(&mut self, cx: &App) {
        let query = self.query.read(cx).value();
        let asked = !query.trim().is_empty();
        let groups = search(&self.all, &query);
        let mut names = std::collections::HashMap::<&str, usize>::new();
        for item in self.items.iter() {
            *names.entry(&item.label).or_default() += 1;
        }
        let mut lines = Vec::new();
        for group in &groups {
            lines.push(Line::Letter(group.name.clone()));
            lines.extend(group.items.iter().map(|item| {
                let twice = names.get(item.label.as_ref()).is_some_and(|n| *n > 1);
                Line::Item(item.clone(), item.shows_key || twice || asked)
            }));
        }
        if self.foot && self.ready {
            lines.push(Line::Foot);
        }
        self.list.reset(lines.len());
        self.touched = None;
        self.groups = Rc::new(groups);
        self.lines = Rc::new(lines);
    }

    /// The line at which each group begins.
    fn starts(&self) -> Vec<usize> {
        let mut at = 0;
        self.groups
            .iter()
            .map(|group| {
                let start = at;
                at += group.items.len() + 1;
                start
            })
            .collect()
    }
}

type Icon = Rc<dyn Fn(&SharedString, &mut Window, &mut App) -> AnyElement>;
type Foot = Rc<dyn Fn(&[SharedString], &mut Window, &mut App) -> AnyElement>;

/// What belongs into a [`FlymePickerWindow`]: a searchable list by letters, in which the first choice comes first. Chinese names
/// stand at the first letter of their pinyin.
#[derive(IntoElement)]
pub struct FlymePicker {
    id: ElementId,
    title: SharedString,
    items: Rc<[FlymePickerItem]>,
    initial: Vec<SharedString>,
    loading: bool,
    multiple: bool,
    icon: Option<Icon>,
    foot: Option<Foot>,
    on_cancel: Option<Click>,
    on_confirm: Option<Change<Vec<SharedString>>>,
}

impl FlymePicker {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        items: impl Into<Rc<[FlymePickerItem]>>,
        initial: impl IntoIterator<Item = impl Into<SharedString>>,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            items: items.into(),
            initial: initial.into_iter().map(Into::into).collect(),
            loading: false,
            multiple: false,
            icon: None,
            foot: None,
            on_cancel: None,
            on_confirm: None,
        }
    }

    /// While the items are still on their way.
    pub fn loading(mut self, loading: bool) -> Self {
        self.loading = loading;
        self
    }

    /// Any number of them can be chosen.
    pub fn multiple(mut self) -> Self {
        self.multiple = true;
        self
    }

    /// Something in front of each name, by the key.
    pub fn icon<E: IntoElement>(
        mut self,
        icon: impl Fn(&SharedString, &mut Window, &mut App) -> E + 'static,
    ) -> Self {
        self.icon = Some(Rc::new(move |key, window, cx| {
            icon(key, window, cx).into_any_element()
        }));
        self
    }

    /// Follows after the last item and gets what is chosen by then.
    pub fn foot<E: IntoElement>(
        mut self,
        foot: impl Fn(&[SharedString], &mut Window, &mut App) -> E + 'static,
    ) -> Self {
        self.foot = Some(Rc::new(move |chosen, window, cx| {
            foot(chosen, window, cx).into_any_element()
        }));
        self
    }

    pub fn on_cancel(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_cancel = Some(Rc::new(on));
        self
    }

    /// Gets the keys that are chosen.
    pub fn on_confirm(
        mut self,
        on: impl Fn(&Vec<SharedString>, &mut Window, &mut App) + 'static,
    ) -> Self {
        self.on_confirm = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymePicker {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, tones) = (look.colors, look.tones);
        let (ready, foot) = (!self.loading, self.foot.is_some());
        let state = window.use_keyed_state(sub(&self.id, "picking"), cx, |window, cx| {
            let query = cx.new(|cx| InputState::new(window, cx));
            let typed = cx.subscribe(&query, |picking: &mut Picking, _, event, cx| {
                if matches!(event, InputEvent::Change) {
                    picking.refill(cx);
                    cx.notify();
                }
            });
            Picking {
                selected: self.initial.clone(),
                initial: self.initial.clone(),
                query,
                items: Rc::from([]),
                all: Vec::new(),
                groups: Rc::default(),
                lines: Rc::default(),
                list: ListState::new(0, ListAlignment::Top, px(300.0)),
                touched: None,
                finger: 0.0,
                foot,
                ready: false,
                _typed: typed,
            }
        });
        let items = self.items.clone();
        let fresh = {
            let picking = state.read(cx);
            picking.ready != ready
                || picking.foot != foot
                || !(Rc::ptr_eq(&picking.items, &items) || picking.items == items)
        };
        if fresh {
            state.update(cx, |picking, cx| {
                picking.all = if ready {
                    group(&items, &picking.initial)
                } else {
                    Vec::new()
                };
                picking.items = items;
                picking.ready = ready;
                picking.foot = foot;
                picking.refill(cx);
                let weak = cx.entity().downgrade();
                picking.list.set_scroll_handler(move |_, _, cx| {
                    weak.update(cx, |picking, cx| {
                        picking.touched = None;
                        cx.notify();
                    })
                    .ok();
                });
            });
        }
        let (selected, query, groups, lines, scroll, initial) = {
            let p = state.read(cx);
            (
                p.selected.clone(),
                p.query.clone(),
                p.groups.clone(),
                p.lines.clone(),
                p.list.clone(),
                p.initial.clone(),
            )
        };
        let blank = query.read(cx).value().trim().is_empty();
        let multiple = self.multiple;
        let title = if multiple && !selected.is_empty() {
            (look.texts.selected)(selected.len())
        } else {
            self.title
        };
        let can = multiple || !selected.is_empty() || !initial.is_empty();
        let mut bar = FlymePickerBar::new(sub(&self.id, "bar"), title).enabled(can);
        if let Some(on) = self.on_cancel {
            bar = bar.on_cancel(move |e, window, cx| on(e, window, cx));
        }
        if let Some(on) = self.on_confirm {
            let state = state.clone();
            bar = bar.on_confirm(move |_, window, cx| {
                let chosen = state.read(cx).selected.clone();
                on(&chosen, window, cx);
            });
        }
        let rail = (ready && blank && groups.len() > 1).then(|| rail(&self.id, &state, window, cx));
        let (id, icon, foot_of) = (self.id.clone(), self.icon, self.foot);
        let body = if !ready {
            div()
                .size_full()
                .flex()
                .items_center()
                .justify_center()
                .child(FlymeLoading::new(sub(&self.id, "loading")))
                .into_any_element()
        } else {
            let state = state.clone();
            list(scroll, move |at, window, cx| {
                let end = at + 1 == lines.len();
                let line = match lines.get(at) {
                    None => return div().into_any_element(),
                    Some(Line::Letter(name)) => div()
                        .w_full()
                        .pl(px(16.0))
                        .py(px(16.0))
                        .child(
                            text(name.clone(), argb(0xFFFFFFFF), 11.0, 13.0)
                                .size(px(18.0))
                                .rounded_full()
                                .bg(tones.mark)
                                .flex()
                                .items_center()
                                .justify_center(),
                        )
                        .into_any_element(),
                    Some(Line::Foot) => match &foot_of {
                        Some(foot) => foot(&selected, window, cx),
                        None => div().into_any_element(),
                    },
                    Some(Line::Item(item, shows_key)) => {
                        let on = selected.contains(&item.key);
                        let id = ElementId::NamedChild(
                            std::sync::Arc::new(sub(&id, "item")),
                            item.key.clone(),
                        );
                        let touch = Touch::new(&id, window, cx);
                        let choose = {
                            let (state, key) = (state.clone(), item.key.clone());
                            move |cx: &mut App| {
                                state.update(cx, |picking, cx| {
                                    if on {
                                        picking.selected.retain(|k| *k != key);
                                    } else if multiple {
                                        picking.selected.push(key.clone());
                                    } else {
                                        picking.selected = vec![key.clone()];
                                    }
                                    cx.notify();
                                })
                            }
                        };
                        let content = div()
                            .w_full()
                            .min_h(px(74.0))
                            .pl(px(16.0))
                            .pr(px(28.0))
                            .py(px(16.0))
                            .flex()
                            .items_center()
                            .children(icon.as_ref().map(|icon| icon(&item.key, window, cx)))
                            .child(
                                div()
                                    .flex_1()
                                    .min_w_0()
                                    .px(px(16.0))
                                    .child(
                                        medium(item.label.clone(), c.primary_text, 16.0, 21.0)
                                            .truncate(),
                                    )
                                    .when(*shows_key, |el| {
                                        el.child(
                                            text(item.key.clone(), c.secondary_text, 12.0, 24.0)
                                                .truncate(),
                                        )
                                    }),
                            )
                            .child(if multiple {
                                FlymeCheck::new(sub(&id, "check"), on).into_any_element()
                            } else {
                                div()
                                    .flex_none()
                                    .size(px(24.0))
                                    .when(on, |el| el.child(icons::chosen().show(24.0, c.accent)))
                                    .into_any_element()
                            });
                        let tone = touch.tone(&look, 0.0, window, cx);
                        let ring = touch.ring(8.0, -2.0, c.accent);
                        if multiple {
                            touch
                                .wire(Checkbox::new(id), true, true, cx)
                                .track_focus(&touch.focus)
                                .checked(on)
                                .accessibility_label(item.label.clone())
                                .on_change(move |_: CheckboxState, _, _, cx| choose(cx))
                                .relative()
                                .w_full()
                                .child(tone)
                                .child(content)
                                .child(ring)
                                .into_any_element()
                        } else {
                            let radio = touch
                                .wire(Radio::new(id), true, true, cx)
                                .track_focus(&touch.focus)
                                .checked(on)
                                .accessibility_label(item.label.clone())
                                .relative()
                                .w_full()
                                .child(tone)
                                .child(content)
                                .child(ring);
                            let radio = if on {
                                radio.on_click(move |_, _, cx| choose(cx))
                            } else {
                                radio.on_change(move |_, _, _, cx| choose(cx))
                            };
                            radio.into_any_element()
                        }
                    }
                };
                div()
                    .w_full()
                    .when(end, |el| el.pb(px(64.0)))
                    .child(line)
                    .into_any_element()
            })
            .size_full()
            .into_any_element()
        };
        let nothing = (ready && groups.is_empty()).then(|| {
            div()
                .absolute()
                .left_0()
                .right_0()
                .top(gpui_kit::relative(0.48))
                .flex()
                .justify_center()
                .child(
                    medium(look_text(window, cx), c.primary_text, 16.0, 21.0)
                        .id(sub(&self.id, "nothing"))
                        .role(Role::Status)
                        .max_w(px(256.0))
                        .text_center(),
                )
        });
        div()
            .id(self.id)
            .size_full()
            .flex()
            .flex_col()
            .child(bar)
            .child(FlymeSearchField::new(&query))
            .child(
                div()
                    .relative()
                    .flex_1()
                    .min_h_0()
                    .w_full()
                    .child(body)
                    .children(nothing)
                    .children(rail),
            )
    }
}

fn look_text(window: &Window, cx: &App) -> SharedString {
    FlymeTheme::look(window, cx).texts.nothing_found.clone()
}

/// Letters at the edge. While they are held the letter under the hand shows large beside them.
fn rail(id: &ElementId, state: &Entity<Picking>, window: &mut Window, cx: &mut App) -> AnyElement {
    let look = FlymeTheme::look(window, cx);
    let slide = Slide::new(sub(id, "rail"), window, cx);
    let held = slide.active(cx);
    let (groups, starts, first, touched, finger, high) = {
        let p = state.read(cx);
        let starts = p.starts();
        let top = p.list.logical_scroll_top().item_ix;
        let first = starts.iter().rposition(|start| *start <= top).unwrap_or(0);
        (
            p.groups.clone(),
            starts,
            first,
            p.touched,
            p.finger,
            f32::from(p.list.viewport_bounds().size.height),
        )
    };
    let count = groups.len();
    let active = touched.filter(|at| *at < count).unwrap_or(first);
    let ink = follow(
        sub(id, "rail-ink"),
        if held { 1.0 } else { 0.0 },
        |_| {
            How::Curve(
                ms(if held { 150 } else { 250 }),
                bezier(0.33, 0.0, 0.67, 1.0),
            )
        },
        window,
        cx,
    );
    let ink = mix(look.tones.strong, look.colors.primary_text, ink);
    let strong = look.tones.strong;
    let letters = groups.iter().enumerate().map(|(i, group)| {
        let on = i == active;
        text(
            group.name.clone(),
            if on { argb(0xFFFFFFFF) } else { ink },
            12.0,
            14.0,
        )
        .relative()
        .flex_1()
        .min_h_0()
        .w_full()
        .flex()
        .items_center()
        .justify_center()
        .when(on, |el| {
            el.child(
                drawing(move |bounds: Bounds<_>, window, _| {
                    let radius = (f32::from(bounds.size.height) / 2.0).min(7.0);
                    paint_disc(bounds.center(), radius, strong, window);
                })
                .absolute()
                .inset_0(),
            )
            // What is painted later lies above the disc
            .child(
                text(group.name.clone(), argb(0xFFFFFFFF), 12.0, 14.0)
                    .absolute()
                    .inset_0()
                    .flex()
                    .items_center()
                    .justify_center(),
            )
        })
    });
    let area = slide.area(0.0, |_, _, _| true, {
        let state = state.clone();
        move |hand, _, cx| {
            if hand.step == Step::End {
                return;
            }
            let at = ((hand.at.y * count as f32 / hand.height.max(1.0)).max(0.0) as usize)
                .min(count - 1);
            state.update(cx, |picking, cx| {
                picking.finger = hand.at.y.clamp(0.0, hand.height);
                if picking.touched != Some(at) {
                    picking.touched = Some(at);
                    picking.list.scroll_to(ListOffset {
                        item_ix: starts[at],
                        offset_in_item: px(0.0),
                    });
                }
                cx.notify();
            });
        }
    });
    let long = (16 * count) as f32;
    let bubble = held.then(|| {
        let shown = if high > 0.0 { long.min(high) } else { long };
        let top = (high - shown) / 2.0 + (finger - 29.5).clamp(0.0, (shown - 59.0).max(0.0));
        text(groups[active].name.clone(), argb(0xFFFFFFFF), 32.5, 38.0)
            .absolute()
            .right(px(69.0))
            .top(px(top))
            .size(px(59.0))
            .rounded_full()
            .bg(argb(0xFFCCCCCC))
            .flex()
            .items_center()
            .justify_center()
    });
    div()
        .absolute()
        .inset_0()
        .child(
            div()
                .absolute()
                .right_0()
                .top_0()
                .bottom_0()
                .w(px(25.0))
                .flex()
                .flex_col()
                .justify_center()
                .child(
                    div()
                        .id(sub_n(id, "letters", count))
                        .relative()
                        .w_full()
                        .h(px(long))
                        .max_h_full()
                        .flex()
                        .flex_col()
                        .children(letters)
                        .child(area),
                ),
        )
        .children(bubble)
        .into_any_element()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn names_stand_at_their_letter() {
        for (name, at) in [
            ("Zebra", Some('Z')),
            ("  apple", Some('A')),
            ("Éclair", Some('E')),
            ("设置", Some('S')),
            ("微信", Some('W')),
            ("支付宝", Some('Z')),
            ("啊", Some('A')),
            ("座", Some('Z')),
            ("鑫", None),
            ("123", None),
            ("、", None),
            ("", None),
        ] {
            assert_eq!(letter(name), at, "{name}");
        }
    }

    #[test]
    fn the_choice_comes_first_and_what_has_no_letter_last() {
        let items = [
            ("a", "Alpha"),
            ("9", "9 lives"),
            ("b", "Beta"),
            ("c", "Calendar"),
        ];
        let items = items.map(|(key, label)| FlymePickerItem::new(key, label));
        let groups = group(&items, &["c".into()]);
        let names: Vec<_> = groups.iter().map(|g| g.name.to_string()).collect();
        assert_eq!(names, ["★", "A", "B", "#"]);
        let found = search(&groups, " LIVES ");
        assert_eq!(found.len(), 1);
        assert_eq!(found[0].items[0].key, "9");
        assert_eq!(search(&groups, "").len(), 4);
        assert!(search(&groups, "xyz").is_empty());
    }
}
