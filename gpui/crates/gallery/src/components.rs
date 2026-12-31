//! What the list shows. A new component gets its place here together with its code, see the test at the end.

use gpui_kit::{AnyElement, Context, Window};

use crate::{Gallery, lists, pages, panels, status, windows};

#[derive(Clone, Copy, Debug, PartialEq, Eq)]
pub enum Kind {
    Page,
    List,
    Panel,
    Window,
    Color,
}

impl Kind {
    pub const ALL: [Self; 5] = [
        Self::Page,
        Self::List,
        Self::Panel,
        Self::Window,
        Self::Color,
    ];

    pub fn name(self) -> (&'static str, &'static str) {
        match self {
            Self::Page => ("页面", "Pages"),
            Self::List => ("列表", "Lists"),
            Self::Panel => ("面板", "Panels"),
            Self::Window => ("窗口", "Windows"),
            Self::Color => ("颜色和图标", "Colors and icons"),
        }
    }
}

type Draw = fn(&mut Gallery, &'static Component, &mut Window, &mut Context<Gallery>) -> AnyElement;

/// One line of the list. `api` names what it shows, as in the code, and `page` is where it can be tried.
pub struct Component {
    pub kind: Kind,
    pub name: (&'static str, &'static str),
    pub api: &'static str,
    pub about: (&'static str, &'static str),
    pub page: Draw,
}

impl Component {
    /// The first name, which is also that of the picture of its page.
    pub fn key(&self) -> &'static str {
        self.api.split(',').next().unwrap_or(self.api)
    }
}

const fn one(
    kind: Kind,
    name: (&'static str, &'static str),
    api: &'static str,
    about: (&'static str, &'static str),
    page: Draw,
) -> Component {
    Component {
        kind,
        name,
        api,
        about,
        page,
    }
}

