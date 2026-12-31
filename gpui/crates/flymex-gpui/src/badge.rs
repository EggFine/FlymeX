use gpui_kit::{
    AnyElement, App, FontWeight, InteractiveElement, IntoElement, ParentElement, RenderOnce, Role,
    SharedString, StatefulInteractiveElement, StyleRefinement, Styled, Window,
    base::StyledExt as _, div, prelude::FluentBuilder, px,
};

use crate::{
    basics::{parent, styled, text},
    theme::{FlymeTheme, argb},
};

/// NewMessageView: a short word or a number on red, or only a dot.
#[derive(IntoElement)]
pub struct FlymeBadge {
    text: Option<SharedString>,
    hidden: bool,
    rim: bool,
    style: StyleRefinement,
}

impl FlymeBadge {
    pub fn dot() -> Self {
        Self {
            text: None,
            hidden: false,
            rim: false,
            style: StyleRefinement::default(),
        }
    }

    pub fn text(text: impl Into<SharedString>) -> Self {
        Self {
            text: Some(text.into()).filter(|t| !t.is_empty()),
            ..Self::dot()
        }
    }

    /// How many there are. None at all shows nothing, and more than 99 show as `99+`.
    pub fn count(count: usize) -> Self {
        Self::count_to(count, 99)
    }

    pub fn count_to(count: usize, max: usize) -> Self {
        let words = if count > max {
            format!("{max}+")
        } else {
            count.to_string()
        };
        Self {
            hidden: count == 0,
            ..Self::text(words)
        }
    }

    /// With the fine line that sets it off from what it lies on.
    pub(crate) fn rim(mut self) -> Self {
        self.rim = true;
        self
    }

    pub(crate) fn is_dot(&self) -> bool {
        self.text.is_none()
    }
}

styled!(FlymeBadge, FlymeBadgeBox);

impl RenderOnce for FlymeBadge {
    fn render(self, window: &mut Window, cx: &mut App) -> impl IntoElement {
        let look = FlymeTheme::look(window, cx);
        if self.hidden {
            return div().into_any_element();
        }
        let ground = look.tones.error;
        let ink = argb(if look.is_dark { 0xFFFFEDEA } else { 0xFFFFFFFF });
        let mark = match self.text {
            None => div()
                .id("flyme-dot")
                .role(Role::Image)
                .aria_label(look.texts.unread.clone())
                .size(px(8.0))
                .rounded(px(4.0))
                .bg(ground)
                .into_any_element(),
            Some(words) => text(words, ink, 10.0, 14.0)
                .font_weight(FontWeight::BOLD)
                .flex()
                .items_center()
                .justify_center()
                .whitespace_nowrap()
                .min_w(px(18.0))
                .min_h(px(18.0))
                .px(px(if self.rim { 3.0 } else { 5.0 }))
                .py(px(2.0))
                .rounded_full()
                .bg(ground)
                .into_any_element(),
        };
        div()
            .flex_none()
            .when(self.rim, |el| el.p(px(1.0)).rounded_full().bg(ink))
            .child(mark)
            .refine_style(&self.style)
            .into_any_element()
    }
}

/// NewBadgeView: lays a [`FlymeBadge`] on the upper outer corner of an icon, set off by a fine line. A dot stays inside the
/// corner, and a number reaches beyond it without taking up room.
#[derive(IntoElement)]
pub struct FlymeBadgeBox {
    badge: FlymeBadge,
    /// Where the middle of a number lies, from the upper outer corner.
    corner: (f32, f32),
    style: StyleRefinement,
    children: Vec<AnyElement>,
}

parent!(FlymeBadgeBox);

impl FlymeBadgeBox {
    pub fn new(badge: FlymeBadge) -> Self {
        Self {
            badge: badge.rim(),
            corner: (2.0, 3.0),
            style: StyleRefinement::default(),
            children: Vec::new(),
        }
    }

    pub(crate) fn at_corner(mut self) -> Self {
        self.corner = (0.0, 0.0);
        self
    }
}

impl RenderOnce for FlymeBadgeBox {
    fn render(self, _: &mut Window, _: &mut App) -> impl IntoElement {
        let spot = if self.badge.is_dot() {
            div().absolute().top_0().right_0()
        } else {
            // Has no size, so what it holds lies around the point
            div()
                .absolute()
                .top(px(self.corner.1))
                .right(px(self.corner.0))
                .size_0()
                .flex()
                .items_center()
                .justify_center()
        };
        div()
            .relative()
            .flex_none()
            .children(self.children)
            .child(spot.child(self.badge))
            .refine_style(&self.style)
    }
}
