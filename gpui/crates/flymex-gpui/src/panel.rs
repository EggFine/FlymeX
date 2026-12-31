use std::rc::Rc;

use gpui_kit::{
    AnyElement, App, ClickEvent, Div, ElementId, Entity, FontWeight, Hsla, InteractiveElement,
    IntoElement, ParentElement, RenderOnce, ScrollHandle, SharedString, StatefulInteractiveElement,
    StyleRefinement, Styled, Window,
    base::{
        Button, Input, Radio, RadioGroup, StyledExt as _,
        input::{InputEditorStyle, InputState},
    },
    div,
    prelude::FluentBuilder,
    px,
};

use crate::{
    FlymeMenuItem, FlymePanelButton, FlymeScrim,
    anim::{How, bezier, follow, ms, sub, sub_n},
    basics::{Change, Click, medium, parent, styled, text},
    button::half,
    glyph::{drawing, icons},
    slide::{Slide, Step},
    theme::{FlymeLook, FlymeTheme, argb},
    touch::Touch,
    window::{Moves, layer},
};

/// The two answers at the foot of a panel.
pub(crate) fn answers(
    id: &ElementId,
    top: f32,
    look: &FlymeLook,
    cancel: Click,
    confirm: Click,
) -> Div {
    div()
        .flex_none()
        .w_full()
        .flex()
        .gap(px(12.0))
        .px(px(24.0))
        .pt(px(top))
        .child(half(
            FlymePanelButton::new(sub(id, "cancel"), look.texts.cancel.clone())
                .on_click(move |e, window, cx| cancel(e, window, cx)),
        ))
        .child(half(
            FlymePanelButton::new(sub(id, "ok"), look.texts.ok.clone())
                .primary()
                .on_click(move |e, window, cx| confirm(e, window, cx)),
        ))
}

/// Dialog text stands in the middle while it fits on one line and starts at the edge otherwise.
#[derive(IntoElement)]
pub struct FlymeDialogText {
    text: SharedString,
    style: StyleRefinement,
}

impl FlymeDialogText {
    pub fn new(text: impl Into<SharedString>) -> Self {
        Self {
            text: text.into(),
            style: StyleRefinement::default(),
        }
    }
}

styled!(FlymeDialogText, FlymePanelInput);

impl RenderOnce for FlymeDialogText {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        centred(text(self.text, look.colors.secondary_text, 15.0, 23.0)).refine_style(&self.style)
    }
}

/// One line lies in the middle. Several fill the width, so that they start at the edge.
fn centred(words: Div) -> Div {
    div()
        .flex_none()
        .w_full()
        .flex()
        .justify_center()
        .child(words.max_w_full())
}

/// MzEditInputView: a filled field that looks the same with and without the cursor. An error shows below it.
/// Its words, the placeholder and what follows a change belong to the [`InputState`] of GPUI Kit.
#[derive(IntoElement)]
pub struct FlymePanelInput {
    state: Entity<InputState>,
    label: Option<SharedString>,
    error: Option<SharedString>,
    style: StyleRefinement,
}

impl FlymePanelInput {
    pub fn new(state: &Entity<InputState>) -> Self {
        Self {
            state: state.clone(),
            label: None,
            error: None,
            style: StyleRefinement::default(),
        }
    }

    /// What a screen reader calls it, where the placeholder does not say enough.
    pub fn label(mut self, label: impl Into<SharedString>) -> Self {
        self.label = Some(label.into());
        self
    }

    pub fn error(mut self, error: Option<impl Into<SharedString>>) -> Self {
        self.error = error.map(Into::into);
        self
    }
}

/// Gives an input the ink of Flyme.
pub(crate) fn dress(
    state: &Entity<InputState>,
    label: Option<SharedString>,
    ink: Hsla,
    hint: Hsla,
    accent: Hsla,
    cx: &mut App,
) {
    state.update(cx, |state, _| {
        state.set_editor_style(InputEditorStyle {
            foreground: ink,
            muted_foreground: hint,
            caret: accent,
            selection: accent.opacity(0.4),
            ..Default::default()
        });
        let placeholder = state.presentation().placeholder().clone();
        state.set_accessibility(
            gpui_kit::base::input::InputAccessibility::new(Some(gpui_kit::Role::TextInput))
                .with_label(label.or_else(|| Some(placeholder.clone())))
                .with_placeholder(Some(placeholder))
                .with_value_exposed(true),
        );
    });
}