pub static COMPONENTS: &[Component] = &[
    one(
        Kind::Page,
        ("页面和标题栏菜单", "Page and title menu"),
        "FlymeScaffold, FlymeMenu, FlymeMenuItem",
        (
            "带标题栏的整页。右上角的三个点打开菜单，内容会延伸到底部栏后面。",
            "A whole page with a title bar. The three dots open a menu, and the content runs on behind the bottom bar.",
        ),
        pages::scaffold,
    ),
    one(
        Kind::Page,
        ("标签页", "Tabs"),
        "FlymeTabs",
        (
            "两个或更多并列的分类，一次显示一个。",
            "Two or more sections side by side, one of them shown at a time.",
        ),
        pages::tabs,
    ),
    one(
        Kind::Page,
        ("滑动标签", "Sliding tabs"),
        "FlymeSlideTabs",
        (
            "短线会滑到选中的标签下面。标签放不下时可以左右滚动。",
            "A short line slides below the chosen name. The names scroll when there are many.",
        ),
        pages::slide_tabs,
    ),
    one(
        Kind::Page,
        ("底部导航", "Bottom navigation"),
        "FlymeBottomBar, FlymeBottomItem",
        (
            "应用的几个主要页面，图标上可以带标记。",
            "The main sections of an app. An icon can carry a badge.",
        ),
        pages::bottom_bar,
    ),
    one(
        Kind::Page,
        ("按钮", "Buttons"),
        "FlymeButton, FlymeButtonLook",
        (
            "四种样式，大小两种。按下时会略微缩小。",
            "Four looks in two sizes. They shrink a little while they are pressed.",
        ),
        pages::buttons,
    ),
    one(
        Kind::Page,
        ("底部按钮", "Bottom button"),
        "FlymeFootButton",
        (
            "页面的主要操作，按下时会略微缩小。",
            "The main action of a page. It shrinks a little while it is pressed.",
        ),
        pages::foot_button,
    ),
    one(
        Kind::Page,
        ("提示条", "Messages"),
        "FlymeToast",
        (
            "短暂显示一句话。表示完成的提示在窗口中间，带一个对勾。",
            "Shows a few words for a moment. One that says something is done appears in the middle, with a tick.",
        ),
        pages::toast,
    ),
    one(
        Kind::Page,
        ("加载提示", "Loading"),
        "FlymeLoading",
        (
            "内容还没准备好时显示。",
            "Shown while the content is not there yet.",
        ),
        status::loading,
    ),
    one(
        Kind::Page,
        ("进度条", "Progress bar"),
        "FlymeProgressBar",
        (
            "一条细线，显示完成了多少。不知道进度时，会从头到尾反复填充。",
            "A thin line that shows how much is done. While that is not known, it fills up again and again.",
        ),
        status::progress_bar,
    ),
    one(
        Kind::Page,
        ("环形进度", "Progress ring"),
        "FlymeProgressRing",
        (
            "从顶部开始顺时针填充，中间可以放百分比或图标。",
            "Fills clockwise from the top, with room for a percentage or an icon in the middle.",
        ),
        status::progress_ring,
    ),
    one(
        Kind::Page,
        ("下载按钮", "Progress button"),
        "FlymeProgressButton, FlymeProgressState",
        (
            "小按钮在下载时缩成圆环，宽按钮从一端开始填充。",
            "The small one shrinks to a ring while something downloads. The wide one fills from its start.",
        ),
        status::progress_button,
    ),
    one(
        Kind::Page,
        ("空状态", "Empty state"),
        "FlymeEmpty",
        (
            "页面没有内容时显示，可以带说明和按钮。",
            "Shown when a page has no content. It can have a summary and a button.",
        ),
        status::empty,
    ),
    one(
        Kind::Page,
        ("页码圆点", "Page dots"),
        "FlymePageDots",
        (
            "并排的几页里，显示现在是第几页。",
            "Show which one of several pages side by side is open.",
        ),
        status::page_dots,
    ),
    one(
        Kind::Page,
        ("页内通知", "Notice"),
        "FlymeNotice",
        (
            "放在页面顶部的一条说明，可以带操作和关闭按钮。",
            "A message at the top of a page. It can have an action and a button to close it.",
        ),
        status::notice,
    ),
    one(
        Kind::Page,
        ("数字密码", "Number codes"),
        "FlymeCodeInput",
        (
            "每输入一位就填满一个圆点。可以用自带的数字键盘，也可以直接打字。",
            "Each digit fills a disc. It comes with its own number pad, and the keyboard works as well.",
        ),
        pages::code,
    ),
    one(
        Kind::List,
        ("卡片和分组标题", "Cards and headers"),
        "FlymeGroup, FlymeSection",
        (
            "相关的几行放进一张圆角卡片，标题写在卡片上方。",
            "Rows that belong together share a rounded card, with a header above it.",
        ),
        lists::group,
    ),
    one(
        Kind::List,
        ("开关", "Switches"),
        "FlymeToggle",
        (
            "点整行或拖动开关都可以切换。",
            "A click anywhere on the row switches it, and so does dragging the switch.",
        ),
        lists::toggle,
    ),
    one(
        Kind::List,
        ("列表行", "Rows"),
        "FlymeAction, FlymeCommand, FlymeArrow",
        (
            "进入下一页、显示一个值，或直接执行一个操作。",
            "Lead to another page, show a value or do something right away.",
        ),
        lists::rows,
    ),
    one(
        Kind::List,
        ("单选", "Single choice"),
        "FlymeChoice, FlymeChoiceSheet",
        (
            "点一下，从底部面板里选一个。当前的值显示在标题下面。",
            "A click opens a panel with the options. The current one is shown below the title.",
        ),
        lists::choice,
    ),
    one(
        Kind::List,
        ("单选标记", "Radio marks"),
        "FlymeRadio, FlymeRadioRow",
        (
            "几行里只能选一行，选中的一行带一个对勾。",
            "Only one row of several can be chosen. It gets a tick.",
        ),
        lists::radio,
    ),
    one(
        Kind::List,
        ("滑块", "Sliders"),
        "FlymeSeekBar",
        (
            "拖动或用方向键调整数值，可以带重置按钮。",
            "Drag or use the arrow keys to change a value. It can have a button to reset it.",
        ),
        lists::seek_bar,
    ),
    one(
        Kind::List,
        ("分档滑块", "Sliders with stops"),
        "FlymeStepBar",
        ("只能停在固定的几档上。", "Rests only at a few fixed stops."),
        lists::step_bar,
    ),
    one(
        Kind::List,
        ("勾选标记", "Check marks"),
        "FlymeCheck",
        (
            "放在可以多选的行尾。",
            "At the end of rows of which several can be chosen.",
        ),
        lists::check,
    ),
    one(
        Kind::List,
        ("星期选择", "Weekdays"),
        "FlymeWeekdays",
        (
            "闹钟在哪几天重复。按住滑过可以连续选几天。",
            "The days on which an alarm repeats. Drag along to switch several of them.",
        ),
        lists::weekdays,
    ),
    one(
        Kind::List,
        ("标签", "Chips"),
        "FlymeChips",
        (
            "放不下时自动换行，可以选一个或多个。",
            "Short names that wrap. One or several can be chosen.",
        ),
        lists::chips,
    ),
    one(
        Kind::List,
        ("评分", "Ratings"),
        "FlymeRating",
        (
            "点一下或左右拖动打分，也可以只显示分数。",
            "Click or drag to give stars. It can also just show them.",
        ),
        lists::rating,
    ),
    one(
        Kind::List,
        ("批量选择", "Selecting several"),
        "FlymeSelectBar, FlymeSelectActions, FlymeSelectAction",
        (
            "选择时标题栏显示已选的数量，底部是可以执行的操作。",
            "While choosing, the title counts and the foot shows what can be done.",
        ),
        lists::select,
    ),
    one(
        Kind::List,
        ("展开和收起", "Opening rows"),
        "FlymeFold, FlymeFoldText",
        (
            "点一下展开，再点一下收起。",
            "A click opens it, another one closes it.",
        ),
        lists::fold,
    ),
    one(
        Kind::List,
        ("角标", "Badges"),
        "FlymeBadge, FlymeBadgeBox",
        (
            "红点、数字或很短的文字，放在行尾或图标的角上。",
            "A dot, a number or a very short word, at the end of a row or on the corner of an icon.",
        ),
        lists::badge,
    ),
    one(
        Kind::Panel,
        ("对话面板", "Dialogs"),
        "FlymeSheet, FlymeDialogText, FlymePanelButton, FlymeFootAction",
        (
            "从窗口底部升起，内容由你决定。",
            "Rises from the bottom of the window, with whatever content you like.",
        ),
        panels::sheet,
    ),
    one(
        Kind::Panel,
        ("输入面板", "Text input"),
        "FlymePanelInput",
        (
            "输入框下面可以显示错误提示。",
            "A text field that can show an error below.",
        ),
        panels::input,
    ),
    one(
        Kind::Panel,
        ("操作列表", "Actions"),
        "FlymeActionSheet",
        (
            "列出对一个对象能做的事，危险的操作显示为红色。",
            "The actions for one item. Dangerous ones are red.",
        ),
        panels::actions,
    ),
    one(
        Kind::Panel,
        ("排序面板", "Reordering"),
        "FlymeOrderSheet",
        (
            "按住右边的手柄拖动，调整顺序。",
            "Drag the handles on the right to change the order.",
        ),
        panels::order,
    ),
    one(
        Kind::Panel,
        ("时间面板", "Time"),
        "FlymeTimeSheet",
        (
            "两个可以循环滚动的拨轮，24 小时制。",
            "Two endlessly scrolling wheels, in 24-hour format.",
        ),
        panels::time,
    ),
    one(
        Kind::Panel,
        ("日期面板", "Date"),
        "FlymeDateSheet, FlymeDate",
        (
            "年、月、日三个拨轮，天数随年月变化，可以限定范围。",
            "Wheels for year, month and day. The days follow the month, and the range can be limited.",
        ),
        panels::date,
    ),
    one(
        Kind::Panel,
        ("加载面板", "Busy panel"),
        "FlymeLoadingSheet",
        (
            "应用正在处理时挡住页面，点旁边不会关闭。",
            "Covers the page while the app is busy. A click beside it does not close it.",
        ),
        panels::loading_sheet,
    ),
    one(
        Kind::Window,
        ("选择窗口", "Pickers"),
        "FlymePicker, FlymePickerWindow, FlymePickerBar, FlymePickerItem, FlymeSearchField",
        (
            "可以搜索的长列表，按首字母分组，中文按拼音。单选和多选都可以。",
            "A long list with a search field and an index by letters. Chinese names are sorted by pinyin. For one choice or several.",
        ),
        windows::picker,
    ),
    one(
        Kind::Window,
        ("自己做的窗口", "Windows of your own"),
        "FlymeWindow, FlymeScrim",
        (
            "没有现成样式的窗口，遮罩、动画和内容都由你决定。",
            "A window without a look of its own. You decide on the shade, the motion and the content.",
        ),
        windows::window,
    ),
    one(
        Kind::Window,
        ("气泡提示", "Tips"),
        "FlymeTip",
        (
            "带箭头的气泡，指着页面上的一个地方作说明。",
            "A bubble with an arrow that points at something on the page and explains it.",
        ),
        windows::tip,
    ),
    one(
        Kind::Color,
        ("选颜色", "Color picker"),
        "FlymeColorItem, FlymeColorWindow, FlymeColorBar, FlymeHues",
        (
            "常用颜色直接点，最后一个圆打开色轮。",
            "Common colors are one click away. The last circle opens a color wheel.",
        ),
        windows::color,
    ),
    one(
        Kind::Color,
        ("主题颜色", "Theme colors"),
        "FlymeTheme, FlymeColors, FlymeTones, FlymeTexts, FlymeLook, FlymeMode",
        (
            "浅色和深色各一套，不随壁纸变化。",
            "One set for light and one for dark. They do not follow the wallpaper.",
        ),
        windows::theme,
    ),
    one(
        Kind::Color,
        ("图标形状和图形", "Icon shape and glyphs"),
        "FlymeIconShape, FlymeGlyph, FlymePen",
        (
            "桌面图标的圆角形状，以及用线条画图标的方法。",
            "The shape of icons on the desktop, and how to draw icons out of lines.",
        ),
        windows::shape,
    ),
];

#[cfg(test)]
mod tests {
    use super::*;

    /// Everything that the library makes public has its place in the list.
    #[test]
    fn every_component_has_a_page() {
        let lib = include_str!("../../flymex-gpui/src/lib.rs");
        let shown: Vec<_> = COMPONENTS.iter().flat_map(|c| c.api.split(", ")).collect();
        let public = lib
            .split("pub use ")
            .skip(1)
            .filter_map(|part| part.split(';').next())
            .flat_map(|part| part.split(|c: char| !c.is_alphanumeric()))
            .filter(|word| word.starts_with("Flyme"));
        let missing: Vec<_> = public.filter(|name| !shown.contains(name)).collect();
        assert!(missing.is_empty(), "without a page: {missing:?}");
    }

    #[test]
    fn no_component_is_listed_twice() {
        let mut keys: Vec<_> = COMPONENTS.iter().map(Component::key).collect();
        keys.sort();
        let all = keys.len();
        keys.dedup();
        assert_eq!(keys.len(), all);
    }
}
