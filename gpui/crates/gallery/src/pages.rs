use flymex_gpui::*;
use gpui_kit::{
    AnyElement, Context, IntoElement, ParentElement, SharedString, Styled, Window, div, px,
};

use crate::{Gallery, components::Component, icons, on, page};

type Cx<'a> = Context<'a, Gallery>;

fn foot(button: impl IntoElement, window: &Window, cx: &Cx) -> impl IntoElement {
    let ground = FlymeTheme::look(window, cx).colors.page_background;
    div()
        .w_full()
        .px(px(52.0))
        .py(px(12.0))
        .bg(ground)
        .child(button)
}

pub fn scaffold(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let does = |zh, en, cx: &Cx| {
        let word = g.say(zh, en);
        let told = word.clone();
        FlymeMenuItem::new(word, on(cx, move |g, _| g.last = Some(told.clone())))
    };
    let actions = [
        does("分享", "Share", cx),
        does("复制", "Duplicate", cx),
        does("删除", "Delete", cx),
    ];
    let save = g.say("保存", "Save");
    let told = save.clone();
    let save = FlymeFootButton::new("save", save)
        .on_click(on(cx, move |g, _| g.last = Some(told.clone())));
    page(g, c, window, cx)
        .actions(actions)
        .bottom_bar(foot(save, window, cx))
        .child(FlymeSection::new(g.say("最近一次操作", "Last action")))
        .child(
            FlymeGroup::new().child(FlymeAction::new(
                "last",
                g.last
                    .clone()
                    .unwrap_or_else(|| g.say("还没有", "None yet")),
            )),
        )
        .child(FlymeSection::new(g.say("页面内容", "Content of the page")))
        .child(FlymeGroup::new().children((1..=12).map(|i| {
            let name = if g.chinese {
                format!("第 {i} 行")
            } else {
                format!("Row {i}")
            };
            FlymeAction::new(("row", i as usize), name)
        })))
        .into_any_element()
}

pub fn tabs(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let two = g.pick("two");
    let first = if two == 0 {
        FlymeGroup::new()
            .child(
                FlymeAction::new("calls", g.say("来电", "Calls")).summary(g.say("默认", "Default")),
            )
            .child(
                FlymeAction::new("notes", g.say("通知", "Notifications"))
                    .summary(g.say("水滴", "Drop")),
            )
    } else {
        FlymeGroup::new()
            .child(toggle(g, "calls", ("来电时振动", "Vibrate for calls"), cx))
            .child(toggle(g, "keys", ("触摸时振动", "Vibrate on touch"), cx))
    };
    let names = [g.say("铃声", "Sound"), g.say("振动", "Vibration")];
    page(g, c, window, cx)
        .child(
            FlymeTabs::new("two", names.clone(), two).on_select(on(cx, |g, i| {
                g.picks.insert("two", *i);
            })),
        )
        .child(FlymeSection::new(names[two].clone()))
        .child(first)
        .child(FlymeSection::new(g.say("三个标签", "Three tabs")))
        .child(
            FlymeTabs::new(
                "three",
                [
                    g.say("日", "Day"),
                    g.say("周", "Week"),
                    g.say("月", "Month"),
                ],
                g.pick("three"),
            )
            .on_select(on(cx, |g, i| {
                g.picks.insert("three", *i);
            })),
        )
        .into_any_element()
}

/// A switch that keeps its state under `key`.
pub fn toggle(
    g: &Gallery,
    key: &'static str,
    (zh, en): (&'static str, &'static str),
    cx: &Cx,
) -> FlymeToggle {
    FlymeToggle::new(key, g.say(zh, en))
        .checked(g.on.contains(key))
        .on_change(on(cx, move |g, on: &bool| {
            if *on {
                g.on.insert(key);
            } else {
                g.on.remove(key);
            }
        }))
}