impl RenderOnce for FlymePanelInput {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let (c, tones) = (look.colors, look.tones);
        dress(
            &self.state,
            self.label,
            c.primary_text,
            tones.hint,
            c.accent,
            cx,
        );
        let fade = follow(
            ("flyme-input-error", self.state.entity_id()).into(),
            if self.error.is_some() { 1.0 } else { 0.0 },
            |_| How::Curve(ms(300), bezier(0.4, 0.0, 0.2, 1.0)),
            window,
            cx,
        );
        let line = if self.error.is_some() {
            tones.error
        } else {
            tones.error.opacity(0.0)
        };
        div()
            .w_full()
            .child(
                div()
                    .w_full()
                    .min_h(px(52.0))
                    .rounded(px(8.0))
                    .bg(tones.track)
                    .border_1()
                    .border_color(line)
                    .px(px(11.0))
                    .py(px(14.0))
                    .text_size(px(15.0))
                    .line_height(px(21.0))
                    .font_weight(FontWeight::MEDIUM)
                    .text_color(c.primary_text)
                    .child(Input::new(&self.state)),
            )
            .when_some(self.error, |el, error| {
                el.child(
                    text(error, argb(0xFFFF0000).opacity(fade), 12.0, 17.0)
                        .pl(px(12.0))
                        .pt(px(3.0)),
                )
            })
            .refine_style(&self.style)
    }
}

/// What a panel is made of. A title of another kind than that of a sheet comes with its content.
#[allow(clippy::too_many_arguments)]
fn panel(
    id: &ElementId,
    label: SharedString,
    show: bool,
    on_dismiss: Option<Click>,
    foot: f32,
    window: &mut Window,
    cx: &mut App,
    build: impl FnOnce(&FlymeLook, &mut Window, &mut App) -> Vec<AnyElement>,
) -> AnyElement {
    let look = FlymeTheme::look(window, cx);
    // Tall panels take a little longer to arrive
    let time = |least: u64, curve: (f32, f32, f32, f32)| {
        move |part: f32| {
            let more = if part < 0.33 {
                0
            } else if part < 0.65 {
                50
            } else {
                100
            };
            How::Curve(ms(least + more), bezier(curve.0, curve.1, curve.2, curve.3))
        }
    };
    let enter = time(250, (0.25, 0.24, 0.19, 0.99));
    let leave = time(200, (0.33, 0.0, 0.67, 1.0));
    let moves = Moves {
        shade: (enter(0.4), leave(0.4)),
        enter: Box::new(enter),
        leave: Box::new(leave),
        gone: -0.5,
        waits: true,
    };
    let known = on_dismiss.is_some();
    layer(
        id,
        label,
        show,
        on_dismiss,
        moves,
        window,
        cx,
        |stage, window, cx| {
            let content = build(&look, window, cx);
            let away = 1.0 - stage.amount;
            let high = f32::from(stage.size.height) + 18.0;
            let close = stage.close.clone();
            div()
                .size_full()
                .child(
                    FlymeScrim::new(look.tones.dim, stage.amount).when(known, |s| {
                        s.on_dismiss(move |e, window, cx| close(e, window, cx))
                    }),
                )
                .child(
                    div()
                        .absolute()
                        .left_0()
                        .right_0()
                        .bottom(px(18.0 - high * away))
                        .flex()
                        .justify_center()
                        .px(px(18.0))
                        .child(
                            div()
                                .id(sub(id, "panel"))
                                .relative()
                                .occlude()
                                .when(stage.blind, |el| el.invisible())
                                .w_full()
                                .max_w(px(484.0))
                                .max_h(stage.screen.height * 0.92 - px(18.0))
                                .flex()
                                .flex_col()
                                .rounded(px(16.0))
                                .bg(look.colors.card_surface)
                                .pb(px(foot))
                                .child(stage.measure())
                                .children(content),
                        ),
                )
                .into_any_element()
        },
    )
    .unwrap_or_else(|| div().into_any_element())
}

