import { Link, useRouterState } from "@tanstack/react-router"
import { useEffect, useState } from "react"
import type { ReactNode } from "react"
import { PAGES, REPO } from "@/address"
import { Menu, SlideTabs } from "@/flyme"
import { Icon, Mark } from "@/flyme/icons"
import type { IconName } from "@/flyme/icons"
import { setLook, useLook } from "@/flyme/state"
import { otherLang, useLang, useSay } from "@/say"

type Path = (typeof PAGES)[number]
const icons: Record<Path, IconName> = { "/": "home", "/components": "parts", "/setup": "setup", "/download": "download" }

function useSections() {
  const say = useSay()
  const names: Record<Path, string> = {
    "/": say("首页", "Home"), "/components": say("组件", "Components"), "/setup": say("接入", "Setup"), "/download": say("下载", "Download"),
  }
  const path = useRouterState({ select: (state) => state.location.pathname })
  return { names, selected: PAGES.findIndex((one) => one === path) }
}

export function TitleBar() {
  const say = useSay()
  const lang = useLang()
  const look = useLook()
  const { names, selected } = useSections()
  const [top, setTop] = useState(true)
  useEffect(() => {
    const see = () => setTop(scrollY < 24)
    see()
    addEventListener("scroll", see, { passive: true })
    return () => removeEventListener("scroll", see)
  }, [])
  return (
    <header className="title-bar" data-on-picture={(selected === 0 && top) || undefined}>
      <div className="title-room">
        <Link to="/" className="brand"><Mark id="bar" /><span>FlymeX</span></Link>
        <SlideTabs label={say("页面", "Pages")} selected={selected} items={PAGES.map((to) => ({
          name: names[to],
          link: (props: { className: string; children: ReactNode; "aria-current"?: "page" }) => <Link to={to} activeProps={{}} {...props} />,
        }))} />
        <Menu label={say("更多选项", "More options")} items={[
          { text: look === "dark" ? say("切换到浅色", "Switch to light") : say("切换到深色", "Switch to dark"), onClick: () => setLook(look === "dark" ? "light" : "dark") },
          { text: lang === "zh" ? "English" : "简体中文", onClick: () => location.assign(otherLang(lang)) },
          { text: say("源代码", "Source code"), href: REPO },
          { text: say("反馈问题", "Report a problem"), href: `${REPO}/issues` },
        ]} />
      </div>
    </header>
  )
}

/** On a phone the pages are at the foot, as in an app. */
export function BottomBar() {
  const say = useSay()
  const { names, selected } = useSections()
  return (
    <nav className="bottom-bar" aria-label={say("页面", "Pages")}>
      {PAGES.map((to, i) => (
        <Link key={to} to={to} activeProps={{}} aria-current={i === selected ? "page" : undefined}><Icon name={icons[to]} /><span>{names[to]}</span></Link>
      ))}
    </nav>
  )
}

export function Foot() {
  const say = useSay()
  return (
    <footer className="foot">
      <p>{say("FlymeX 是个人开发的非官方项目，与魅族没有关联，也未获得魅族的授权或认可。Flyme 是魅族的商标。",
        "FlymeX is a personal, unofficial project. It is neither affiliated with Meizu nor authorized or endorsed by it. Flyme is a trademark of Meizu.")}</p>
      <p>
        <a href={REPO}>GitHub</a>
        <a href={`${REPO}/blob/main/LICENSE`}>{say("Apache-2.0 许可证", "Apache-2.0 license")}</a>
        <a href="https://hypergo.eggfine.com">HyperGO</a>
      </p>
    </footer>
  )
}