pub fn slide_tabs(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let kinds = [
        g.say("闹钟", "Alarm"),
        g.say("时钟", "Clock"),
        g.say("计时", "Timer"),
    ];
    let topics = [
        g.say("推荐", "For you"),
        g.say("热点", "Top stories"),
        g.say("科技", "Technology"),
        g.say("数码", "Gadgets"),
        g.say("体育", "Sports"),
        g.say("财经", "Finance"),
        g.say("汽车", "Cars"),
        g.say("旅行", "Travel"),
        g.say("美食", "Food"),
        g.say("音乐", "Music"),
    ];
    let (few, many) = (g.pick("few"), g.pick("many"));
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("放得下", "All of them fit")))
        .child(
            FlymeSlideTabs::new("few", kinds.clone(), few).on_select(on(cx, |g, i| {
                g.picks.insert("few", *i);
            })),
        )
        .child(
            FlymeGroup::new()
                .mt(px(8.0))
                .child(FlymeAction::new("kind", kinds[few].clone())),
        )
        .child(FlymeSection::new(g.say("可以滚动", "They scroll")))
        .child(
            FlymeSlideTabs::new("many", topics.clone(), many).on_select(on(cx, |g, i| {
                g.picks.insert("many", *i);
            })),
        )
        .child(
            FlymeGroup::new().mt(px(8.0)).children(
                (1..=3).map(|i| {
                    FlymeAction::new(("topic", i as usize), format!("{} {i}", topics[many]))
                }),
            ),
        )
        .into_any_element()
}

pub fn bottom_bar(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let names = [
        g.say("文件", "Files"),
        g.say("相册", "Photos"),
        g.say("收藏", "Saved"),
        g.say("我的", "Me"),
    ];
    let at = g.pick("section");
    let name = names[at].clone();
    let [files, photos, saved, me] = names;
    let bar = FlymeBottomBar::new(
        "sections",
        [
            FlymeBottomItem::new(files, icons::folder()),
            FlymeBottomItem::new(photos, icons::photo()).badge(FlymeBadge::count(3)),
            FlymeBottomItem::new(saved, icons::saved()),
            FlymeBottomItem::new(me, icons::person()).badge(FlymeBadge::dot()),
        ],
        at,
    )
    .on_select(on(cx, |g, i| {
        g.picks.insert("section", *i);
    }));
    page(g, c, window, cx)
        .bottom_bar(bar)
        .child(FlymeSection::new(name.clone()))
        .child(FlymeGroup::new().children(
            (1..=12).map(|i| FlymeAction::new(("row", i as usize), format!("{name} {i}"))),
        ))
        .into_any_element()
}

pub fn buttons(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let looks = [
        (g.say("主要", "Filled"), FlymeButtonLook::Filled),
        (g.say("次要", "Light"), FlymeButtonLook::Light),
        (g.say("描边", "Outline"), FlymeButtonLook::Outline),
        (g.say("删除", "Delete"), FlymeButtonLook::Delete),
    ];
    let button = |i: usize, small: bool, enabled: bool| {
        let (name, look) = looks[i].clone();
        let id = SharedString::from(format!("button-{i}-{small}-{enabled}"));
        let button = FlymeButton::new(id, name)
            .look(look)
            .enabled(enabled)
            .on_click(on(cx, |g, _| g.taps += 1));
        if small { button.small() } else { button }
    };
    let large = |enabled: bool| {
        div()
            .w_full()
            .px(px(16.0))
            .py(px(8.0))
            .flex()
            .flex_col()
            .gap(px(16.0))
            .children([0, 2].map(|row| {
                div()
                    .flex()
                    .gap(px(20.0))
                    .children([row, row + 1].map(|i| button(i, false, enabled).flex_1()))
            }))
    };
    let small = |enabled: bool| {
        div()
            .w_full()
            .px(px(16.0))
            .py(px(8.0))
            .flex()
            .justify_center()
            .gap(px(12.0))
            .children((0..4).map(|i| button(i, true, enabled)))
    };
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("大按钮", "Large")))
        .child(large(true))
        .child(FlymeSection::new(g.say("小按钮", "Small")))
        .child(small(true))
        .child(FlymeSection::new(g.say("不可用", "Not available")))
        .child(large(false))
        .child(small(false))
        .child(FlymeSection::new(g.say("结果", "Result")))
        .child(
            FlymeGroup::new().child(
                FlymeAction::new("taps", g.say("点按次数", "Taps")).summary(g.taps.to_string()),
            ),
        )
        .into_any_element()
}