/// The alert of Flyme: a floating panel at the foot of the window. Esc and a click beside it lead to
/// [`FlymeSheet::on_dismiss`]. A child that may outgrow a low window should scroll and have `min_h_0`, so that the buttons
/// below it stay.
#[derive(IntoElement)]
pub struct FlymeSheet {
    id: ElementId,
    title: SharedString,
    show: bool,
    gap: f32,
    foot: f32,
    children: Vec<AnyElement>,
    on_dismiss: Option<Click>,
}

parent!(FlymeSheet);

impl FlymeSheet {
    pub fn new(id: impl Into<ElementId>, title: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            show: false,
            gap: 24.0,
            foot: 24.0,
            children: Vec::new(),
            on_dismiss: None,
        }
    }

    pub fn show(mut self, show: bool) -> Self {
        self.show = show;
        self
    }

    /// Room between the title and the content.
    pub fn gap(mut self, gap: f32) -> Self {
        self.gap = gap;
        self
    }

    /// Room below the content.
    pub fn foot(mut self, foot: f32) -> Self {
        self.foot = foot;
        self
    }

    pub fn on_dismiss(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_dismiss = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeSheet {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let (title, gap) = (self.title.clone(), self.gap);
        panel(
            &self.id,
            self.title,
            self.show,
            self.on_dismiss,
            self.foot,
            window,
            cx,
            |look, _, _| {
                let title = centred(medium(title, look.colors.primary_text, 19.0, 25.0))
                    .px(px(24.0))
                    .pt(px(38.0))
                    .pb(px(gap));
                [title.into_any_element()]
                    .into_iter()
                    .chain(self.children)
                    .collect()
            },
        )
    }
}

fn foot_line(look: &FlymeLook) -> AnyElement {
    div()
        .flex_none()
        .w_full()
        .pt(px(12.0))
        .px(px(24.0))
        .child(div().w_full().h(px(1.0)).bg(look.colors.divider))
        .into_any_element()
}

/// Below a list the button spans the whole foot of the panel.
#[derive(IntoElement)]
pub struct FlymeFootAction {
    id: ElementId,
    text: SharedString,
    on_click: Option<Click>,
}

impl FlymeFootAction {
    pub fn new(id: impl Into<ElementId>, text: impl Into<SharedString>) -> Self {
        Self {
            id: id.into(),
            text: text.into(),
            on_click: None,
        }
    }

