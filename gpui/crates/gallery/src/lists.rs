use std::collections::BTreeSet;

use flymex_gpui::*;
use gpui_kit::{
    AnyElement, Context, IntoElement, ParentElement, SharedString, Styled, Window, div, px,
};

use crate::{Gallery, Open, components::Component, icons, on, page, pages::toggle as switch_row};

type Cx<'a> = Context<'a, Gallery>;

fn section(g: &Gallery, zh: &'static str, en: &'static str) -> FlymeSection {
    FlymeSection::new(g.say(zh, en))
}

fn off(g: &Gallery) -> FlymeSection {
    section(g, "不可用", "Not available")
}

pub fn group(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let row = |id: &'static str, zh, en| FlymeAction::new(id, g.say(zh, en));
    page(g, c, window, cx)
        .child(section(g, "显示", "Display"))
        .child(
            FlymeGroup::new()
                .child(row("light", "亮度", "Brightness").summary(g.say("自动", "Automatic")))
                .child(row("font", "字体大小", "Font size").summary(g.say("标准", "Normal"))),
        )
        .child(section(g, "声音", "Sound"))
        .child(
            FlymeGroup::new()
                .child(row("ring", "铃声", "Ringtone").summary(g.say("默认", "Default")))
                .child(row("volume", "音量", "Volume").summary("70%")),
        )
        .child(section(g, "只有一行", "A single row"))
        .child(FlymeGroup::new().child(row("about", "关于手机", "About phone")))
        .into_any_element()
}

pub fn toggle(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    page(g, c, window, cx)
        .child(section(g, "只有标题", "Title only"))
        .child(
            FlymeGroup::new()
                .child(switch_row(g, "wifi", ("Wi-Fi", "Wi-Fi"), cx))
                .child(switch_row(g, "bluetooth", ("蓝牙", "Bluetooth"), cx)),
        )
        .child(section(g, "带说明", "With a summary"))
        .child(
            FlymeGroup::new()
                .child(
                    switch_row(g, "haptics", ("触感反馈", "Haptic feedback"), cx).summary(
                        g.say("打字和切换开关时振动", "Vibrate when typing and switching"),
                    ),
                )
                .child(
                    switch_row(g, "sleep", ("睡眠模式", "Sleep mode"), cx).summary(g.say(
                        "晚上 11 点到早上 7 点不响铃",
                        "No ringing from 11 pm to 7 am",
                    )),
                ),
        )
        .child(off(g))
        .child(
            FlymeGroup::new()
                .child(
                    switch_row(g, "saving", ("省电模式", "Power saving"), cx)
                        .summary(g.say("充电时不能打开", "Not while charging"))
                        .enabled(false),
                )
                .child(switch_row(g, "mobile", ("移动数据", "Mobile data"), cx).enabled(false)),
        )
        .into_any_element()
}

pub fn rows(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let accent = FlymeTheme::look(window, cx).colors.accent;
    page(g, c, window, cx)
        .child(section(g, "可以点按", "Can be clicked"))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeAction::new("taps", g.say("点按次数", "Taps"))
                        .summary(g.taps.to_string())
                        .on_click(on(cx, |g, _| g.taps += 1)),
                )
                .child(
                    FlymeAction::new("own", g.say("右边放自己的内容", "Content of your own"))
                        .trailing(
                            div()
                                .flex()
                                .items_center()
                                .text_size(px(14.0))
                                .text_color(accent)
                                .child(g.say("已登录", "Signed in"))
                                .child(FlymeArrow),
                        )
                        .on_click(on(cx, |g, _| g.taps += 1)),
                ),
        )
        .child(section(g, "只显示", "For reading only"))
        .child(
            FlymeGroup::new()
                .child(FlymeAction::new("model", g.say("型号", "Model")).summary("FlymeX")),
        )
        .child(section(g, "直接执行", "Does it right away"))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeCommand::new("zero", g.say("次数清零", "Reset the counter"))
                        .enabled(g.taps > 0)
                        .on_click(on(cx, |g, _| g.taps = 0)),
                )
                .child(
                    FlymeCommand::new("ten", g.say("增加十次", "Add ten"))
                        .summary(g.say("可以带一行说明", "It can have a summary"))
                        .on_click(on(cx, |g, _| g.taps += 10)),
                ),
        )
        .child(off(g))
        .child(
            FlymeGroup::new().child(
                FlymeAction::new("update", g.say("系统更新", "System update"))
                    .summary(g.say("没有连接网络", "No network"))
                    .enabled(false)
                    .on_click(|_, _, _| ()),
            ),
        )
        .into_any_element()
}