pub fn foot_button(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let start = FlymeFootButton::new("start", g.say("开始", "Start"))
        .enabled(g.on.contains("enabled"))
        .on_click(on(cx, |g, _| g.taps += 1));
    page(g, c, window, cx)
        .bottom_bar(foot(start, window, cx))
        .child(FlymeSection::new(g.say("状态", "State")))
        .child(
            FlymeGroup::new()
                .child(toggle(g, "enabled", ("可以点按", "Enabled"), cx))
                .child(
                    FlymeAction::new("taps", g.say("点按次数", "Taps")).summary(g.taps.to_string()),
                ),
        )
        .child(FlymeSection::new(g.say("放在页面里", "Within the page")))
        .child(
            div()
                .px(px(24.0))
                .flex()
                .flex_col()
                .gap(px(12.0))
                .child(
                    FlymeFootButton::new("go", g.say("继续", "Continue"))
                        .on_click(on(cx, |g, _| g.taps += 1)),
                )
                .child(
                    FlymeFootButton::new("off", g.say("不可用", "Not available")).enabled(false),
                ),
        )
        .into_any_element()
}

pub fn toast(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let copied = g.say("已复制到剪贴板", "Copied");
    let saved = g.say("已保存", "Saved");
    let long = g.say(
        "没有连接网络，稍后会自动重试。你也可以在设置里手动刷新。",
        "No network connection. It will retry automatically, or you can refresh in Settings.",
    );
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("在底部", "At the bottom")))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeAction::new("short", g.say("一句话", "A few words")).on_click(
                        move |_, window, cx| FlymeToast::show(copied.clone(), window, cx),
                    ),
                )
                .child(
                    FlymeAction::new("long", g.say("较长的说明", "A longer text"))
                        .on_click(move |_, window, cx| FlymeToast::show(long.clone(), window, cx)),
                ),
        )
        .child(FlymeSection::new(g.say("在中间", "In the middle")))
        .child(
            FlymeGroup::new().child(
                FlymeAction::new("done", g.say("完成", "Done"))
                    .on_click(move |_, window, cx| FlymeToast::done(saved.clone(), window, cx)),
            ),
        )
        .into_any_element()
}

pub fn code(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    const RIGHT: &str = "123456";
    let title = if g.done {
        g.say("密码正确", "That is the code")
    } else {
        g.say("输入 123456", "Enter 123456")
    };
    page(g, c, window, cx)
        .child(
            FlymeCodeInput::new("code", title, g.code.clone())
                .error(
                    g.wrong
                        .then(|| g.say("密码错误，请重试", "Wrong code, try again")),
                )
                .on_change(on(cx, |g, code: &SharedString| {
                    g.code = code.clone();
                    g.wrong = false;
                    g.done = false;
                }))
                .on_full(on(cx, |g, code: &SharedString| {
                    g.done = code == RIGHT;
                    g.wrong = !g.done;
                    if g.wrong {
                        g.code = "".into();
                    }
                }))
                .pt(px(20.0)),
        )
        .child(FlymeSection::new(
            g.say("只用键盘", "Only with the keyboard"),
        ))
        .child(
            FlymeCodeInput::new("pin", g.say("四位数字", "Four digits"), g.pin.clone())
                .length(4)
                .no_pad()
                .on_change(on(cx, |g, pin: &SharedString| g.pin = pin.clone())),
        )
        .child(FlymeSection::new(g.say("不可用", "Not available")))
        .child(
            FlymeCodeInput::new("later", g.say("请稍后再试", "Try again later"), "12")
                .length(4)
                .no_pad()
                .enabled(false),
        )
        .into_any_element()
}