    pub fn on_click(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_click = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeFootAction {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        let ink = look.colors.accent;
        line(
            self.id,
            self.text,
            (17.0, 22.0),
            ink,
            18.0,
            16.0,
            self.on_click,
            &look,
            window,
            cx,
        )
    }
}

/// A line that acts at a touch, with its words in the middle.
#[allow(clippy::too_many_arguments)]
fn line(
    id: ElementId,
    words: SharedString,
    (size, high): (f32, f32),
    ink: Hsla,
    side: f32,
    round: f32,
    on: Option<Click>,
    look: &FlymeLook,
    window: &mut Window,
    cx: &mut App,
) -> Button {
    let touch = Touch::new(&id, window, cx);
    touch
        .wire(Button::new(id), true, true)
        .track_focus(&touch.focus)
        .accessibility_label(words.clone())
        .when_some(on, |b, on| {
            b.on_click(move |e, window, cx| on(e, window, cx))
        })
        .relative()
        .flex_none()
        .w_full()
        .min_h(px(60.0))
        .px(px(side))
        .child(foot_tone(&touch, round, look, window, cx))
        .child(medium(words, ink, size, high).text_center())
}

/// The tone of the last line of a panel, whose lower corners are round.
fn foot_tone(
    touch: &Touch,
    round: f32,
    look: &FlymeLook,
    window: &mut Window,
    cx: &mut App,
) -> impl IntoElement {
    let glow = touch
        .glow(window, cx)
        .max(if touch.over(cx) { 0.4 } else { 0.0 });
    let (ink, accent) = (look.tones.pressed.opacity(glow), look.colors.accent);
    let focus = touch.focus.clone();
    drawing(move |bounds, window, _| {
        let corners = gpui_kit::Corners {
            bottom_left: px(round),
            bottom_right: px(round),
            ..Default::default()
        };
        if glow > 0.0 {
            window.paint_quad(gpui_kit::fill(bounds, ink).corner_radii(corners));
        }
        if crate::touch::shows_focus(&focus, window) {
            let inner = corners.map(|r| (*r - px(2.0)).max(px(4.0)));
            window.paint_quad(crate::touch::ring(bounds.dilate(px(-2.0)), inner, accent));
        }
    })
    .absolute()
    .inset_0()
}

/// MzListPreferenceDialogFragmentCompat: a click on a line settles the choice, the foot of the panel leaves it as it was.
#[derive(IntoElement)]
pub struct FlymeChoiceSheet {
    id: ElementId,
    title: SharedString,
    options: Vec<SharedString>,
    selected: Option<usize>,
    show: bool,
    again: bool,
    on_dismiss: Option<Click>,
    on_select: Option<Change<usize>>,
}

impl FlymeChoiceSheet {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        options: impl IntoIterator<Item = impl Into<SharedString>>,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            options: options.into_iter().map(Into::into).collect(),
            selected: None,
            show: false,
            again: false,
            on_dismiss: None,
            on_select: None,
        }
    }

    pub fn show(mut self, show: bool) -> Self {
        self.show = show;
        self
    }

    pub fn selected(mut self, selected: impl Into<Option<usize>>) -> Self {
        self.selected = selected.into();
        self
    }

    /// A click on the line that is chosen already counts as well.
    pub fn again(mut self, again: bool) -> Self {
        self.again = again;
        self
    }

    pub fn on_dismiss(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_dismiss = Some(Rc::new(on));
        self
    }

    pub fn on_select(mut self, on: impl Fn(&usize, &mut Window, &mut App) + 'static) -> Self {
        self.on_select = Some(Rc::new(on));
        self
    }
}

impl RenderOnce for FlymeChoiceSheet {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let dismiss: Click = self.on_dismiss.unwrap_or_else(|| Rc::new(|_, _, _| ()));
        let (id, title, options) = (self.id.clone(), self.title.clone(), self.options);
        let (selected, again, on_select) = (self.selected, self.again, self.on_select);
        let close = dismiss.clone();
        panel(
            &self.id,
            self.title,
            self.show,
            Some(dismiss),
            0.0,
            window,
            cx,
            move |look, window, cx| {
                let scroll = window
                    .use_keyed_state(sub(&id, "scroll"), cx, |_, _| {
                        let scroll = ScrollHandle::new();
                        let above = selected.unwrap_or(0).saturating_sub(3) as f32;
                        scroll.set_offset(gpui_kit::point(px(0.0), px(-64.0 * above)));
                        scroll
                    })
                    .read(cx)
                    .clone();
                let mut lines = Vec::new();
                for (i, option) in options.iter().enumerate() {
                    let checked = selected == Some(i);
                    let ink = if checked {
                        look.colors.accent
                    } else {
                        look.colors.primary_text
                    };
                    let id = sub_n(&id, "option", i);
                    let touch = Touch::new(&id, window, cx);
                    let (on, close) = (on_select.clone(), close.clone());
                    let choose = move |window: &mut Window, cx: &mut App| {
                        if (!checked || again)
                            && let Some(on) = &on
                        {
                            on(&i, window, cx);
                        }
                        close(&ClickEvent::default(), window, cx);
                    };
                    let radio = touch
                        .wire(Radio::new(id), true, true)
                        .track_focus(&touch.focus)
                        .checked(checked)
                        .accessibility_label(option.clone());
                    // A radio of GPUI Kit does not tell of a click while it is chosen
                    let radio = if checked {
                        radio.on_click(move |_, window, cx| choose(window, cx))
                    } else {
                        radio.on_change(move |_, _, window, cx| choose(window, cx))
                    };
                    lines.push(
                        radio
                            .relative()
                            .flex_none()
                            .w_full()
                            .min_h(px(60.0))
                            .flex()
                            .items_center()
                            .px(px(21.0))
                            .rounded(px(6.0))
                            .when(checked, |el| el.bg(argb(0x0D1368FB)))
                            .child(touch.tone(look, 6.0, window, cx))
                            .child(text(option.clone(), ink, 17.0, 23.0).flex_1().min_w_0())
                            .child(
                                div()
                                    .flex_none()
                                    .size(px(24.0))
                                    .when(checked, |el| el.child(icons::chosen().show(24.0, ink))),
                            ),
                    );
                }
                vec![
                    centred(medium(title, look.colors.primary_text, 19.0, 25.0))
                        .px(px(24.0))
                        .pt(px(38.0))
                        .pb(px(22.0))
                        .into_any_element(),
                    div()
                        .id(sub(&id, "list"))
                        .min_h_0()
                        .w_full()
                        .overflow_y_scroll()
                        .track_scroll(&scroll)
                        .child(
                            RadioGroup::new(sub(&id, "options"))
                                .flex()
                                .flex_col()
                                .gap(px(4.0))
                                .px(px(12.0))
                                .children(lines),
                        )
                        .into_any_element(),
                    foot_line(look),
                    FlymeFootAction::new(sub(&id, "cancel"), look.texts.cancel.clone())
                        .on_click(move |e, window, cx| close(e, window, cx))
                        .into_any_element(),
                ]
            },
        )
    }
}

