use flymex_gpui::*;
use gpui_kit::{
    AnyElement, ClickEvent, Context, IntoElement, ParentElement, SharedString, Styled, Window, div,
    px,
};

use crate::{Gallery, Open, components::Component, on, page};

type Cx<'a> = Context<'a, Gallery>;

/// A row that opens something.
fn opens(
    id: &'static str,
    name: SharedString,
    summary: SharedString,
    open: Open,
    cx: &Cx,
) -> FlymeAction {
    FlymeAction::new(id, name)
        .summary(summary)
        .on_click(on(cx, move |g, _| g.open = Some(open)))
}

fn close(cx: &Cx) -> impl Fn(&ClickEvent, &mut Window, &mut gpui_kit::App) + 'static {
    on(cx, |g, _| g.open = None)
}

fn answers(cancel: FlymePanelButton, confirm: FlymePanelButton) -> impl IntoElement {
    div()
        .w_full()
        .flex_none()
        .px(px(24.0))
        .pt(px(38.0))
        .flex()
        .gap(px(12.0))
        .child(cancel.flex_1())
        .child(confirm.flex_1())
}

pub fn sheet(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let answer = g
        .last
        .clone()
        .unwrap_or_else(|| g.say("删除前再问一次", "Asks before deleting"));
    let (deleted, cancelled) = (g.say("选了删除", "Deleted"), g.say("选了取消", "Cancelled"));
    let ends = |word: SharedString, cx: &Cx| {
        on(cx, move |g: &mut Gallery, _: &ClickEvent| {
            g.last = Some(word.clone());
            g.open = None;
        })
    };
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("面板", "Panels")))
        .child(
            FlymeGroup::new()
                .child(opens(
                    "two",
                    g.say("两个按钮", "Two buttons"),
                    answer,
                    Open::Confirm,
                    cx,
                ))
                .child(opens(
                    "one",
                    g.say("一个按钮", "One button"),
                    g.say("只需要知道的事", "Something to know"),
                    Open::Notice,
                    cx,
                )),
        )
        .child(
            FlymeSheet::new("confirm", g.say("删除这个主题？", "Delete this theme?"))
                .show(g.is(Open::Confirm))
                .on_dismiss(close(cx))
                .child(div().px(px(24.0)).child(FlymeDialogText::new(g.say(
                    "删除后可以重新下载，已应用的设置不受影响。",
                    "You can download it again later. Settings in use stay as they are.",
                ))))
                .child(answers(
                    FlymePanelButton::new("cancel", g.say("取消", "Cancel"))
                        .on_click(ends(cancelled, cx)),
                    FlymePanelButton::new("delete", g.say("删除", "Delete"))
                        .primary()
                        .destructive()
                        .on_click(ends(deleted, cx)),
                )),
        )
        .child(
            FlymeSheet::new("notice", g.say("更新完成", "Update finished"))
                .show(g.is(Open::Notice))
                .gap(22.0)
                .on_dismiss(close(cx))
                .child(div().px(px(24.0)).child(FlymeDialogText::new(
                    g.say("重启手机后生效。", "It takes effect after a restart."),
                )))
                .child(
                    div().px(px(24.0)).pt(px(38.0)).child(
                        FlymePanelButton::new("fine", g.say("知道了", "Got it"))
                            .primary()
                            .w_full()
                            .on_click(close(cx)),
                    ),
                ),
        )
        .into_any_element()
}

pub fn input(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let shown = g
        .phone
        .clone()
        .unwrap_or_else(|| g.say("我的手机", "My phone"));
    let first = shown.clone();
    let open = cx.listener(move |g, _: &ClickEvent, window, cx| {
        g.open = Some(Open::Input);
        let first = first.clone();
        g.name
            .update(cx, |name, cx| name.set_value(first, window, cx));
        cx.notify();
    });
    let blank = g.name.read(cx).value().trim().is_empty();
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("输入", "Input")))
        .child(
            FlymeGroup::new().child(
                FlymeAction::new("name", g.say("手机名称", "Phone name"))
                    .summary(shown)
                    .on_click(open),
            ),
        )
        .child(
            FlymeSheet::new("sheet", g.say("手机名称", "Phone name"))
                .show(g.is(Open::Input))
                .gap(38.0)
                .on_dismiss(close(cx))
                .child(
                    div().px(px(24.0)).child(
                        FlymePanelInput::new(&g.name)
                            .label(g.say("名称", "Name"))
                            .error(blank.then(|| g.say("名称不能为空", "Enter a name"))),
                    ),
                )
                .child(answers(
                    FlymePanelButton::new("cancel", g.say("取消", "Cancel")).on_click(close(cx)),
                    FlymePanelButton::new("ok", g.say("确定", "OK"))
                        .primary()
                        .enabled(!blank)
                        .on_click(cx.listener(|g, _, _, cx| {
                            g.phone = Some(g.name.read(cx).value());
                            g.open = None;
                            cx.notify();
                        })),
                )),
        )
        .into_any_element()
}

pub fn actions(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let item = |zh, en, cx: &Cx| {
        let name = g.say(zh, en);
        let told = name.clone();
        FlymeMenuItem::new(name, on(cx, move |g, _| g.last = Some(told.clone())))
    };
    let items = [
        item("设为桌面", "Use on the home screen", cx),
        item("设为锁屏", "Use on the lock screen", cx),
        item("分享", "Share", cx),
        item("删除", "Delete", cx).destructive(),
    ];
    let name = g.say("壁纸", "Wallpaper");
    let last = g
        .last
        .clone()
        .unwrap_or_else(|| g.say("还没有选过", "Nothing chosen yet"));
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("操作", "Actions")))
        .child(FlymeGroup::new().child(opens("wallpaper", name.clone(), last, Open::Actions, cx)))
        .child(
            FlymeActionSheet::new("sheet", name, items)
                .show(g.is(Open::Actions))
                .on_dismiss(close(cx)),
        )
        .into_any_element()
}