pub fn choice(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let speeds = [
        g.say("慢", "Slow"),
        g.say("标准", "Normal"),
        g.say("快", "Fast"),
    ];
    let times: [SharedString; 6] = [15, 30, 60, 120, 300, 600].map(|s| {
        let words = match (s < 60, g.chinese) {
            (true, true) => format!("{s} 秒"),
            (true, false) => format!("{s} seconds"),
            (false, true) => format!("{} 分钟", s / 60),
            (false, false) if s == 60 => "1 minute".into(),
            (false, false) => format!("{} minutes", s / 60),
        };
        words.into()
    });
    let rest = g.pick("rest");
    let set = |key: &'static str, cx: &Cx| {
        on(cx, move |g, i: &usize| {
            g.picks.insert(key, *i);
        })
    };
    page(g, c, window, cx)
        .child(section(g, "列表行自带面板", "A row with its panel"))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeChoice::new("speed", g.say("动画速度", "Animation speed"), speeds)
                        .selected(g.pick("speed"))
                        .on_select(set("speed", cx)),
                )
                .child(
                    FlymeChoice::new("rest", g.say("自动息屏", "Screen timeout"), times.clone())
                        .selected(rest)
                        .on_select(set("rest", cx)),
                )
                .child(
                    FlymeChoice::new(
                        "rate",
                        g.say("屏幕刷新率", "Refresh rate"),
                        ["60 Hz", "120 Hz"],
                    )
                    .enabled(false),
                ),
        )
        .child(section(g, "单独打开面板", "The panel alone"))
        .child(
            FlymeGroup::new().child(
                FlymeAction::new("alone", g.say("选择息屏时间", "Choose a timeout"))
                    .summary(times[rest].clone())
                    .on_click(on(cx, |g, _| g.open = Some(Open::Choice))),
            ),
        )
        .child(
            FlymeChoiceSheet::new("sheet", g.say("自动息屏", "Screen timeout"), times)
                .show(g.is(Open::Choice))
                .selected(rest)
                .on_dismiss(on(cx, |g, _| g.open = None))
                .on_select(set("rest", cx)),
        )
        .into_any_element()
}

pub fn radio(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let time = g.pick("charge");
    let row = |i: usize, title: SharedString, cx: &Cx| {
        FlymeRadioRow::new(("time", i), title)
            .selected(time == i)
            .on_select(on(cx, move |g, _| {
                g.picks.insert("charge", i);
            }))
    };
    let sounds = [
        g.say("清晨", "Morning"),
        g.say("水滴", "Drops"),
        g.say("静音", "Silent"),
    ];
    let sound = g.pick("sound");
    page(g, c, window, cx)
        .child(section(g, "标记在前面", "The mark in front"))
        .child(
            FlymeGroup::new()
                .choice("times")
                .child(row(0, g.say("从不", "Never"), cx))
                .child(
                    row(1, g.say("充电时", "While charging"), cx)
                        .summary(g.say("拔掉电源后恢复", "Ends when you unplug the phone")),
                )
                .child(
                    row(2, g.say("一直", "Always"), cx)
                        .summary(g.say("更费电", "Uses more battery")),
                ),
        )
        .child(section(g, "标记在行尾", "The mark at the end"))
        .child(
            FlymeGroup::new().children(sounds.into_iter().enumerate().map(|(i, name)| {
                FlymeAction::new(("sound", i), name)
                    .trailing(FlymeRadio::new(("sound-mark", i), i == sound))
                    .on_click(on(cx, move |g, _| {
                        g.picks.insert("sound", i);
                    }))
            })),
        )
        .child(off(g))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeRadioRow::new("on", g.say("已选中", "Chosen"))
                        .selected(true)
                        .enabled(false),
                )
                .child(FlymeRadioRow::new("off", g.say("未选中", "Not chosen")).enabled(false)),
        )
        .into_any_element()
}

pub fn seek_bar(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let (size, volume) = (g.sizes["icon"], g.sizes["volume"]);
    let set = |key: &'static str, cx: &Cx| {
        on(cx, move |g, to: &f32| {
            g.sizes.insert(key, *to);
        })
    };
    page(g, c, window, cx)
        .child(section(g, "带重置", "With a reset"))
        .child(
            FlymeGroup::new().child(
                FlymeSeekBar::new(
                    "icon",
                    g.say("图标大小", "Icon size"),
                    size,
                    50.0..=150.0,
                    format!("{}%", size.round()),
                )
                .on_change(set("icon", cx))
                .on_reset(on(cx, |g, _| {
                    g.sizes.insert("icon", 100.0);
                })),
            ),
        )
        .child(section(g, "媒体音量", "Media volume"))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeSeekBar::new(
                        "volume",
                        g.say("音量", "Volume"),
                        volume,
                        0.0..=100.0,
                        format!("{}%", volume.round()),
                    )
                    .on_change(set("volume", cx)),
                )
                .child(
                    FlymeSeekBar::new(
                        "off",
                        g.say("不可用", "Not available"),
                        40.0,
                        0.0..=100.0,
                        "40%",
                    )
                    .enabled(false),
                ),
        )
        .into_any_element()
}