/// ShowAtBottomAlertDialog: lines that act at a touch, all in the middle below a small title, with the same foot as a choice.
#[derive(IntoElement)]
pub struct FlymeActionSheet {
    id: ElementId,
    title: SharedString,
    actions: Vec<FlymeMenuItem>,
    show: bool,
    on_dismiss: Option<Click>,
}

impl FlymeActionSheet {
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        actions: impl IntoIterator<Item = FlymeMenuItem>,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            actions: actions.into_iter().collect(),
            show: false,
            on_dismiss: None,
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
}

impl RenderOnce for FlymeActionSheet {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let dismiss: Click = self.on_dismiss.unwrap_or_else(|| Rc::new(|_, _, _| ()));
        let (id, title, actions) = (self.id.clone(), self.title.clone(), self.actions);
        let close = dismiss.clone();
        panel(
            &self.id,
            self.title,
            self.show,
            Some(dismiss),
            0.0,
            window,
            cx,
            move |look, window, cx| {
                let several = actions.len() > 1;
                let lines: Vec<_> = actions
                    .into_iter()
                    .enumerate()
                    .map(|(i, action)| {
                        let ink = if action.destructive {
                            look.tones.error
                        } else {
                            look.colors.accent
                        };
                        let (on, close) = (action.on_click, close.clone());
                        let click: Click = Rc::new(move |e, window, cx| {
                            close(e, window, cx);
                            on(e, window, cx);
                        });
                        line(
                            sub_n(&id, "action", i),
                            action.text,
                            (17.0, 23.0),
                            ink,
                            24.0,
                            0.0,
                            Some(click),
                            look,
                            window,
                            cx,
                        )
                    })
                    .collect();
                vec![
                    centred(text(title, look.colors.secondary_text, 15.0, 23.0))
                        .px(px(24.0))
                        .pt(px(24.0))
                        .pb(px(12.0))
                        .into_any_element(),
                    div()
                        .id(sub(&id, "list"))
                        .min_h_0()
                        .w_full()
                        .overflow_y_scroll()
                        .children(lines)
                        .into_any_element(),
                    if several {
                        foot_line(look)
                    } else {
                        div()
                            .px(px(24.0))
                            .child(div().h(px(1.0)).bg(look.colors.divider))
                            .into_any_element()
                    },
                    FlymeFootAction::new(sub(&id, "cancel"), look.texts.cancel.clone())
                        .on_click(move |e, window, cx| close(e, window, cx))
                        .into_any_element(),
                ]
            },
        )
    }
}

const ORDER_ROW: f32 = 60.0;

type Pictures = Rc<dyn Fn(&str, &mut Window, &mut App) -> AnyElement>;

