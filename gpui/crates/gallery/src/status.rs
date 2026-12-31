use flymex_gpui::*;
use gpui_kit::{
    AnyElement, Context, IntoElement, ParentElement, SharedString, Styled, Window, div, px,
};

use crate::{Gallery, components::Component, icons, on, page};

type Cx<'a> = Context<'a, Gallery>;

fn percent(part: f32) -> String {
    format!("{}%", (part * 100.0).round())
}

pub fn loading(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let list = if g.on.contains("searching") {
        FlymeGroup::new().child(
            div()
                .w_full()
                .py(px(48.0))
                .flex()
                .justify_center()
                .child(FlymeLoading::new("list")),
        )
    } else {
        let search = cx.listener(|g, _: &gpui_kit::ClickEvent, _, cx| {
            g.on.insert("searching");
            cx.notify();
            cx.spawn(async move |this, cx| {
                cx.background_executor()
                    .timer(std::time::Duration::from_millis(2500))
                    .await;
                this.update(cx, |g, cx| {
                    g.on.remove("searching");
                    cx.notify();
                })
                .ok();
            })
            .detach();
        });
        FlymeGroup::new()
            .child(
                FlymeAction::new("living", g.say("客厅", "Living room"))
                    .summary(g.say("已连接", "Connected")),
            )
            .child(
                FlymeAction::new("bed", g.say("卧室", "Bedroom"))
                    .summary(g.say("未连接", "Not connected")),
            )
            .child(FlymeCommand::new("search", g.say("重新搜索", "Search again")).on_click(search))
    };
    page(g, c, window, cx)
        .child(
            div()
                .w_full()
                .py(px(48.0))
                .flex()
                .justify_center()
                .child(FlymeLoading::new("page")),
        )
        .child(FlymeSection::new(g.say("用在列表里", "In a list")))
        .child(list)
        .into_any_element()
}

/// Starts the work under `key` again.
fn again(
    key: &'static str,
    cx: &Cx,
) -> impl Fn(&gpui_kit::ClickEvent, &mut Window, &mut gpui_kit::App) + 'static {
    cx.listener(move |g, _, _, cx| g.work(key, cx))
}

pub fn progress_bar(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let part = g.works["bar"].unwrap_or(0.0);
    let name = g.say("系统更新", "System update");
    let words: SharedString = match (part < 1.0, g.chinese) {
        (true, true) => format!("已下载 {}", percent(part)).into(),
        (true, false) => format!("{} downloaded", percent(part)).into(),
        (false, _) => g.say("下载完成", "Downloaded"),
    };
    let waiting = g.say("正在连接", "Connecting");
    let inside = |bar: FlymeProgressBar| div().w_full().px(px(16.0)).pb(px(16.0)).child(bar);
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("知道进度", "Progress is known")))
        .child(
            FlymeGroup::new()
                .child(FlymeAction::new("update", name.clone()).summary(words))
                .child(inside(FlymeProgressBar::new("known", part).label(name)))
                .child(
                    FlymeCommand::new("again", g.say("重新下载", "Download again"))
                        .on_click(again("bar", cx)),
                ),
        )
        .child(FlymeSection::new(
            g.say("不知道进度", "Progress is not known"),
        ))
        .child(
            FlymeGroup::new()
                .child(FlymeAction::new("waiting", waiting.clone()))
                .child(inside(
                    FlymeProgressBar::new("unknown", None).label(waiting),
                )),
        )
        .into_any_element()
}

pub fn progress_ring(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let part = g.works["ring"].unwrap_or(0.0);
    let words = if g.chinese {
        format!("正在下载 {}", percent(part))
    } else {
        format!("Downloading, {}", percent(part))
    };
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("放在行尾", "At the end of a row")))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeAction::new("music", g.say("音乐", "Music"))
                        .summary(words)
                        .trailing(FlymeProgressRing::new("music-ring", part)),
                )
                .child(
                    FlymeAction::new("photos", g.say("照片", "Photos"))
                        .summary(g.say("正在等待", "Waiting"))
                        .trailing(FlymeProgressRing::new("photos-ring", None)),
                )
                .child(
                    FlymeCommand::new("again", g.say("重新下载", "Download again"))
                        .on_click(again("ring", cx)),
                ),
        )
        .child(FlymeSection::new(
            g.say("中间有内容", "With something in the middle"),
        ))
        .child(
            FlymeGroup::new().child(
                div()
                    .w_full()
                    .p(px(16.0))
                    .flex()
                    .items_center()
                    .justify_around()
                    .child(FlymeProgressRing::new("text", part).text(percent(part)))
                    .child(FlymeProgressRing::new("icon", part).icon(icons::download()))
                    .child(
                        FlymeProgressRing::new("large", part)
                            .text(percent(part))
                            .line(5.0)
                            .size(px(80.0)),
                    ),
            ),
        )
        .into_any_element()
}