pub fn step_bar(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let set = |key: &'static str, cx: &Cx| {
        on(cx, move |g, to: &usize| {
            g.picks.insert(key, *to);
        })
    };
    page(g, c, window, cx)
        .child(section(g, "带重置", "With a reset"))
        .child(
            FlymeGroup::new().child(
                FlymeStepBar::new("font", g.say("字体大小", "Font size"), g.pick("font"), 7)
                    .on_select(set("font", cx))
                    .on_reset(on(cx, |g, _| {
                        g.picks.insert("font", 1);
                    })),
            ),
        )
        .child(section(g, "带文字", "With labels"))
        .child(
            FlymeGroup::new().child(
                FlymeStepBar::new(
                    "memory",
                    g.say("内存扩展", "Extra memory"),
                    g.pick("memory"),
                    4,
                )
                .labels([
                    g.say("关闭", "Off"),
                    "4 GB".into(),
                    "8 GB".into(),
                    "16 GB".into(),
                ])
                .on_select(set("memory", cx)),
            ),
        )
        .child(off(g))
        .child(
            FlymeGroup::new().child(
                FlymeStepBar::new("display", g.say("显示大小", "Display size"), 1, 3)
                    .labels([
                        g.say("小", "Small"),
                        g.say("标准", "Normal"),
                        g.say("大", "Large"),
                    ])
                    .enabled(false),
            ),
        )
        .into_any_element()
}

fn day_names(g: &Gallery) -> [SharedString; 7] {
    [
        g.say("星期一", "Monday"),
        g.say("星期二", "Tuesday"),
        g.say("星期三", "Wednesday"),
        g.say("星期四", "Thursday"),
        g.say("星期五", "Friday"),
        g.say("星期六", "Saturday"),
        g.say("星期日", "Sunday"),
    ]
}

fn switch(set: &mut BTreeSet<usize>, i: usize) {
    if !set.remove(&i) {
        set.insert(i);
    }
}

pub fn check(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    page(g, c, window, cx)
        .child(section(g, "重复", "Repeat"))
        .child(
            FlymeGroup::new().children(day_names(g).into_iter().enumerate().map(|(i, day)| {
                FlymeAction::new(("day", i), day)
                    .trailing(
                        div()
                            .pr(px(4.0))
                            .child(FlymeCheck::new(("mark", i), g.days.contains(&i))),
                    )
                    .on_click(on(cx, move |g, _| switch(&mut g.days, i)))
            })),
        )
        .into_any_element()
}

pub fn weekdays(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let first = if g.on.contains("sunday") { 6 } else { 0 };
    let inside = |el: FlymeWeekdays| el.px(px(8.0)).py(px(16.0));
    page(g, c, window, cx)
        .child(section(g, "闹钟重复", "Repeat the alarm"))
        .child(
            FlymeGroup::new()
                .child(inside(
                    FlymeWeekdays::new("days", g.days.clone())
                        .first(first)
                        .on_change(on(cx, |g, days: &BTreeSet<usize>| g.days = days.clone())),
                ))
                .child(toggle_row(g, cx)),
        )
        .child(off(g))
        .child(FlymeGroup::new().child(inside(FlymeWeekdays::new("off", [5, 6]).enabled(false))))
        .into_any_element()
}

fn toggle_row(g: &Gallery, cx: &Cx) -> FlymeToggle {
    switch_row(g, "sunday", ("从星期日开始", "Start with Sunday"), cx)
}

pub fn chips(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let kinds = [
        g.say("全部", "All"),
        g.say("图片", "Pictures"),
        g.say("视频", "Videos"),
        g.say("文档", "Documents"),
    ];
    let names = [
        g.say("音乐", "Music"),
        g.say("旅行", "Travel"),
        g.say("摄影", "Photography"),
        g.say("美食", "Food"),
        g.say("读书", "Books"),
        g.say("户外运动", "Outdoors"),
        g.say("电影", "Films"),
        g.say("科技", "Technology"),
    ];
    page(g, c, window, cx)
        .child(section(g, "选一个", "Choose one"))
        .child(
            FlymeChips::one("sort", kinds, g.pick("sort")).on_select(on(cx, |g, i| {
                g.picks.insert("sort", *i);
            })),
        )
        .child(section(g, "选多个", "Choose several"))
        .child(
            FlymeChips::several("topics", names.clone(), g.topics.clone())
                .on_change(on(cx, |g, topics: &BTreeSet<usize>| {
                    g.topics = topics.clone()
                })),
        )
        .child(off(g))
        .child(FlymeChips::one("off", names.into_iter().take(3), 1).enabled(false))
        .into_any_element()
}