/// Things in the order in which they appear, known by their keys. A line follows the hand on its handle, and goes up and down
/// with the arrow keys while the handle has the focus.
#[derive(IntoElement)]
pub struct FlymeOrderSheet {
    id: ElementId,
    title: SharedString,
    items: Vec<(SharedString, SharedString)>,
    icon: Option<Pictures>,
    show: bool,
    on_dismiss: Option<Click>,
    on_confirm: Option<Change<Vec<SharedString>>>,
}

impl FlymeOrderSheet {
    /// Each of the `items` is a key with its name.
    pub fn new(
        id: impl Into<ElementId>,
        title: impl Into<SharedString>,
        items: impl IntoIterator<Item = (impl Into<SharedString>, impl Into<SharedString>)>,
    ) -> Self {
        Self {
            id: id.into(),
            title: title.into(),
            items: items
                .into_iter()
                .map(|(k, n)| (k.into(), n.into()))
                .collect(),
            icon: None,
            show: false,
            on_dismiss: None,
            on_confirm: None,
        }
    }

    pub fn show(mut self, show: bool) -> Self {
        self.show = show;
        self
    }

    /// What stands in front of the name of a key.
    pub fn icon<E: IntoElement>(
        mut self,
        icon: impl Fn(&str, &mut Window, &mut App) -> E + 'static,
    ) -> Self {
        self.icon = Some(Rc::new(move |key, window, cx| {
            icon(key, window, cx).into_any_element()
        }));
        self
    }

    pub fn on_dismiss(mut self, on: impl Fn(&ClickEvent, &mut Window, &mut App) + 'static) -> Self {
        self.on_dismiss = Some(Rc::new(on));
        self
    }

    /// Gets the keys in their new order.
    pub fn on_confirm(
        mut self,
        on: impl Fn(&Vec<SharedString>, &mut Window, &mut App) + 'static,
    ) -> Self {
        self.on_confirm = Some(Rc::new(on));
        self
    }
}

struct Order {
    keys: Vec<SharedString>,
    held: Option<SharedString>,
    shift: f32,
    from: f32,
}

impl Order {
    fn shift(&mut self, key: &str, by: isize) -> bool {
        let Some(from) = self.keys.iter().position(|k| k == key) else {
            return false;
        };
        let to = from as isize + by;
        if to < 0 || to as usize >= self.keys.len() {
            return false;
        }
        let one = self.keys.remove(from);
        self.keys.insert(to as usize, one);
        true
    }
}

