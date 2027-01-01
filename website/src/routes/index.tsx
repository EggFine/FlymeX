import { Link, createFileRoute } from "@tanstack/react-router"
import { useCallback, useState } from "react"
import { Action, Answers, Choice, Command, Group, RowBody, Section, Sheet, SheetText, StepBar, Tabs, Tip, Toggle, buttonClass } from "@/flyme"
import { Icon } from "@/flyme/icons"
import { setLook, setSpeed, toast, useLook, useSpeed } from "@/flyme/state"
import library from "@/data/library.json"
import { ButtonDrawing, PanelDrawing, RowDrawing, SwitchDrawing } from "@/parts/drawing"
import { Phone } from "@/parts/phone"
import { Wallpaper } from "@/parts/wallpaper"
import { headOf, otherLang, useLang, useSay } from "@/say"

const count = library.components.length

export const Route = createFileRoute("/")({
  head: headOf("/", ["FlymeX，Flyme 风格的跨平台组件库", "FlymeX, components in the style of Flyme"], [
    `给 Compose、GPUI Kit 和 NSH 应用用的 Flyme 风格主题和 ${count} 个组件，支持 Android、iOS、iPadOS、macOS、Windows、Linux 和网页。`,
    `A theme and ${count} components in the style of Flyme for apps made with Compose, GPUI Kit and NSH, on Android, iOS, iPadOS, macOS, Windows, Linux and the web.`,
  ]),
  component: Home,
})

function Home() {
  return (
    <>
      <Hero />
      <Settings />
      <Sizes />
      <Pictures />
      <Platforms />
      <Frameworks />
    </>
  )
}

function Hero() {
  const say = useSay()
  const [tip, setTip] = useState<"waits" | "shows" | "done">("waits")
  const ready = useCallback(() => setTip((now) => (now === "waits" ? "shows" : now)), [])
  return (
    <section className="hero">
      <Wallpaper />
      <div className="hero-room page">
        <div className="hero-text">
          <h1>{say("Flyme 风格的界面", "The look of Flyme")}<br />{say("七个平台一套代码", "on seven platforms")}</h1>
          <p>{say(`FlymeX 是 Compose 组件库，另有 GPUI Kit 版和 NSH 版。${count} 个组件的尺寸、颜色和动画参数取自 Flyme 12.7 的系统设置。`,
            `FlymeX is a library for Compose, with versions for GPUI Kit and NSH. Its ${count} components take their sizes, colors and motion from the settings of Flyme 12.7.`)}</p>
          <div className="hero-buttons">
            <Link to="/download" className={`${buttonClass()} on-picture`}>{say("下载示例应用", "Get the example app")}</Link>
            <a href="/demo/" className={`${buttonClass("light")} on-picture`}>{say("在浏览器里打开", "Open it in the browser")}</a>
          </div>
        </div>
        <div className="hero-phone">
          <Tip show={tip === "shows"} close={say("关闭", "Close")} onDismiss={() => setTip("done")}
            text={say("示例应用正在这里运行，可以直接操作", "This is the example app itself. Try it")} />
          <Phone poster onReady={ready} />
        </div>
      </div>
    </section>
  )
}

function Settings() {
  const say = useSay()
  const lang = useLang()
  const look = useLook()
  const speed = useSpeed()
  const [asks, setAsks] = useState(false)
  return (
    <section className="page split">
      <div className="split-text">
        <h2>{say("用这个网站试试手感", "Try it on this site")}</h2>
        <p>{say("右边的设置管的就是这个网站。开关、面板、菜单和提示条在这里用网页重写了一遍，颜色和弹簧参数直接从组件库的源码生成。",
          "These settings are those of this site. Its switches, panels, menus and messages are written once more for the web, with colors and springs generated from the source of the library.")}</p>
      </div>
      <div>
        <Section as="h3">{say("外观", "Appearance")}</Section>
        <Group>
          <Toggle title={say("深色模式", "Dark mode")} summary={say("第一次打开时跟随系统", "Follows the system at first")} checked={look === "dark"} onChange={(on) => setLook(on ? "dark" : "light")} />
          <Choice title={say("语言", "Language")} options={["简体中文", "English"]} selected={lang === "zh" ? 0 : 1} cancel={say("取消", "Cancel")} onSelect={() => location.assign(otherLang(lang))} />
          <StepBar title={say("动画速度", "Animation speed")} labels={[say("慢", "Slow"), say("标准", "Normal"), say("快", "Fast")]} selected={speed} onSelect={setSpeed} />
        </Group>
        <Section as="h3">{say("反馈", "Feedback")}</Section>
        <Group>
          <Command title={say("显示一条提示", "Show a message")} onClick={() => toast(say("已经是最新版本", "This is the newest version"))} />
          <Command title={say("显示完成提示", "Show that something is done")} onClick={() => toast(say("已保存", "Saved"), true)} />
          <Command title={say("打开一个面板", "Open a panel")} onClick={() => setAsks(true)} />
        </Group>
      </div>
      <Sheet show={asks} title={say("恢复默认设置？", "Reset the settings?")} onDismiss={() => setAsks(false)}>
        <SheetText>{say("动画速度会回到标准。", "The animations run at their normal speed again.")}</SheetText>
        <Answers cancel={say("取消", "Cancel")} ok={say("确定", "OK")} onCancel={() => setAsks(false)}
          onOk={() => { setAsks(false); setSpeed(1); toast(say("已恢复", "Done"), true) }} />
      </Sheet>
    </section>
  )
}