pub fn rating(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let stars = g.pick("stars");
    let middle = |el: FlymeRating| {
        div()
            .w_full()
            .py(px(20.0))
            .flex()
            .justify_center()
            .child(el)
    };
    let row = |id: &'static str, zh, en, stars| {
        FlymeAction::new(id, g.say(zh, en))
            .trailing(FlymeRating::new(SharedString::from(format!("{id}-stars")), stars).small())
    };
    page(g, c, window, cx)
        .child(section(g, "打分", "Give stars"))
        .child(
            FlymeGroup::new()
                .child(middle(FlymeRating::new("stars", stars as f32).on_change(
                    on(cx, |g, stars| {
                        g.picks.insert("stars", *stars);
                    }),
                )))
                .child(
                    FlymeAction::new("yours", g.say("你的评分", "Your rating"))
                        .summary(format!("{stars} / 5")),
                ),
        )
        .child(section(g, "只显示", "For reading only"))
        .child(
            FlymeGroup::new()
                .child(row("weather", "天气", "Weather", 4.5))
                .child(row("calendar", "日历", "Calendar", 5.0))
                .child(row("recorder", "录音机", "Recorder", 0.0)),
        )
        .child(off(g))
        .child(
            FlymeGroup::new().child(middle(
                FlymeRating::new("off", 4.0)
                    .enabled(false)
                    .on_change(|_, _, _| ()),
            )),
        )
        .into_any_element()
}

pub fn select(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let names = [
        g.say("旅行照片", "Travel photos"),
        g.say("会议记录", "Meeting notes"),
        g.say("合同", "Contract"),
        g.say("录音", "Recording"),
        g.say("歌单", "Playlist"),
    ];
    let choosing = g.chosen.is_some();
    let now = g.chosen.clone().unwrap_or_default();
    let rows: Vec<_> = g
        .files
        .iter()
        .map(|&i| {
            let row = FlymeAction::new(("file", i), names[i].clone());
            if !choosing {
                return row;
            }
            row.trailing(
                div()
                    .pr(px(4.0))
                    .child(FlymeCheck::new(("mark", i), now.contains(&i))),
            )
            .on_click(on(cx, move |g, _| {
                if let Some(chosen) = &mut g.chosen {
                    switch(chosen, i);
                }
            }))
        })
        .collect();
    let mut page = page(g, c, window, cx)
        .child(section(g, "文件", "Files"))
        .child(FlymeGroup::new().children(rows));
    if choosing {
        let done = |word: SharedString, drops: bool, cx: &Cx| {
            on(cx, move |g, _| {
                let chosen = g.chosen.take().unwrap_or_default();
                if drops {
                    g.files.retain(|file| !chosen.contains(file));
                }
                g.last = Some(format!("{word}: {}", chosen.len()).into());
            })
        };
        let (share, rename, delete) = (
            g.say("分享", "Share"),
            g.say("重命名", "Rename"),
            g.say("删除", "Delete"),
        );
        page = page
            .title_bar(
                FlymeSelectBar::new(
                    "select",
                    g.say("选择文件", "Select files"),
                    now.len(),
                    g.files.len(),
                )
                .on_cancel(on(cx, |g, _| g.chosen = None))
                .on_select_all(on(cx, |g, all: &bool| {
                    g.chosen = Some(if *all {
                        g.files.clone()
                    } else {
                        BTreeSet::new()
                    })
                })),
            )
            .bottom_bar(FlymeSelectActions::new(
                "actions",
                [
                    FlymeSelectAction::new(share.clone(), icons::share(), done(share, false, cx))
                        .enabled(!now.is_empty()),
                    FlymeSelectAction::new(
                        rename.clone(),
                        icons::rename(),
                        done(rename, false, cx),
                    )
                    .enabled(now.len() == 1),
                    FlymeSelectAction::new(delete.clone(), icons::bin(), done(delete, true, cx))
                        .enabled(!now.is_empty()),
                ],
            ));
    } else {
        let command = if g.files.is_empty() {
            FlymeCommand::new("again", g.say("恢复文件", "Bring the files back"))
                .on_click(on(cx, |g, _| g.files = (0..5).collect()))
        } else {
            FlymeCommand::new("choose", g.say("选择文件", "Select files"))
                .on_click(on(cx, |g, _| g.chosen = Some(BTreeSet::new())))
        };
        let command = match g.last.clone() {
            Some(last) => command.summary(last),
            None => command,
        };
        page = page.child(FlymeGroup::new().mt(px(12.0)).child(command));
    }
    page.into_any_element()
}

