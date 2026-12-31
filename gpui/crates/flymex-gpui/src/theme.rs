use std::rc::Rc;

use gpui_kit::{App, Global, Hsla, Rgba, SharedString, Window, WindowAppearance};

/// A colour written as in the Kotlin code, `0xAARRGGBB`.
pub(crate) fn argb(value: u32) -> Hsla {
    Rgba {
        r: (value >> 16 & 0xFF) as f32 / 255.0,
        g: (value >> 8 & 0xFF) as f32 / 255.0,
        b: (value & 0xFF) as f32 / 255.0,
        a: (value >> 24) as f32 / 255.0,
    }
    .into()
}

/// The same colour as `0xAARRGGBB`.
pub(crate) fn to_argb(color: Hsla) -> u32 {
    let c: Rgba = color.into();
    let part = |v: f32| (v.clamp(0.0, 1.0) * 255.0).round() as u32;
    part(c.a) << 24 | part(c.r) << 16 | part(c.g) << 8 | part(c.b)
}

/// `Color.lerp`, good enough in plain RGB for the short ways it goes here.
pub(crate) fn mix(from: Hsla, to: Hsla, t: f32) -> Hsla {
    let (a, b): (Rgba, Rgba) = (from.into(), to.into());
    let go = |x: f32, y: f32| x + (y - x) * t.clamp(0.0, 1.0);
    Rgba {
        r: go(a.r, b.r),
        g: go(a.g, b.g),
        b: go(a.b, b.b),
        a: go(a.a, b.a),
    }
    .into()
}

