use std::time::Duration;

use flymex_gpui::*;
use gpui_kit::{
    AnyElement, Context, Hsla, InteractiveElement, IntoElement, ParentElement, SharedString,
    Styled, Window, base::Easing, canvas, div, px,
};

use crate::{Gallery, Open, components::Component, icons, on, page};

type Cx<'a> = Context<'a, Gallery>;

/// Known by the English name, which is also the order of the pinyin.
const CITIES: [(&str, &str); 25] = [
    ("北京", "Beijing"),
    ("Berlin", "Berlin"),
    ("沧州", "Cangzhou"),
    ("成都", "Chengdu"),
    ("大连", "Dalian"),
    ("福州", "Fuzhou"),
    ("广州", "Guangzhou"),
    ("杭州", "Hangzhou"),
    ("合肥", "Hefei"),
    ("济南", "Jinan"),
    ("昆明", "Kunming"),
    ("兰州", "Lanzhou"),
    ("南京", "Nanjing"),
    ("Paris", "Paris"),
    ("青岛", "Qingdao"),
    ("上海", "Shanghai"),
    ("深圳", "Shenzhen"),
    ("天津", "Tianjin"),
    ("Tokyo", "Tokyo"),
    ("武汉", "Wuhan"),
    ("西安", "Xi'an"),
    ("厦门", "Xiamen"),
    ("银川", "Yinchuan"),
    ("郑州", "Zhengzhou"),
    ("珠海", "Zhuhai"),
];

pub fn picker(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let chinese = g.chinese;
    let items = || -> Vec<_> {
        CITIES
            .iter()
            .map(|(zh, en)| FlymePickerItem::new(*en, if chinese { *zh } else { *en }))
            .collect()
    };
    let names = |keys: &[SharedString]| -> SharedString {
        let names: Vec<&str> = keys
            .iter()
            .filter_map(|key| CITIES.iter().find(|(_, en)| *en == key.as_ref()))
            .map(|(zh, en)| if chinese { *zh } else { *en })
            .collect();
        names.join(if chinese { "、" } else { ", " }).into()
    };
    let visited = if g.visited.is_empty() {
        g.say("还没有选", "None yet")
    } else {
        names(&g.visited)
    };
    let one = FlymePicker::new(
        "one",
        g.say("所在城市", "Your city"),
        items(),
        g.city.clone(),
    )
    .on_cancel(on(cx, |g, _| g.open = None))
    .on_confirm(on(cx, |g, keys: &Vec<SharedString>| {
        g.city = keys.clone();
        g.open = None;
    }));
    let several = FlymePicker::new(
        "several",
        g.say("去过的城市", "Cities visited"),
        items(),
        g.visited.clone(),
    )
    .multiple()
    .on_cancel(on(cx, |g, _| g.open = None))
    .on_confirm(on(cx, |g, keys: &Vec<SharedString>| {
        g.visited = keys.clone();
        g.open = None;
    }));
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("选择窗口", "Pickers")))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeAction::new("choose-one", g.say("选一个", "Choose one"))
                        .summary(names(&g.city))
                        .on_click(on(cx, |g, _| g.open = Some(Open::One))),
                )
                .child(
                    FlymeAction::new("choose-several", g.say("选多个", "Choose several"))
                        .summary(visited)
                        .on_click(on(cx, |g, _| g.open = Some(Open::Several))),
                ),
        )
        .child(
            FlymePickerWindow::new("one-window", g.say("所在城市", "Your city"))
                .show(g.is(Open::One))
                .on_dismiss(on(cx, |g, _| g.open = None))
                .content(|_, _| one),
        )
        .child(
            FlymePickerWindow::new("several-window", g.say("去过的城市", "Cities visited"))
                .show(g.is(Open::Several))
                .on_dismiss(on(cx, |g, _| g.open = None))
                .content(|_, _| several),
        )
        .into_any_element()
}