pub fn fold(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let set = |key: &'static str, cx: &Cx| {
        on(cx, move |g, open: &bool| {
            if *open {
                g.on.insert(key);
            } else {
                g.on.remove(key);
            }
        })
    };
    let toggle = |key, names, cx: &Cx| switch_row(g, key, names, cx);
    let long = g.say(
        "周六上午九点在公园南门集合，沿着湖边走到观景台，大约三公里，路面平整，带小朋友也没有问题。中午在草地上野餐，请自己准备食物和水。如果下雨，活动改到下周六，前一天晚上会在群里通知。下午两点左右结束，之后可以自由活动。",
        "We meet at the south gate of the park at nine on Saturday morning and walk along the lake to the lookout. That is about three kilometers on even ground, so children can come along. At noon there is a picnic on the grass. Please bring your own food and water. If it rains, we move to the next Saturday.",
    );
    page(g, c, window, cx)
        .child(section(g, "列表行", "Rows"))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeFold::new(
                        "phone",
                        g.say("本机日历", "Calendars on this phone"),
                        g.on.contains("phone"),
                    )
                    .summary(g.say("生日、节假日", "Birthdays, holidays"))
                    .on_change(set("phone", cx))
                    .child(toggle("birthdays", ("生日", "Birthdays"), cx))
                    .child(toggle("holidays", ("节假日", "Holidays"), cx)),
                )
                .child(
                    FlymeFold::new(
                        "work",
                        g.say("工作日历", "Work calendars"),
                        g.on.contains("work"),
                    )
                    .on_change(set("work", cx))
                    .child(toggle("meetings", ("会议", "Meetings"), cx)),
                ),
        )
        .child(section(g, "长文字", "A long text"))
        .child(
            FlymeGroup::new().child(
                div()
                    .px(px(16.0))
                    .py(px(8.0))
                    .child(FlymeFoldText::new("long", long).lines(3)),
            ),
        )
        .into_any_element()
}

pub fn badge(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let count = g.pick("count");
    let ink = FlymeTheme::look(window, cx).colors.primary_text;
    let line = |id: &'static str, zh, en, badge: FlymeBadge| {
        FlymeAction::new(id, g.say(zh, en))
            .trailing(
                div()
                    .flex()
                    .items_center()
                    .gap(px(8.0))
                    .child(badge)
                    .child(FlymeArrow),
            )
            .on_click(|_, _, _| ())
    };
    let icon = |badge: FlymeBadge| FlymeBadgeBox::new(badge).child(icons::mail().show(32.0, ink));
    page(g, c, window, cx)
        .child(section(g, "放在行尾", "At the end of a row"))
        .child(
            FlymeGroup::new()
                .child(line(
                    "update",
                    "系统更新",
                    "System update",
                    FlymeBadge::dot(),
                ))
                .child(line(
                    "messages",
                    "短信",
                    "Messages",
                    FlymeBadge::count(count),
                ))
                .child(line("mail", "邮件", "Mail", FlymeBadge::count(128)))
                .child(line(
                    "themes",
                    "主题",
                    "Themes",
                    FlymeBadge::text(g.say("新", "New")),
                )),
        )
        .child(section(g, "放在图标上", "On an icon"))
        .child(
            FlymeGroup::new()
                .child(
                    div()
                        .w_full()
                        .p(px(16.0))
                        .flex()
                        .justify_around()
                        .children([
                            icon(FlymeBadge::dot()),
                            icon(FlymeBadge::count(count)),
                            icon(FlymeBadge::count(128)),
                            icon(FlymeBadge::count(0)),
                        ]),
                )
                .child(
                    FlymeCommand::new("more", g.say("再来一条", "One more")).on_click(on(
                        cx,
                        |g, _| {
                            *g.picks.entry("count").or_default() += 1;
                        },
                    )),
                )
                .child(
                    FlymeCommand::new("read", g.say("全部看过", "All read"))
                        .summary(g.say("数字为 0 时不显示", "Zero shows no badge"))
                        .enabled(count > 0)
                        .on_click(on(cx, |g, _| {
                            g.picks.insert("count", 0);
                        })),
                ),
        )
        .into_any_element()
}