pub fn progress_button(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    use FlymeProgressState::*;
    let (get, stop) = (g.say("下载", "Get"), g.say("停止", "Stop"));
    let work = |key: &'static str, wide: bool, cx: &Cx| {
        let done = g.works[key];
        let (state, text) = match done {
            None => (Ready, get.clone()),
            Some(done) if done < 1.0 => (
                Running,
                if wide {
                    percent(done).into()
                } else {
                    stop.clone()
                },
            ),
            Some(_) => (Done, g.say("打开", "Open")),
        };
        let button = FlymeProgressButton::new(key, text, state)
            .progress(done)
            .on_click(cx.listener(move |g, _, _, cx| {
                if g.works[key].is_none() {
                    g.work(key, cx);
                } else {
                    g.works.insert(key, None);
                    cx.notify();
                }
            }));
        if wide { button.wide() } else { button }
    };
    let row = |id: &'static str,
               name: SharedString,
               summary: SharedString,
               button: FlymeProgressButton| {
        FlymeAction::new(id, name).summary(summary).trailing(button)
    };
    let fixed =
        |id: &'static str, text: SharedString, state| FlymeProgressButton::new(id, text, state);
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("宽按钮", "Wide")))
        .child(
            FlymeGroup::new()
                .child(div().p(px(16.0)).child(work("wide", true, cx)))
                .child(div().p(px(16.0)).child(work("wide half", true, cx))),
        )
        .child(FlymeSection::new(g.say("小按钮", "Small")))
        .child(
            FlymeGroup::new()
                .child(row(
                    "a",
                    g.say("时钟", "Clock"),
                    g.say("还没有下载", "Not downloaded"),
                    work("clock", false, cx),
                ))
                .child(row(
                    "b",
                    g.say("日历", "Calendar"),
                    g.say("正在下载", "Downloading"),
                    work("calendar", false, cx),
                ))
                .child(row(
                    "c",
                    g.say("天气", "Weather"),
                    g.say("已经安装", "Installed"),
                    work("weather", false, cx),
                ))
                .child(row(
                    "d",
                    g.say("地图", "Maps"),
                    g.say("不知道进度", "Progress not known"),
                    fixed("maps", stop.clone(), Running),
                ))
                .child(row(
                    "e",
                    g.say("音乐", "Music"),
                    g.say("下载失败", "Download failed"),
                    fixed("music", g.say("重试", "Retry"), Failed),
                ))
                .child(row(
                    "f",
                    g.say("相机", "Camera"),
                    g.say("不可用", "Not available"),
                    fixed("camera", get.clone(), Ready).enabled(false),
                )),
        )
        .into_any_element()
}

pub fn empty(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let page = page(g, c, window, cx);
    if g.on.contains("found") {
        return page
            .child(FlymeSection::new(g.say("录音", "Recordings")))
            .child(
                FlymeGroup::new()
                    .child(FlymeAction::new("one", g.say("录音 1", "Recording 1")).summary("00:42"))
                    .child(
                        FlymeCommand::new("delete", g.say("全部删除", "Delete all")).on_click(on(
                            cx,
                            |g, _| {
                                g.on.remove("found");
                            },
                        )),
                    ),
            )
            .into_any_element();
    }
    page.child(
        FlymeEmpty::new("empty", g.say("还没有录音", "No recordings yet"))
            .summary(g.say(
                "录好的声音会显示在这里。",
                "What you record will show up here.",
            ))
            .action(
                g.say("添加示例", "Add a sample"),
                on(cx, |g, _| {
                    g.on.insert("found");
                }),
            )
            .h(px(560.0)),
    )
    .into_any_element()
}

pub fn page_dots(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let look = FlymeTheme::look(window, cx);
    let at = g.pick("dots");
    let words = if g.chinese {
        format!("第 {} 页", at + 1)
    } else {
        format!("Page {}", at + 1)
    };
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("换一页", "Turn the page")))
        .child(
            div()
                .mx(px(16.0))
                .h(px(200.0))
                .rounded(px(10.0))
                .bg(look.colors.card_surface)
                .flex()
                .items_center()
                .justify_center()
                .text_size(px(17.0))
                .text_color(look.colors.secondary_text)
                .child(words),
        )
        .child(
            div()
                .w_full()
                .flex()
                .justify_center()
                .child(FlymePageDots::new("dots", 4, at).p(px(16.0))),
        )
        .child(
            FlymeGroup::new()
                .child(
                    FlymeCommand::new("before", g.say("上一页", "Back"))
                        .enabled(at > 0)
                        .on_click(on(cx, |g, _| {
                            *g.picks.entry("dots").or_default() -= 1;
                        })),
                )
                .child(
                    FlymeCommand::new("after", g.say("下一页", "Forward"))
                        .enabled(at < 3)
                        .on_click(on(cx, |g, _| {
                            *g.picks.entry("dots").or_default() += 1;
                        })),
                ),
        )
        .into_any_element()
}

pub fn notice(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let (allowed, closed) = (g.on.contains("allowed"), g.on.contains("closed"));
    let mut page = page(g, c, window, cx);
    if !allowed {
        page = page.child(
            FlymeNotice::new("off", g.say("通知权限已关闭", "Notifications are off")).action(
                g.say("开启", "Turn on"),
                on(cx, |g, _| {
                    g.on.insert("allowed");
                }),
            ),
        );
    }
    page = page.child(
        FlymeNotice::new(
            "version",
            g.say("有新版本可以下载", "A new version is ready to download"),
        )
        .on_click(on(cx, |g, _| g.taps += 1)),
    );
    if !closed {
        page = page.child(
            FlymeNotice::new(
                "storage",
                g.say(
                    "存储空间不足，部分功能可能无法使用。",
                    "Storage is almost full. Some features may stop working.",
                ),
            )
            .warning()
            .on_close(on(cx, |g, _| {
                g.on.insert("closed");
            })),
        );
    }
    page.child(FlymeSection::new(g.say("状态", "State")))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeAction::new("opened", g.say("打开次数", "Opened"))
                        .summary(g.taps.to_string()),
                )
                .child(
                    FlymeCommand::new("all", g.say("全部显示", "Show all"))
                        .enabled(allowed || closed)
                        .on_click(on(cx, |g, _| {
                            g.on.remove("allowed");
                            g.on.remove("closed");
                        })),
                ),
        )
        .into_any_element()
}