pub fn window(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let words = g.say(
        "圆角、动画和内容写在示例里，组件库只提供窗口和遮罩。",
        "The corners, the motion and the content come from this example. The library brings the window and the shade.",
    );
    let shut = g.say("关闭", "Close");
    let (beside, button) = (on(cx, |g, _| g.open = None), on(cx, |g, _| g.open = None));
    let own = FlymeWindow::new("own", g.say("窗口", "Windows"))
        .show(g.is(Open::Window))
        .enter(Duration::from_millis(250), Easing::EaseOut)
        .leave(Duration::from_millis(180), Easing::EaseOut)
        .on_dismiss(on(cx, |g, _| g.open = None))
        .content(move |amount, window, cx| {
            let look = FlymeTheme::look(window, cx);
            div()
                .size_full()
                .child(FlymeScrim::new(look.tones.dim, amount).on_dismiss(beside))
                .child(
                    div()
                        .absolute()
                        .inset_0()
                        .px(px(48.0))
                        .flex()
                        .items_center()
                        .justify_center()
                        .child(
                            div()
                                .occlude()
                                .relative()
                                .top(px(16.0 * (1.0 - amount)))
                                .max_w(px(320.0))
                                .opacity(amount)
                                .rounded(px(20.0))
                                .bg(look.tones.picker)
                                .p(px(24.0))
                                .flex()
                                .flex_col()
                                .gap(px(20.0))
                                .child(FlymeDialogText::new(words))
                                .child(
                                    FlymePanelButton::new("shut", shut)
                                        .primary()
                                        .w_full()
                                        .on_click(button),
                                ),
                        ),
                )
        });
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("窗口", "Windows")))
        .child(
            FlymeGroup::new().child(
                FlymeAction::new("open", g.say("在中间打开", "Open in the middle"))
                    .on_click(on(cx, |g, _| g.open = Some(Open::Window))),
            ),
        )
        .child(own)
        .into_any_element()
}

pub fn tip(g: &mut Gallery, c: &'static Component, window: &mut Window, cx: &mut Cx) -> AnyElement {
    let ink = FlymeTheme::look(window, cx).colors.primary_text;
    let texts = [
        g.say(
            "从这里下载，完成后会通知你。",
            "Download it here. You will be told when it is done.",
        ),
        g.say("这里", "Here"),
        g.say("气泡会留在窗口里", "The bubble stays in the window"),
    ];
    let spot = |i: usize, cx: &Cx| {
        let icon = if i == 0 {
            icons::download()
        } else {
            icons::mail()
        };
        div()
            .relative()
            .flex_none()
            .size(px(24.0))
            .child(icon.show(24.0, ink))
            .child(
                FlymeTip::new(("tip", i), texts[i].clone())
                    .show(g.is(Open::Tip(i)))
                    .on_dismiss(on(cx, move |g, _| {
                        if g.open == Some(Open::Tip(i)) {
                            g.open = None;
                        }
                    })),
            )
    };
    let opens = |i: usize, cx: &Cx| on(cx, move |g: &mut Gallery, _| g.open = Some(Open::Tip(i)));
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("提示", "Tips")))
        .child(
            FlymeGroup::new()
                .child(
                    FlymeAction::new("icon", g.say("指着图标", "Point at the icon"))
                        .trailing(spot(0, cx))
                        .on_click(opens(0, cx)),
                )
                .child(
                    FlymeAction::new("short", g.say("较短的文字", "A short one"))
                        .trailing(spot(1, cx))
                        .on_click(opens(1, cx)),
                )
                .child(
                    FlymeAction::new("left", g.say("指着左边", "Point to the other side"))
                        .trailing(div())
                        .on_click(opens(2, cx)),
                )
                .child(div().w_full().pl(px(16.0)).pb(px(16.0)).child(spot(2, cx))),
        )
        .into_any_element()
}

/// As the color window writes it: with the alpha only where there is one.
fn code(color: Hsla) -> String {
    let color: gpui_kit::Rgba = color.into();
    let [r, g, b, a] =
        [color.r, color.g, color.b, color.a].map(|part| (part * 255.0).round() as u8);
    if a == 255 {
        format!("#{r:02X}{g:02X}{b:02X}")
    } else {
        format!("#{a:02X}{r:02X}{g:02X}{b:02X}")
    }
}

