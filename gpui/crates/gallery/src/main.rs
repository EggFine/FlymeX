//! Shows the components of FlymeX, each on a page of its own.
//!
//! `flymex-gallery` opens the window. With the feature `screenshots`, `flymex-gallery --shots <folder>` draws every page into a
//! PNG without one.

#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod components;
mod icons;
mod lists;
mod pages;
mod panels;
#[cfg(feature = "screenshots")]
mod shots;
mod status;
mod windows;

use std::collections::BTreeSet;

use flymex_gpui::{
    FlymeAction, FlymeChoice, FlymeDate, FlymeGroup, FlymeMenuItem, FlymeMode, FlymeScaffold,
    FlymeSection, FlymeTexts, FlymeTheme, FlymeToggle,
};
use gpui_kit::{
    AnyElement, App, AppContext as _, Context, Entity, Hsla, IntoElement, ParentElement, Render,
    ScrollHandle, SharedString, Styled, Window, WindowBounds, WindowOptions,
    base::input::InputState, div, prelude::FluentBuilder, px, size,
};

use components::{COMPONENTS, Component, Kind};

/// Something that a page shows above itself.
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Open {
    Choice,
    Confirm,
    Notice,
    Input,
    Actions,
    Order,
    Time,
    Birthday,
    Pickup,
    Busy,
    BusySilent,
    One,
    Several,
    Window,
    Color,
    Tip(usize),
}

/// What the reader has chosen, on all pages.
pub struct Gallery {
    pub chinese: bool,
    pub page: Option<&'static Component>,
    pub open: Option<Open>,
    home: ScrollHandle,
    pub taps: usize,
    pub last: Option<SharedString>,
    pub on: BTreeSet<&'static str>,
    pub picks: std::collections::BTreeMap<&'static str, usize>,
    pub sizes: std::collections::BTreeMap<&'static str, f32>,
    pub days: BTreeSet<usize>,
    pub topics: BTreeSet<usize>,
    pub files: BTreeSet<usize>,
    pub chosen: Option<BTreeSet<usize>>,
    pub code: SharedString,
    pub wrong: bool,
    pub done: bool,
    pub pin: SharedString,
    pub works: std::collections::BTreeMap<&'static str, Option<f32>>,
    pub phone: Option<SharedString>,
    pub name: Entity<InputState>,
    pub order: Vec<SharedString>,
    pub time: (u32, u32),
    pub birthday: FlymeDate,
    pub pickup: FlymeDate,
    pub city: Vec<SharedString>,
    pub visited: Vec<SharedString>,
    pub color: Hsla,
}

fn day(year: i32, month: u32, day: u32) -> FlymeDate {
    FlymeDate::new(year, month, day).expect("a day of the calendar")
}

impl Gallery {
    pub fn new(chinese: bool, window: &mut Window, cx: &mut Context<Self>) -> Self {
        let name = cx.new(|cx| InputState::new(window, cx));
        cx.observe(&name, |_, _, cx| cx.notify()).detach();
        FlymeTheme::set_texts(texts(chinese), cx);
        Self {
            chinese,
            page: None,
            open: None,
            home: ScrollHandle::new(),
            taps: 0,
            last: None,
            on: [
                "wifi",
                "haptics",
                "mobile",
                "enabled",
                "calls",
                "phone",
                "birthdays",
                "meetings",
            ]
            .into(),
            picks: [
                ("three", 1),
                ("many", 5),
                ("speed", 1),
                ("rest", 2),
                ("charge", 1),
                ("font", 1),
                ("memory", 2),
                ("stars", 3),
                ("count", 5),
                ("dots", 1),
            ]
            .into(),
            sizes: [("icon", 100.0), ("volume", 70.0), ("hue", 0.55)].into(),
            days: (0..5).collect(),
            topics: [1, 4].into(),
            files: (0..5).collect(),
            chosen: None,
            code: "".into(),
            wrong: false,
            done: false,
            pin: "20".into(),
            works: [
                ("bar", Some(0.6)),
                ("ring", Some(0.6)),
                ("wide", None),
                ("wide half", Some(0.48)),
                ("clock", None),
                ("calendar", Some(0.6)),
                ("weather", Some(1.0)),
            ]
            .into(),
            phone: None,
            name,
            order: ["wifi", "bluetooth", "torch", "flight"]
                .map(Into::into)
                .into(),
            time: (7, 30),
            birthday: day(1996, 2, 29),
            pickup: day(2026, 3, 11),
            city: vec!["Zhuhai".into()],
            visited: Vec::new(),
            color: gpui_kit::rgb(0x26CBFF).into(),
        }
    }

    /// The gallery speaks two languages. Both stand side by side where they are used.
    pub fn say(&self, zh: &'static str, en: &'static str) -> SharedString {
        if self.chinese { zh.into() } else { en.into() }
    }

    pub fn pick(&self, key: &str) -> usize {
        self.picks.get(key).copied().unwrap_or(0)
    }

    pub fn is(&self, open: Open) -> bool {
        self.open == Some(open)
    }