function Sizes() {
  const say = useSay()
  const [at, setAt] = useState(0)
  const parts = [
    { name: say("开关", "Switch"), drawing: <SwitchDrawing />, facts: [
      [say("轨道", "Track"), "40 × 22 dp"], [say("圆点", "Thumb"), say("14 dp，行程 18 dp", "14 dp, moves by 18 dp")],
      [say("打开时的弹簧", "Spring when it turns on"), say("阻尼比 0.81，刚度 570", "Damping ratio 0.81, stiffness 570")],
      [say("关闭时的弹簧", "Spring when it turns off"), say("阻尼比 0.69，刚度 570", "Damping ratio 0.69, stiffness 570")],
    ] },
    { name: say("列表行", "Row"), drawing: <RowDrawing />, facts: [
      [say("标题", "Title"), say("17 sp，行高 22 sp", "17 sp on a line of 22 sp")], [say("说明", "Summary"), say("14 sp，行高 20 sp", "14 sp on a line of 20 sp")],
      [say("卡片", "Card"), say("圆角 10 dp，首行上方和末行下方各空 8 dp", "Radius 10 dp, 8 dp above the first and below the last row")],
      [say("按下", "Pressed"), say("200 毫秒淡入一层灰色，首行和末行铺到卡片边缘", "A grey tone fades in over 200 ms, and reaches the edge of the card on the first and last row")],
    ] },
    { name: say("按钮", "Button"), drawing: <ButtonDrawing />, facts: [
      [say("大按钮", "Large"), say("高 48 dp，文字 17 sp", "48 dp high, text of 17 sp")], [say("小按钮", "Small"), say("高 26 dp，文字 13 sp", "26 dp high, text of 13 sp")],
      [say("样式", "Looks"), say("填充、浅色、描边、删除", "Filled, light, outlined, delete")],
      [say("按下", "Pressed"), say("弹簧阻尼比 0.9，刚度 250", "A spring with a damping ratio of 0.9 and a stiffness of 250")],
    ] },
    { name: say("面板", "Panel"), drawing: <PanelDrawing />, facts: [
      [say("位置", "Place"), say("离屏幕两侧和底边各 18 dp", "18 dp from both sides and the foot of the screen")], [say("标题", "Title"), say("19 sp，居中，上方空 38 dp", "19 sp in the middle, 38 dp from the top")],
      [say("升起", "On its way in"), say("250 到 350 毫秒，越高越慢", "250 to 350 ms, tall ones take longer")],
      [say("收起", "On its way out"), say("200 到 300 毫秒", "200 to 300 ms")],
    ] },
  ]
  return (
    <section className="page sizes">
      <div className="sizes-head">
        <h2>{say("尺寸照 Flyme 12.7", "Sized like Flyme 12.7")}</h2>
        <Tabs label={say("组件", "Component")} names={parts.map((one) => one.name)} selected={at} onSelect={setAt} />
      </div>
      <div className="sizes-body">
        <div className="paper" role="tabpanel" aria-label={parts[at].name}>{parts[at].drawing}</div>
        <Group>{parts[at].facts.map(([title, summary]) => <Action key={title} title={title} summary={summary} />)}</Group>
      </div>
    </section>
  )
}