pub fn color(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let name = g.say("强调色", "Accent color");
    page(g, c, window, cx)
        .child(FlymeSection::new(g.say("常用颜色", "Common colors")))
        .child(
            FlymeGroup::new().child(
                FlymeColorItem::new("accent", name.clone(), g.color)
                    .on_confirm(on(cx, |g, color| g.color = *color)),
            ),
        )
        .child(FlymeSection::new(g.say("色轮", "Color wheel")))
        .child(
            FlymeGroup::new().child(
                FlymeAction::new("wheel", g.say("直接打开色轮", "Open the wheel"))
                    .summary(code(g.color))
                    .trailing(div().flex_none().size(px(24.0)).rounded_full().bg(g.color))
                    .on_click(on(cx, |g, _| g.open = Some(Open::Color))),
            ),
        )
        .child(FlymeSection::new(g.say("颜色条", "Color bar")))
        .child(
            FlymeGroup::new().child(
                div().p(px(16.0)).child(
                    FlymeColorBar::new(
                        "hue",
                        g.say("色相", "Hue"),
                        g.sizes["hue"],
                        FlymeHues::colors(),
                    )
                    .on_change(on(cx, |g, hue| {
                        g.sizes.insert("hue", *hue);
                    })),
                ),
            ),
        )
        .child(
            FlymeColorWindow::new("window", name, g.color)
                .show(g.is(Open::Color))
                .on_dismiss(on(cx, |g, _| g.open = None))
                .on_confirm(on(cx, |g, color| g.color = *color)),
        )
        .into_any_element()
}

pub fn theme(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let look = FlymeTheme::look(window, cx);
    let line = look.colors.divider;
    let tone = |(name, color): (&'static str, Hsla)| {
        FlymeAction::new(name, name).summary(code(color)).trailing(
            div()
                .flex_none()
                .size(px(32.0))
                .rounded_full()
                .bg(color)
                .border_1()
                .border_color(line),
        )
    };
    page(g, c, window, cx)
        .child(FlymeSection::new("FlymeColors"))
        .child(FlymeGroup::new().children(look.colors.entries().into_iter().map(tone)))
        .child(FlymeSection::new("FlymeTones"))
        .child(FlymeGroup::new().children(look.tones.entries().into_iter().map(tone)))
        .into_any_element()
}

pub fn shape(
    g: &mut Gallery,
    c: &'static Component,
    window: &mut Window,
    cx: &mut Cx,
) -> AnyElement {
    let look = FlymeTheme::look(window, cx);
    let icon = |ground: u32, glyph: FlymeGlyph| {
        let ground: Hsla = gpui_kit::rgb(ground).into();
        div()
            .relative()
            .size(px(64.0))
            .flex()
            .items_center()
            .justify_center()
            .child(
                canvas(
                    |_, _, _| (),
                    move |bounds, _, window, _| {
                        if let Some(path) = FlymeIconShape::path(bounds) {
                            window.paint_path(path, ground);
                        }
                    },
                )
                .absolute()
                .inset_0(),
            )
            .child(glyph.show(32.0, gpui_kit::white()))
    };
    let glyphs = [
        icons::folder(),
        icons::photo(),
        icons::saved(),
        icons::person(),
        icons::share(),
        icons::rename(),
        icons::bin(),
        icons::download(),
        icons::mail(),
    ];
    let smile = FlymeGlyph::new()
        .ring(12.0, 12.0, 10.0, 8.0)
        .ring(8.5, 9.5, 1.3, 0.0)
        .ring(15.5, 9.5, 1.3, 0.0)
        .pen(2.0, |pen: FlymePen| {
            pen.to(7.5, 14.0)
                .curve((9.0, 17.5), (15.0, 17.5), (16.5, 14.0))
        });
    page(g, c, window, cx)
        .child(FlymeSection::new("FlymeIconShape"))
        .child(
            FlymeGroup::new().child(
                div()
                    .w_full()
                    .p(px(16.0))
                    .flex()
                    .justify_around()
                    .child(icon(0x1368FB, icons::mail()))
                    .child(icon(0x34B95A, icons::photo()))
                    .child(icon(0xFF833E, smile)),
            ),
        )
        .child(FlymeSection::new("FlymeGlyph"))
        .child(
            FlymeGroup::new().child(
                div()
                    .w_full()
                    .p(px(16.0))
                    .flex()
                    .flex_wrap()
                    .gap(px(20.0))
                    .children(glyphs.map(|glyph| glyph.show(24.0, look.colors.primary_text))),
            ),
        )
        .into_any_element()
}
