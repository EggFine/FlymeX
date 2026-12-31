//! Unofficial Flyme-style components for [GPUI Kit](https://gpui-kit.com).
//!
//! Call [`init`] once when the app starts, then build pages from [`FlymeScaffold`], [`FlymeGroup`] and the rows in it.

#[cfg(not(any(feature = "gpui-pre", feature = "gpui-fast")))]
compile_error!("flymex-gpui needs a GPUI engine: enable `gpui-pre` (the default) or `gpui-fast`");

mod anim;
mod badge;
mod basics;
mod bits;
mod button;
mod color;
mod controls;
mod entry;
mod glyph;
mod marks;
mod menu;
mod panel;
mod picker;
mod progress;
mod scaffold;
mod seek;
mod slide;
mod tabs;
mod theme;
mod toast;
mod touch;
mod wheel;
mod window;

pub use badge::{FlymeBadge, FlymeBadgeBox};
pub use bits::{
    FlymeEmpty, FlymeIconShape, FlymeLoadingSheet, FlymeNotice, FlymePageDots, FlymeRating,
};
pub use button::{FlymeButton, FlymeButtonLook, FlymeFootButton, FlymePanelButton};
pub use color::{FlymeColorBar, FlymeColorItem, FlymeColorWindow, FlymeHues};
pub use controls::{
    FlymeAction, FlymeArrow, FlymeChoice, FlymeCommand, FlymeGroup, FlymeSection, FlymeToggle,
};
pub use entry::{FlymeCodeInput, FlymeFold, FlymeFoldText};
pub use glyph::{FlymeGlyph, FlymePen};
pub use marks::{FlymeCheck, FlymeChips, FlymeRadio, FlymeRadioRow, FlymeWeekdays};
pub use menu::{FlymeMenu, FlymeMenuItem, FlymeTip};
pub use panel::{
    FlymeActionSheet, FlymeChoiceSheet, FlymeDialogText, FlymeFootAction, FlymeOrderSheet,
    FlymePanelInput, FlymeSheet,
};
pub use picker::{
    FlymePicker, FlymePickerBar, FlymePickerItem, FlymePickerWindow, FlymeSearchField,
};
pub use progress::{
    FlymeLoading, FlymeProgressBar, FlymeProgressButton, FlymeProgressRing, FlymeProgressState,
};
pub use scaffold::{
    FlymeBottomBar, FlymeBottomItem, FlymeScaffold, FlymeSelectAction, FlymeSelectActions,
    FlymeSelectBar,
};
pub use seek::{FlymeSeekBar, FlymeStepBar};
pub use tabs::{FlymeSlideTabs, FlymeTabs};
pub use theme::{FlymeColors, FlymeLook, FlymeMode, FlymeTexts, FlymeTheme, FlymeTones};
pub use toast::FlymeToast;
pub use wheel::{FlymeDate, FlymeDateSheet, FlymeTimeSheet};
pub use window::{FlymeScrim, FlymeWindow};

/// Sets up GPUI Kit and the theme. Call it once, before the first window opens.
pub fn init(cx: &mut gpui_kit::App) {
    gpui_kit::init(cx);
    window::init(cx);
    FlymeTheme::install(cx);
    // A window that follows the system has to be drawn again when the system changes between light and dark
    cx.observe_new::<gpui_kit::base::Root>(|_, window, cx| {
        if let Some(window) = window {
            cx.observe_window_appearance(window, |_, window, _| window.refresh())
                .detach();
        }
    })
    .detach();
}