impl RenderOnce for FlymeOrderSheet {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let dismiss: Click = self.on_dismiss.unwrap_or_else(|| Rc::new(|_, _, _| ()));
        let (id, title, items) = (self.id.clone(), self.title.clone(), self.items);
        let (icon, on_confirm, cancel) = (self.icon, self.on_confirm, dismiss.clone());
        panel(
            &self.id,
            self.title,
            self.show,
            Some(dismiss),
            24.0,
            window,
            cx,
            move |look, window, cx| {
                let state = window.use_keyed_state(sub(&id, "order"), cx, |_, _| Order {
                    keys: items.iter().map(|(key, _)| key.clone()).collect(),
                    held: None,
                    shift: 0.0,
                    from: 0.0,
                });
                let (keys, held, shift) = {
                    let s = state.read(cx);
                    (s.keys.clone(), s.held.clone(), s.shift)
                };
                let row = |key: &SharedString, window: &mut Window, cx: &mut App| {
                    let name = items
                        .iter()
                        .find(|(k, _)| k == key)
                        .map_or_else(|| key.clone(), |(_, name)| name.clone());
                    let strong = look.tones.strong;
                    let id = sub(&id, "handle").to_string() + key;
                    let id = ElementId::from(SharedString::from(id));
                    let touch = Touch::new(&id, window, cx);
                    let slide = Slide::new(sub(&id, "slide"), window, cx);
                    let area = slide.area(0.0, |_, _, _| true, {
                        let (state, key) = (state.clone(), key.clone());
                        move |hand, _, cx| {
                            state.update(cx, |s, cx| {
                                match hand.step {
                                    Step::Start => {
                                        s.held = Some(key.clone());
                                        s.shift = 0.0;
                                        s.from = hand.top;
                                    }
                                    Step::Move => {
                                        s.shift = hand.top - s.from;
                                        let steps = (s.shift / ORDER_ROW).round();
                                        if steps != 0.0 && s.shift(&key, steps as isize) {
                                            s.shift -= steps * ORDER_ROW;
                                            s.from += steps * ORDER_ROW;
                                        }
                                    }
                                    Step::End => s.held = None,
                                }
                                cx.notify();
                            })
                        }
                    });
                    let handle = Button::new(id)
                        .track_focus(&touch.focus)
                        .accessibility_label(format!(
                            "{name}: {}, {}",
                            look.texts.move_up, look.texts.move_down
                        ))
                        .relative()
                        .flex_none()
                        .size(px(48.0))
                        .on_key_down({
                            let (state, key) = (state.clone(), key.clone());
                            move |event, _, cx| {
                                let by = match event.keystroke.key.as_str() {
                                    "up" => -1,
                                    "down" => 1,
                                    _ => return,
                                };
                                cx.stop_propagation();
                                state.update(cx, |s, cx| {
                                    s.shift(&key, by);
                                    cx.notify();
                                });
                            }
                        })
                        .child(
                            drawing(move |bounds, window, _| {
                                for i in -1..=1 {
                                    let bar = gpui_kit::Bounds::centered_at(
                                        bounds.center()
                                            + gpui_kit::point(px(0.0), px(i as f32 * 5.0)),
                                        gpui_kit::size(px(17.8), px(1.8)),
                                    );
                                    window.paint_quad(
                                        gpui_kit::fill(bar, strong).corner_radii(px(0.5)),
                                    );
                                }
                            })
                            .size_full(),
                        )
                        .child(touch.ring(8.0, -4.0, look.colors.accent))
                        .child(area);
                    let mine = held.as_ref() == Some(key);
                    div()
                        .relative()
                        .flex_none()
                        .w_full()
                        .h(px(ORDER_ROW))
                        .top(px(if mine { shift } else { 0.0 }))
                        .flex()
                        .items_center()
                        .pl(px(21.0))
                        .pr(px(9.0))
                        .bg(if mine {
                            look.colors.elevated_surface
                        } else {
                            look.colors.card_surface
                        })
                        .children(icon.as_ref().map(|icon| icon(key, window, cx)))
                        .child(
                            text(name, look.colors.primary_text, 17.0, 22.0)
                                .flex_1()
                                .min_w_0()
                                .px(px(16.0))
                                .truncate(),
                        )
                        .child(handle)
                        .into_any_element()
                };
                // The one that is held is drawn last, so that it lies above the others
                let mut rows = Vec::new();
                let mut above = None;
                for (i, key) in keys.iter().enumerate() {
                    let el = row(key, window, cx);
                    if held.as_ref() == Some(key) {
                        above = Some(
                            div()
                                .absolute()
                                .left_0()
                                .right_0()
                                .top(px(i as f32 * ORDER_ROW))
                                .child(el),
                        );
                        rows.push(div().flex_none().h(px(ORDER_ROW)).into_any_element());
                    } else {
                        rows.push(el);
                    }
                }
                let confirm: Click = Rc::new(move |_, window, cx| {
                    let keys = state.read(cx).keys.clone();
                    if let Some(on) = &on_confirm {
                        on(&keys, window, cx);
                    }
                });
                vec![
                    centred(medium(title, look.colors.primary_text, 19.0, 25.0))
                        .px(px(24.0))
                        .pt(px(38.0))
                        .pb(px(22.0))
                        .into_any_element(),
                    div()
                        .id(sub(&id, "list"))
                        .min_h_0()
                        .w_full()
                        .overflow_y_scroll()
                        .child(
                            div()
                                .relative()
                                .flex()
                                .flex_col()
                                .children(rows)
                                .children(above),
                        )
                        .into_any_element(),
                    answers(&id, 38.0, look, cancel, confirm).into_any_element(),
                ]
            },
        )
    }
}