const pictures = import.meta.glob<string>("../../../docs/images/{pages,lists,panels,more}-*.webp", { eager: true, import: "default", query: "?url" })
const picture = (name: string) => pictures[`../../../docs/images/${name}.webp`]

function Pictures() {
  const say = useSay()
  const lang = useLang()
  const look = useLook()
  const [at, setAt] = useState(0)
  const groups = [
    ["pages", say("页面", "Pages"), say("打开的标题栏菜单，标签页，底部按钮，以及表示已保存的提示", "The open title menu, tabs, a bottom button, and a message that something is saved")],
    ["lists", say("列表", "Lists"), say("列表行，单选面板，滑块，以及带勾选标记的星期列表", "Rows, a choice, sliders, and a list of weekdays with check marks")],
    ["panels", say("面板", "Panels"), say("删除前的确认，输入手机名称，壁纸的操作列表，以及快捷开关的排序", "A question before something is deleted, a name to type, a list of actions, and an order to change")],
    ["more", say("窗口", "Windows"), say("时间拨轮，多选城市，选颜色，以及一个自己做的窗口", "Wheels for the time, several cities to pick, a color, and a window of your own")],
  ]
  const [name, , about] = groups[at]
  return (
    <section className="page pictures">
      <div className="pictures-head">
        <h2>{say(`${count} 个组件，浅色深色都有`, `${count} components, light and dark`)}</h2>
        <Link to="/components" className={buttonClass("light")}>{say("查看全部组件", "See all components")}</Link>
      </div>
      <Tabs label={say("分类", "Kind")} names={groups.map((one) => one[1])} selected={at} onSelect={setAt} />
      <div className="picture-room" tabIndex={0} role="group" aria-label={about}>
        <img src={picture(`${name}${lang === "en" ? "-en" : ""}-${look}`)} alt={about} width={2560} height={1400} loading="lazy" />
      </div>
    </section>
  )
}

function Platforms() {
  const say = useSay()
  const platforms = [
    ["Android", say("Android 8.0 以上", "Android 8.0 or later")],
    [say("iOS 和 iPadOS", "iOS and iPadOS"), say("编译需要 Mac 和 Xcode", "Needs a Mac with Xcode to build")],
    ["macOS", say("Apple 芯片用原生版，其他 Mac 用 JVM 版", "Native on Apple silicon, on the JVM elsewhere")],
    [say("Windows 和 Linux", "Windows and Linux"), "JVM 17"],
    [say("网页", "Web"), say("Wasm，旧浏览器自动改用 JavaScript", "Wasm, or JavaScript in older browsers")],
  ]
  return (
    <section className="page split">
      <div className="split-text">
        <h2>{say("支持的平台", "Platforms")}</h2>
        <p>{say("每个平台都有可以下载的示例应用，组件可以逐个操作。应用图标和拨轮的声音只有 Android 有。",
          "There is an example app for each of them, in which every component can be tried. App icons and the sound of the wheels are there on Android only.")}</p>
        <Link to="/download" className={buttonClass("light")}>{say("下载示例应用", "Get the example app")}</Link>
      </div>
      <Group>{platforms.map(([title, summary]) => <Action key={title} title={title} summary={summary} />)}</Group>
    </section>
  )
}

function Frameworks() {
  const say = useSay()
  return (
    <section className="page split">
      <div className="split-text">
        <h2>{say("选一个框架开始", "Pick your framework")}</h2>
        <p>{say("三个版本的组件名称、尺寸和颜色相同。项目还在开发，接口会变。",
          "Components have the same names, sizes and colors in all three. The project is still in development, and its API will change.")}</p>
      </div>
      <Group>
        <FrameworkRow title="Compose Multiplatform" summary={say("Kotlin，支持上面的全部平台", "Kotlin, on all of the platforms above")} to="compose" />
        <FrameworkRow title="GPUI Kit" summary={say("Rust，用于桌面应用", "Rust, for desktop apps")} to="gpui" />
        <FrameworkRow title="NSH" summary={say("TSX，用于手机、桌面和网页应用", "TSX, for apps on phones, desktops and the web")} to="nsh" />
      </Group>
    </section>
  )
}

function FrameworkRow({ title, summary, to }: { title: string; summary: string; to: "compose" | "gpui" | "nsh" }) {
  return <Link to="/setup" search={{ for: to }} className="row press"><RowBody title={title} summary={summary} end={<span className="strong"><Icon name="next" /></span>} /></Link>
}