macro_rules! table {
    ($(#[$about:meta])* $name:ident { $($(#[$note:meta])* $field:ident: $light:expr, $dark:expr;)* }) => {
        $(#[$about])*
        #[derive(Clone, Copy, Debug, PartialEq)]
        pub struct $name { $($(#[$note])* pub $field: Hsla,)* }

        impl $name {
            pub fn light() -> Self { Self { $($field: argb($light),)* } }
            pub fn dark() -> Self { Self { $($field: argb($dark),)* } }
            /// Every colour with the name of its field.
            pub fn entries(&self) -> Vec<(&'static str, Hsla)> { vec![$((stringify!($field), self.$field),)*] }
        }
    };
}

table! {
    /// The colours of Flyme 12.7 Settings: its primary blue and the matching surfaces.
    FlymeColors {
        page_background: 0xFFF5F5F5, 0xFF0B0B0C;
        card_surface: 0xFFFFFFFF, 0xFF1C1C1E;
        elevated_surface: 0xFFF1F5F9, 0xFF292C33;
        primary_text: 0xFF000000, 0xFFEEEEEE;
        secondary_text: 0x993C3C43, 0x73EBEBF5;
        accent: 0xFF206CFF, 0xFF1564ED;
        divider: 0x0D000000, 0x0DFFFFFF;
    }
}

impl FlymeColors {
    /// The accent as the ground of something that is on.
    pub fn active_container(&self) -> Hsla {
        self.accent.alpha(0.1)
    }
}

table! {
    /// Tones of Flyme 12.7 Settings beside its [`FlymeColors`].
    FlymeTones {
        track: 0x1A8F8F9A, 0x1F747480;
        mark: 0x404D4D4D, 0x4088888C;
        strong: 0x664D4D4D, 0x6679797E;
        on_brand: 0xFFFFFFFF, 0xFFEFF6FF;
        pressed: 0x1A767680, 0x24767680;
        button: 0x05000000, 0x0A747480;
        ring: 0xFFD9D9D9, 0xFF262626;
        picker: 0xFFFFFFFF, 0xFF17171A;
        picker_dim: 0x1A000000, 0x80000000;
        dim: 0x1A000000, 0x80000000;
        soft: 0xFFE1ECFE, 0xFF172747;
        hint: 0x33000000, 0x33EEEEEE;
        off_text: 0x4D000000, 0x4DEEEEEE;
        error: 0xFFFF0000, 0xFFE7000C;
        menu: 0xE6000000, 0xFFEEEEEE;
        spot: 0x1F767680, 0x29767680;
    }
}

type Counted = Rc<dyn Fn(usize) -> SharedString>;
type Paged = Rc<dyn Fn(usize, usize) -> SharedString>;
type Named = Rc<dyn Fn(&str) -> SharedString>;
type Rated = Rc<dyn Fn(&str, usize) -> SharedString>;

/// What the components say by themselves. English unless the app passes its own words.
#[derive(Clone)]
pub struct FlymeTexts {
    pub back: SharedString,
    /// The menu behind the three dots.
    pub more: SharedString,
    pub ok: SharedString,
    pub cancel: SharedString,
    pub reset: SharedString,
    pub clear: SharedString,
    pub search: SharedString,
    pub loading: SharedString,
    pub nothing_found: SharedString,
    /// The title of a picker once so many things are chosen.
    pub selected: Counted,
    pub move_up: SharedString,
    pub move_down: SharedString,
    /// Short, as they stand beside the wheels.
    pub hour: SharedString,
    pub minute: SharedString,
    pub custom_color: SharedString,
    pub hue: SharedString,
    pub saturation: SharedString,
    pub brightness: SharedString,
    pub color_code: SharedString,
    /// Below a code that is none, with one that is.
    pub invalid_color_code: Named,
    pub close: SharedString,
    /// What a dot without a number stands for.
    pub unread: SharedString,
    /// Which page of how many is shown, counted from 1.
    pub page_of: Paged,
    /// From Monday on, as they stand in narrow marks.
    pub weekdays: [SharedString; 7],
    /// From Monday on, as they are read out.
    pub weekday_names: [SharedString; 7],
    pub rating: SharedString,
    /// How many stars there are, and out of how many.
    pub stars: Rated,
    pub delete: SharedString,
    /// Beside the count of what is chosen: takes everything, or nothing once everything is chosen.
    pub select_all: SharedString,
    pub select_none: SharedString,
    /// At the end of a text that goes on.
    pub unfold: SharedString,
    /// Short, as they stand beside the wheels.
    pub year: SharedString,
    pub month: SharedString,
    pub day: SharedString,
    /// Year, month and day, as they are read out.
    pub date_names: [SharedString; 3],
}

impl Default for FlymeTexts {
    fn default() -> Self {
        Self {
            back: "Back".into(),
            more: "More options".into(),
            ok: "OK".into(),
            cancel: "Cancel".into(),
            reset: "Reset".into(),
            clear: "Clear".into(),
            search: "Search".into(),
            loading: "Loading…".into(),
            nothing_found: "Nothing found".into(),
            selected: Rc::new(|n| format!("{n} selected").into()),
            move_up: "Move up".into(),
            move_down: "Move down".into(),
            hour: "h".into(),
            minute: "min".into(),
            custom_color: "Custom".into(),
            hue: "Hue".into(),
            saturation: "Saturation".into(),
            brightness: "Brightness".into(),
            color_code: "Color code".into(),
            invalid_color_code: Rc::new(|code| {
                format!("Enter 6 or 8 digits, for example {code}").into()
            }),
            close: "Close".into(),
            unread: "New".into(),
            page_of: Rc::new(|page, count| format!("Page {page} of {count}").into()),
            weekdays: ["Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"].map(Into::into),
            weekday_names: [
                "Monday",
                "Tuesday",
                "Wednesday",
                "Thursday",
                "Friday",
                "Saturday",
                "Sunday",
            ]
            .map(Into::into),
            rating: "Rating".into(),
            stars: Rc::new(|some, all| format!("{some} of {all} stars").into()),
            delete: "Delete".into(),
            select_all: "All".into(),
            select_none: "None".into(),
            unfold: "More".into(),
            year: "y".into(),
            month: "m".into(),
            day: "d".into(),
            date_names: ["Year", "Month", "Day"].map(Into::into),
        }
    }
}

/// Which of the two looks is used.
#[derive(Clone, Copy, Debug, Default, PartialEq, Eq)]
pub enum FlymeMode {
    Light,
    Dark,
    /// Follows the system, and changes with it.
    #[default]
    System,
}

/// The look of the whole app. Set it once with [`crate::init`] and read it with [`FlymeTheme::look`].
pub struct FlymeTheme {
    mode: FlymeMode,
    texts: Rc<FlymeTexts>,
}

impl Global for FlymeTheme {}

/// What a component draws with.
#[derive(Clone)]
pub struct FlymeLook {
    pub is_dark: bool,
    pub colors: FlymeColors,
    pub tones: FlymeTones,
    pub texts: Rc<FlymeTexts>,
}

impl FlymeTheme {
    pub(crate) fn install(cx: &mut App) {
        if !cx.has_global::<Self>() {
            cx.set_global(Self {
                mode: FlymeMode::System,
                texts: Rc::new(FlymeTexts::default()),
            });
        }
    }

    pub fn mode(cx: &App) -> FlymeMode {
        cx.try_global::<Self>()
            .map_or(FlymeMode::System, |t| t.mode)
    }

    /// Light, dark, or as the system is. Every window is drawn anew.
    pub fn set_mode(mode: FlymeMode, cx: &mut App) {
        Self::install(cx);
        cx.global_mut::<Self>().mode = mode;
        cx.refresh_windows();
    }

    /// The words of the components in the language of the app.
    pub fn set_texts(texts: FlymeTexts, cx: &mut App) {
        Self::install(cx);
        cx.global_mut::<Self>().texts = Rc::new(texts);
        cx.refresh_windows();
    }

    /// The look in this window.
    pub fn look(window: &Window, cx: &App) -> FlymeLook {
        let theme = cx.try_global::<Self>();
        let is_dark = match theme.map_or(FlymeMode::System, |t| t.mode) {
            FlymeMode::Light => false,
            FlymeMode::Dark => true,
            FlymeMode::System => matches!(
                window.appearance(),
                WindowAppearance::Dark | WindowAppearance::VibrantDark
            ),
        };
        FlymeLook {
            is_dark,
            colors: if is_dark {
                FlymeColors::dark()
            } else {
                FlymeColors::light()
            },
            tones: if is_dark {
                FlymeTones::dark()
            } else {
                FlymeTones::light()
            },
            texts: theme.map_or_else(Default::default, |t| t.texts.clone()),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const KOTLIN: &str = include_str!(concat!(
        env!("CARGO_MANIFEST_DIR"),
        "/../../../flymex/src/commonMain/kotlin/com/eggfine/flymex/FlymeTheme.kt"
    ));

    /// `name = Color(0x…)` pairs of `val <which> = <class>( … )`.
    fn kotlin(which: &str, class: &str) -> Vec<(String, u32)> {
        let start = KOTLIN
            .find(&format!("val {which} = {class}("))
            .expect("the table is in FlymeTheme.kt");
        let body = &KOTLIN[start..];
        let body = &body[..body.find("\n        )").expect("the table ends")];
        let body = body.split_once(&format!("{class}(")).unwrap().1;
        body.split(',')
            .filter_map(|part| part.split_once('='))
            .map(|(name, value)| (name.trim(), value.trim()))
            .filter(|(name, _)| *name != "isDark")
            .map(|(name, value)| {
                let color = match value {
                    "Color.White" => 0xFFFFFFFF,
                    "Color.Black" => 0xFF000000,
                    "Color.Red" => 0xFFFF0000,
                    _ => {
                        let hex = value
                            .strip_prefix("Color(0x")
                            .and_then(|v| v.strip_suffix(')'))
                            .unwrap_or_else(|| panic!("no colour: {name} = {value}"));
                        u32::from_str_radix(hex, 16).unwrap()
                    }
                };
                let mut snake = String::new();
                for c in name.chars() {
                    if c.is_uppercase() {
                        snake.push('_');
                    }
                    snake.extend(c.to_lowercase());
                }
                (snake, color)
            })
            .collect()
    }

    fn rust(entries: Vec<(&'static str, Hsla)>) -> Vec<(String, u32)> {
        let mut all: Vec<_> = entries
            .into_iter()
            .map(|(name, color)| (name.to_string(), to_argb(color)))
            .collect();
        all.sort();
        all
    }

    fn sorted(mut all: Vec<(String, u32)>) -> Vec<(String, u32)> {
        all.sort();
        all
    }

    #[test]
    fn colors_are_those_of_the_kotlin_theme() {
        let colors = [
            ("Light", FlymeColors::light()),
            ("Dark", FlymeColors::dark()),
        ];
        for (which, table) in colors {
            let kotlin = sorted(kotlin(which, "FlymeColors"));
            assert_eq!(kotlin.len(), 7, "{which}");
            assert_eq!(rust(table.entries()), kotlin, "{which}");
        }
        let tones = [("Light", FlymeTones::light()), ("Dark", FlymeTones::dark())];
        for (which, table) in tones {
            let kotlin = sorted(kotlin(which, "FlymeTones"));
            assert_eq!(kotlin.len(), 16, "{which}");
            assert_eq!(rust(table.entries()), kotlin, "{which}");
        }
    }
}
