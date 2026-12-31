package com.eggfine.flymex.example

import androidx.compose.runtime.Composable

enum class Kind(val zh: String, val en: String) {
    PAGE("页面", "Pages"), LIST("列表", "Lists"), PANEL("面板", "Panels"), WINDOW("窗口", "Windows"), COLOR("颜色和图标", "Colors and icons")
}

/** One line of the list. [api] names what it shows, as in the code, and [page] is where it can be tried. */
class Component(
    val kind: Kind, val zh: String, val en: String, val api: String, val aboutZh: String, val aboutEn: String,
    val page: @Composable (Component, back: () -> Unit) -> Unit
)

/** Everything that both platforms have. A new component gets its place here together with its code, see ComponentsTest. */
val Components: List<Component> = listOf(
    Component(Kind.PAGE, "页面和标题栏菜单", "Page and title menu", "FlymeScaffold, FlymeMenu",
        "带标题栏的整页。右上角的三个点打开菜单，内容会延伸到底部栏后面。",
        "A whole page with a title bar. The three dots open a menu, and the content runs on behind the bottom bar.", ::ScaffoldPage),
    Component(Kind.PAGE, "标签页", "Tabs", "FlymeTabs",
        "两个或更多并列的分类，一次显示一个。", "Two or more sections side by side, one of them shown at a time.", ::TabsPage),
    Component(Kind.PAGE, "底部按钮", "Bottom button", "FlymeFootButton",
        "页面的主要操作，按下时会略微缩小。", "The main action of a page. It shrinks a little while it is pressed.", ::FootButtonPage),
    Component(Kind.PAGE, "提示条", "Messages", "rememberFlymeToast",
        "短暂显示一句话。表示完成的提示在屏幕中间，带一个对勾。",
        "Shows a few words for a moment. One that says something is done appears in the middle, with a tick.", ::ToastPage),
    Component(Kind.PAGE, "加载提示", "Loading", "FlymeLoading",
        "内容还没准备好时显示。", "Shown while the content is not there yet.", ::LoadingPage),
    Component(Kind.PAGE, "进度条", "Progress bar", "FlymeProgressBar",
        "一条细线，显示完成了多少。不知道进度时，会从头到尾反复填充。",
        "A thin line that shows how much is done. While that is not known, it fills up again and again.", ::ProgressBarPage),
    Component(Kind.PAGE, "环形进度", "Progress ring", "FlymeProgressRing",
        "从顶部开始顺时针填充，中间可以放百分比或图标。",
        "Fills clockwise from the top, with room for a percentage or an icon in the middle.", ::ProgressRingPage),
    Component(Kind.PAGE, "下载按钮", "Progress button", "FlymeProgressButton",
        "小按钮在下载时缩成圆环，宽按钮从一端开始填充。",
        "The small one shrinks to a ring while something downloads. The wide one fills from its start.", ::ProgressButtonPage),
    Component(Kind.PAGE, "空状态", "Empty state", "FlymeEmpty",
        "页面没有内容时显示，可以带说明和按钮。",
        "Shown when a page has no content. It can have a summary and a button.", ::EmptyPage),
    Component(Kind.PAGE, "页码圆点", "Page dots", "FlymePageDots",
        "左右滑动的几页里，显示现在是第几页。", "Show which one of several pages side by side is open.", ::PageDotsPage),
    Component(Kind.PAGE, "页内通知", "Notice", "FlymeNotice",
        "放在页面顶部的一条说明，可以带操作和关闭按钮。",
        "A message at the top of a page. It can have an action and a button to close it.", ::NoticePage),
    Component(Kind.PAGE, "按钮", "Buttons", "FlymeButton",
        "四种样式，大小两种。按下时会略微缩小。", "Four looks in two sizes. They shrink a little while they are pressed.", ::ButtonPage),
    Component(Kind.PAGE, "数字密码", "Number codes", "FlymeCodeInput",
        "每输入一位就填满一个圆点。可以用自带的数字键盘，也可以用系统键盘。",
        "Each digit fills a disc. It comes with its own number pad, or uses the keyboard of the system.", ::CodePage),

    Component(Kind.LIST, "卡片和分组标题", "Cards and headers", "FlymeGroup, FlymeSection",
        "相关的几行放进一张圆角卡片，标题写在卡片上方。", "Rows that belong together share a rounded card, with a header above it.", ::GroupPage),
    Component(Kind.LIST, "开关", "Switches", "FlymeToggle",
        "点整行或拖动开关都可以切换。", "A touch anywhere on the row switches it, and so does dragging the switch.", ::TogglePage),
    Component(Kind.LIST, "列表行", "Rows", "FlymeAction, FlymeCommand, FlymeArrow",
        "进入下一页、显示一个值，或直接执行一个操作。", "Lead to another page, show a value or do something right away.", ::RowsPage),
    Component(Kind.LIST, "单选", "Single choice", "FlymeChoice, FlymeChoiceSheet",
        "点一下，从底部面板里选一个。当前的值显示在标题下面。", "A touch opens a panel with the options. The current one is shown below the title.", ::ChoicePage),
    Component(Kind.LIST, "滑块", "Sliders", "FlymeSeekBar",
        "拖动调整数值，可以带重置按钮。", "Drag to change a value. It can have a button to reset it.", ::SeekBarPage),
    Component(Kind.LIST, "勾选标记", "Check marks", "FlymeCheck",
        "放在可以多选的行尾。", "At the end of rows of which several can be chosen.", ::CheckPage),
    Component(Kind.LIST, "角标", "Badges", "FlymeBadge, FlymeBadgeBox",
        "红点、数字或很短的文字，放在行尾或图标的角上。",
        "A dot, a number or a very short word, at the end of a row or on the corner of an icon.", ::BadgePage),
    Component(Kind.LIST, "单选标记", "Radio marks", "FlymeRadio, FlymeRadioRow",
        "几行里只能选一行，选中的一行带一个对勾。", "Only one row of several can be chosen. It gets a tick.", ::RadioPage),
    Component(Kind.LIST, "分档滑块", "Sliders with stops", "FlymeStepBar",
        "只能停在固定的几档上，每过一档都会振动一下。", "Rests only at a few fixed stops, each of which can be felt.", ::StepBarPage),
    Component(Kind.LIST, "评分", "Ratings", "FlymeRating",
        "点一下或左右滑动打分，也可以只显示分数。", "Touch or slide to give stars. It can also just show them.", ::RatingPage),
    Component(Kind.LIST, "星期选择", "Weekdays", "FlymeWeekdays",
        "闹钟在哪几天重复。手指滑过可以连续选几天。", "The days on which an alarm repeats. Slide along to switch several of them.", ::WeekdaysPage),
    Component(Kind.LIST, "标签", "Chips", "FlymeChips",
        "放不下时自动换行，可以选一个或多个。", "Short names that wrap. One or several can be chosen.", ::ChipsPage),

    Component(Kind.PANEL, "对话面板", "Dialogs", "FlymeSheet, FlymeDialogText, FlymePanelButton, FlymeFootAction",
        "从屏幕底部升起，内容由你决定。", "Rises from the bottom of the screen, with whatever content you like.", ::SheetPage),
    Component(Kind.PANEL, "输入面板", "Text input", "FlymePanelInput",
        "输入框下面可以显示错误提示。", "A text field that can show an error below.", ::InputPage),
    Component(Kind.PANEL, "操作列表", "Actions", "FlymeActionSheet",
        "列出对一个对象能做的事，危险的操作显示为红色。", "The actions for one item. Dangerous ones are red.", ::ActionsPage),
    Component(Kind.PANEL, "排序面板", "Reordering", "FlymeOrderSheet",
        "按住右边的手柄拖动，调整顺序。", "Drag the handles on the right to change the order.", ::OrderPage),
    Component(Kind.PANEL, "时间面板", "Time", "FlymeTimeSheet",
        "两个可以循环滚动的拨轮，24 小时制。", "Two endlessly scrolling wheels, in 24-hour format.", ::TimePage),
    Component(Kind.PANEL, "加载面板", "Busy panel", "FlymeLoadingSheet",
        "应用正在处理时挡住页面，点旁边不会关闭。",
        "Covers the page while the app is busy. A touch beside it does not close it.", ::LoadingSheetPage),

    Component(Kind.WINDOW, "选择窗口", "Pickers", "FlymePickerWindow, FlymePicker, FlymePickerBar, FlymeSearchField",
        "可以搜索的长列表，按首字母分组，中文按拼音。单选和多选都可以。",
        "A long list with a search field and an index by letters. Chinese names are sorted by pinyin. For one choice or several.", ::PickerPage),
    Component(Kind.WINDOW, "自己做的窗口", "Windows of your own", "FlymeWindow, FlymeScrim",
        "没有现成样式的窗口，遮罩、动画和内容都由你决定。", "A window without a look of its own. You decide on the shade, the motion and the content.", ::WindowPage),
    Component(Kind.WINDOW, "气泡提示", "Tips", "FlymeTip",
        "带箭头的气泡，指着页面上的一个地方作说明。",
        "A bubble with an arrow that points at something on the page and explains it.", ::TipPage),

    Component(Kind.COLOR, "选颜色", "Color picker", "FlymeColorItem, FlymeColorWindow, FlymeColorBar",
        "常用颜色直接点，最后一个圆打开色轮。", "Common colors are one touch away. The last circle opens a color wheel.", ::ColorPage),
    Component(Kind.COLOR, "主题颜色", "Theme colors", "FlymeTheme, FlymeColors, FlymeTones",
        "浅色和深色各一套，不随壁纸变化。", "One set for light and one for dark. They do not follow the wallpaper.", ::ThemePage)
)