    fn speak(&mut self, chinese: bool, cx: &mut Context<Self>) {
        self.chinese = chinese;
        FlymeTheme::set_texts(texts(chinese), cx);
        cx.notify();
    }

    pub fn go(&mut self, page: Option<&'static Component>, cx: &mut Context<Self>) {
        self.page = page;
        self.open = None;
        self.last = None;
        cx.notify();
    }

    /// Something that takes a while: `None` until it is started, and then up to 1.
    pub fn work(&mut self, key: &'static str, cx: &mut Context<Self>) {
        self.works.insert(key, Some(0.0));
        cx.notify();
        cx.spawn(async move |this, cx| {
            loop {
                cx.background_executor()
                    .timer(std::time::Duration::from_millis(400))
                    .await;
                let more = this.update(cx, |this, cx| {
                    let Some(Some(done)) = this.works.get_mut(key) else {
                        return false;
                    };
                    *done = (*done + 0.08).min(1.0);
                    cx.notify();
                    *done < 1.0
                });
                if !matches!(more, Ok(true)) {
                    break;
                }
            }
        })
        .detach();
    }
}

/// Changes the gallery and draws it again.
pub fn on<E, F>(cx: &Context<Gallery>, act: F) -> impl Fn(&E, &mut Window, &mut App) + use<E, F>
where
    E: 'static,
    F: Fn(&mut Gallery, &E) + 'static,
{
    let gallery = cx.weak_entity();
    move |event, _, cx| {
        gallery
            .update(cx, |gallery, cx| {
                act(gallery, event);
                cx.notify();
            })
            .ok();
    }
}

pub fn note(text: impl Into<SharedString>, window: &Window, cx: &App) -> impl IntoElement {
    div()
        .w_full()
        .px(px(32.0))
        .py(px(8.0))
        .text_size(px(14.0))
        .line_height(px(20.0))
        .text_color(FlymeTheme::look(window, cx).colors.secondary_text)
        .child(text.into())
}

/// The page of one component: what it is for, and then the thing itself.
pub fn page(
    gallery: &Gallery,
    component: &'static Component,
    window: &Window,
    cx: &Context<Gallery>,
) -> FlymeScaffold {
    let (name, about) = (component.name, component.about);
    FlymeScaffold::new(component.key(), gallery.say(name.0, name.1))
        .on_back(cx.listener(|this, _, _, cx| this.go(None, cx)))
        .child(note(gallery.say(about.0, about.1), window, cx))
}

impl Gallery {
    fn catalog(&mut self, window: &mut Window, cx: &mut Context<Self>) -> AnyElement {
        let mode = FlymeTheme::mode(cx);
        let dark = FlymeTheme::look(window, cx).is_dark;
        let modes = [FlymeMode::Light, FlymeMode::Dark, FlymeMode::System];
        let mut scaffold = FlymeScaffold::new("home", "FlymeX")
            .track_scroll(&self.home)
            .actions([
                FlymeMenuItem::new(
                    self.say("切换深色模式", "Switch dark mode"),
                    move |_, _, cx| {
                        FlymeTheme::set_mode(
                            if dark {
                                FlymeMode::Light
                            } else {
                                FlymeMode::Dark
                            },
                            cx,
                        )
                    },
                ),
                FlymeMenuItem::new(
                    self.say("English", "简体中文"),
                    cx.listener(|this, _, _, cx| this.speak(!this.chinese, cx)),
                ),
            ])
            .child(FlymeSection::new(self.say("外观", "Appearance")))
            .child(
                FlymeGroup::new()
                    .child(
                        FlymeToggle::new("dark", self.say("深色模式", "Dark mode"))
                            .checked(dark)
                            .on_change(|on, _, cx| {
                                FlymeTheme::set_mode(
                                    if *on {
                                        FlymeMode::Dark
                                    } else {
                                        FlymeMode::Light
                                    },
                                    cx,
                                )
                            }),
                    )
                    .child(
                        FlymeChoice::new(
                            "mode",
                            self.say("主题", "Theme"),
                            [
                                self.say("浅色", "Light"),
                                self.say("深色", "Dark"),
                                self.say("跟随系统", "Like the system"),
                            ],
                        )
                        .selected(modes.iter().position(|m| *m == mode).unwrap_or(2))
                        .on_select(move |at, _, cx| FlymeTheme::set_mode(modes[*at], cx)),
                    )
                    .child(
                        FlymeChoice::new(
                            "language",
                            self.say("语言", "Language"),
                            ["简体中文", "English"],
                        )
                        .selected(if self.chinese { 0 } else { 1 })
                        .on_select(cx.listener(|this, at, _, cx| this.speak(*at == 0, cx))),
                    ),
            );
        for kind in Kind::ALL {
            let (zh, en) = kind.name();
            scaffold = scaffold.child(FlymeSection::new(self.say(zh, en))).child(
                FlymeGroup::new().children(COMPONENTS.iter().filter(|c| c.kind == kind).map(|c| {
                    FlymeAction::new(c.key(), self.say(c.name.0, c.name.1))
                        .summary(c.api)
                        .on_click(cx.listener(move |this, _, _, cx| this.go(Some(c), cx)))
                })),
            );
        }
        scaffold
            .child(FlymeSection::new(self.say("关于", "About")))
            .child(
                FlymeGroup::new()
                    .child(FlymeAction::new("version", self.say("版本", "Version")).summary(env!("CARGO_PKG_VERSION")))
                    .child(
                        FlymeAction::new("source", self.say("源代码", "Source code"))
                            .summary("github.com/EggFine/FlymeX")
                            .on_click(|_, _, cx| cx.open_url("https://github.com/EggFine/FlymeX")),
                    ),
            )
            .child(note(
                self.say(
                    "FlymeX 是非官方项目，与魅族没有关联。Flyme 是魅族的商标。",
                    "FlymeX is unofficial and not affiliated with Meizu. Flyme is a trademark of Meizu.",
                ),
                window,
                cx,
            ))
            .into_any_element()
    }
}