pub fn order(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let name = |key: &SharedString| match key.as_ref() {
        "wifi" => "Wi-Fi".into(),
        "bluetooth" => g.say("蓝牙", "Bluetooth"),
        "torch" => g.say("手电筒", "Flashlight"),
        _ => g.say("飞行模式", "Airplane mode"),
    };
    let title = g.say("快捷开关顺序", "Order of the switches");
    let names: Vec<_> = g.order.iter().map(name).collect();
    let words = names.join(if g.chinese { "、" } else { ", " });
    let items: Vec<(SharedString, SharedString)> = g.order.iter().cloned().zip(names).collect();
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("顺序", "Order")))
        .child(FlymeGroup::new().child(opens(
            "order",
            title.clone(),
            words.into(),
            Open::Order,
            cx,
        )))
        .child(
            FlymeOrderSheet::new("sheet", title, items)
                .show(g.is(Open::Order))
                .on_dismiss(close(cx))
                .on_confirm(on(cx, |g, order: &Vec<SharedString>| {
                    g.order = order.clone();
                    g.open = None;
                })),
        )
        .into_any_element()
}

pub fn time(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let (hour, minute) = g.time;
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("闹钟", "Alarm")))
        .child(FlymeGroup::new().child(opens(
            "time",
            g.say("时间", "Time"),
            format!("{hour:02}:{minute:02}").into(),
            Open::Time,
            cx,
        )))
        .child(
            FlymeTimeSheet::new("sheet", g.say("闹钟", "Alarm"), hour, minute)
                .show(g.is(Open::Time))
                .on_dismiss(close(cx))
                .on_confirm(on(cx, |g, time| {
                    g.time = *time;
                    g.open = None;
                })),
        )
        .into_any_element()
}

const MONTHS: [&str; 12] = [
    "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
];

fn write(date: &FlymeDate, chinese: bool) -> SharedString {
    let (year, month, day) = (date.year(), date.month(), date.day());
    if chinese {
        format!("{year}年{month}月{day}日").into()
    } else {
        format!("{} {day}, {year}", MONTHS[month as usize - 1]).into()
    }
}

pub fn date(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let chinese = g.chinese;
    let (birthday, pickup) = (g.say("生日", "Birthday"), g.say("取件日期", "Pickup date"));
    page(g, c, window, cx)
        .child(FlymeSection::new(
            g.say("日期在标题里", "With the date in the title"),
        ))
        .child(FlymeGroup::new().child(opens(
            "birthday",
            birthday.clone(),
            write(&g.birthday, chinese),
            Open::Birthday,
            cx,
        )))
        .child(FlymeSection::new(g.say("限定范围", "Within limits")))
        .child(FlymeGroup::new().child(opens(
            "pickup",
            pickup.clone(),
            write(&g.pickup, chinese),
            Open::Pickup,
            cx,
        )))
        .child(crate::note(
            g.say(
                "可选 2026年3月10日 到 2027年2月20日。",
                "From Mar 10, 2026 to Feb 20, 2027.",
            ),
            window,
            cx,
        ))
        .child(
            FlymeDateSheet::new("birthday-sheet", birthday, g.birthday)
                .show(g.is(Open::Birthday))
                .shown(move |date| write(date, chinese))
                .on_dismiss(close(cx))
                .on_confirm(on(cx, |g, date| {
                    g.birthday = *date;
                    g.open = None;
                })),
        )
        .child(
            FlymeDateSheet::new("pickup-sheet", pickup, g.pickup)
                .between(crate::day(2026, 3, 10), crate::day(2027, 2, 20))
                .show(g.is(Open::Pickup))
                .on_dismiss(close(cx))
                .on_confirm(on(cx, |g, date| {
                    g.pickup = *date;
                    g.open = None;
                })),
        )
        .into_any_element()
}

/// Shows the busy panel for three seconds.
fn busy(open: Open, cx: &Cx) -> impl Fn(&ClickEvent, &mut Window, &mut gpui_kit::App) + use<> {
    let gallery = cx.weak_entity();
    move |_, _, cx| {
        let show = |g: &mut Gallery, cx: &mut Cx| {
            g.open = Some(open);
            cx.notify();
            cx.spawn(async move |this, cx| {
                cx.background_executor()
                    .timer(std::time::Duration::from_secs(3))
                    .await;
                this.update(cx, |g, cx| {
                    if g.open == Some(open) {
                        g.open = None;
                    }
                    cx.notify();
                })
                .ok();
            })
            .detach();
        };
        gallery.update(cx, show).ok();
    }
}

pub fn loading_sheet(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    page(g, c, window, cx)
        .child(FlymeSection::new(
            g.say("三秒后自动关闭", "Closes after three seconds"),
        ))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeAction::new("sync", g.say("同步", "Sync")).on_click(busy(Open::Busy, cx)),
                )
                .child(
                    FlymeAction::new("silent", g.say("不带文字", "Without words"))
                        .on_click(busy(Open::BusySilent, cx)),
                ),
        )
        .child(
            FlymeLoadingSheet::new("busy")
                .show(g.is(Open::Busy))
                .text(g.say("正在同步…", "Syncing…"))
                .on_dismiss(close(cx)),
        )
        .child(
            FlymeLoadingSheet::new("busy-silent")
                .show(g.is(Open::BusySilent))
                .text("")
                .on_dismiss(close(cx)),
        )
        .into_any_element()
}