impl Render for Gallery {
    fn render(&mut self, window: &mut Window, cx: &mut Context<Self>) -> impl IntoElement {
        let content = match self.page {
            Some(component) => (component.page)(self, component, window, cx),
            None => self.catalog(window, cx),
        };
        div()
            .size_full()
            .when(cfg!(target_os = "linux"), |el| {
                el.font_family("Noto Sans CJK SC")
            })
            .child(content)
    }
}

/// The words of the components themselves, which speak English unless they are told otherwise.
fn texts(chinese: bool) -> FlymeTexts {
    if !chinese {
        return FlymeTexts::default();
    }
    FlymeTexts {
        back: "返回".into(),
        more: "更多选项".into(),
        ok: "确定".into(),
        cancel: "取消".into(),
        reset: "重置".into(),
        clear: "清除".into(),
        search: "搜索".into(),
        loading: "正在加载…".into(),
        nothing_found: "没有找到".into(),
        selected: std::rc::Rc::new(|n| format!("已选 {n} 项").into()),
        move_up: "上移".into(),
        move_down: "下移".into(),
        hour: "时".into(),
        minute: "分".into(),
        custom_color: "自定义".into(),
        hue: "色相".into(),
        saturation: "饱和度".into(),
        brightness: "亮度".into(),
        color_code: "颜色代码".into(),
        invalid_color_code: std::rc::Rc::new(|code| {
            format!("请输入 6 位或 8 位代码，例如 {code}").into()
        }),
        close: "关闭".into(),
        unread: "有新内容".into(),
        page_of: std::rc::Rc::new(|page, count| format!("第 {page} 页，共 {count} 页").into()),
        weekdays: ["一", "二", "三", "四", "五", "六", "日"].map(Into::into),
        weekday_names: [
            "星期一",
            "星期二",
            "星期三",
            "星期四",
            "星期五",
            "星期六",
            "星期日",
        ]
        .map(Into::into),
        rating: "评分".into(),
        stars: std::rc::Rc::new(|some, all| format!("{some} 颗星，共 {all} 颗").into()),
        delete: "删除".into(),
        select_all: "全选".into(),
        select_none: "全不选".into(),
        unfold: "更多".into(),
        year: "年".into(),
        month: "月".into(),
        day: "日".into(),
        date_names: ["年", "月", "日"].map(Into::into),
    }
}

/// Chinese, or English for every other language of the system.
fn speaks_chinese() -> bool {
    ["LC_ALL", "LC_MESSAGES", "LANG"]
        .iter()
        .find_map(|name| std::env::var(name).ok().filter(|value| !value.is_empty()))
        .is_some_and(|language| language.starts_with("zh"))
}

fn main() {
    let arguments: Vec<String> = std::env::args().skip(1).collect();
    if arguments.first().is_some_and(|word| word == "--shots") {
        #[cfg(feature = "screenshots")]
        shots::draw(&arguments[1..]);
        #[cfg(not(feature = "screenshots"))]
        eprintln!("--shots needs the feature `screenshots`");
        return;
    }
    gpui_kit::platform::application().run(|cx: &mut App| {
        flymex_gpui::init(cx);
        // The title bar comes on top of this, and has to stay on a low screen
        let room = cx.primary_display().map_or(px(860.0), |display| {
            display.visible_bounds().size.height - px(80.0)
        });
        let bounds = gpui_kit::Bounds::centered(None, size(px(420.0), px(860.0).min(room)), cx);
        let options = WindowOptions {
            window_bounds: Some(WindowBounds::Windowed(bounds)),
            window_min_size: Some(size(px(320.0), px(480.0))),
            ..Default::default()
        };
        gpui_kit::open_window(options, cx, |window, cx| {
            window.set_window_title("FlymeX");
            cx.new(|cx| Gallery::new(speaks_chinese(), window, cx))
        })
        .detach();
        cx.on_window_closed(|cx, _| {
            if cx.windows().is_empty() {
                cx.quit();
            }
        })
        .detach();
        cx.activate(true);
    });
}
