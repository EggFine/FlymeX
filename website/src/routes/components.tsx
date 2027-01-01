import { createFileRoute, useRouter } from "@tanstack/react-router"
import { useEffect, useMemo, useRef, useState } from "react"
import { REPO } from "@/address"
import { copy } from "@/copy"
import { Action, Command, Group, RowBody, Search, Section } from "@/flyme"
import { Icon } from "@/flyme/icons"
import { useLook } from "@/flyme/state"
import library from "@/data/library.json"
import { Gallery, Phone, demoAt } from "@/parts/phone"
import { headOf, useLang, useLoaded, useSay } from "@/say"

const all = library.components
type Component = (typeof all)[number]

export const Route = createFileRoute("/components")({
  validateSearch: (search: Record<string, unknown>): { c?: string } =>
    (typeof search.c === "string" && all.some((one) => one.api[0] === search.c) ? { c: search.c } : {}),
  head: headOf("/components", ["组件，FlymeX", "Components, FlymeX"], [
    `FlymeX 的 ${all.length} 个组件，每个都可以在网页里直接操作。`, `The ${all.length} components of FlymeX. Each of them can be tried on this page.`,
  ]),
  component: Components,
})

function useWide() {
  const [wide, setWide] = useState(true)
  useEffect(() => {
    const room = matchMedia("(min-width: 900px)")
    const see = () => setWide(room.matches)
    see()
    room.addEventListener("change", see)
    return () => room.removeEventListener("change", see)
  }, [])
  return wide
}

function Components() {
  const say = useSay()
  const search = Route.useSearch()
  const loaded = useLoaded()
  const c = loaded ? search.c : undefined
  const go = Route.useNavigate()
  const wide = useWide()
  const router = useRouter()
  const [query, setQuery] = useState("")
  // Goes up with every choice, as the visitor may have left the page inside the phone in the meantime
  const [time, setTime] = useState(0)
  const back = () => {
    // The list is the entry before, unless the visitor came by a link to the component. The entry remembers it when the page is loaded again.
    if ((history.state as { fromList?: boolean } | null)?.fromList) router.history.back()
    else void go({ search: {}, replace: true, resetScroll: false })
  }
  const open = all.find((one) => one.api[0] === c)
  const shown = open ?? all.find((one) => one.api[0] === "FlymeToggle")!
  const list = useRef<HTMLDivElement>(null)
  useEffect(() => {
    // Whoever comes by a link to one component finds it in the list
    if (loaded && matchMedia("(min-width: 900px)").matches) list.current?.querySelector(".row[aria-current]")?.scrollIntoView({ block: "center" })
  }, [loaded])
  const found = useMemo(() => {
    const words = query.trim().toLowerCase()
    return all.filter((one) => [one.zh, one.en, ...one.api].some((name) => name.toLowerCase().includes(words)))
  }, [query])
  return (
    <div className="page parts">
      <div className="parts-list" ref={list}>
        <h1>{say("组件", "Components")}</h1>
        <p className="lead">{say("点一个组件，手机里就会打开它的示例，可以直接操作。", "Pick a component and the phone opens its example, which you can try right there.")}</p>
        <Search value={query} onChange={setQuery} placeholder={say("搜索名称", "Search by name")} clear={say("清除", "Clear")} />
        {library.kinds.map((kind) => {
          const those = found.filter((one) => one.kind === kind.id)
          if (!those.length) return null
          return (
            <section key={kind.id}>
              <Section>{say(kind.zh, kind.en)}</Section>
              <Group>
                {those.map((one) => (
                  <Action key={one.api[0]} title={say(one.zh, one.en)} summary={one.api.join(say("，", ", "))} href={`?c=${one.api[0]}`} chosen={wide && one === shown}
                    onClick={(event) => {
                      if (event.metaKey || event.ctrlKey || event.shiftKey) return
                      event.preventDefault()
                      setTime(time + 1)
                      void go({ search: { c: one.api[0] }, state: { fromList: !wide } as object, replace: wide, resetScroll: false })
                    }} />
                ))}
              </Group>
            </section>
          )
        })}
        {!found.length && <p className="nothing">{say("没有找到", "Nothing found")}</p>}
      </div>
      {wide
        ? <aside className="parts-phone"><Phone page={shown.api[0]} time={time} /><About component={shown} /></aside>
        : open && <Push component={open} onBack={back} />}
    </div>
  )
}

/** Where the example of a component is on its own. */
const useDemo = (component: Component) => demoAt(useLang(), useLook(), component.api[0])

function About({ component }: { component: Component }) {
  const say = useSay()
  const names = component.api.join(", ")
  const demo = useDemo(component)
  return (
    <div className="about">
      <h2>{say(component.zh, component.en)}</h2>
      <p>{say(component.aboutZh, component.aboutEn)}</p>
      <Group>
        <Command title={say("复制名称", "Copy the name")} summary={names} onClick={() => void copy(names, say)} />
        <Action title={say("单独打开示例", "Open the example on its own")} summary={say("占满整个窗口", "In the whole window")} href={demo} />
        <a className="row press" href={`${REPO}/blob/main/${component.source}`}>
          <RowBody title={say("示例代码", "Code of the example")} summary={component.source.split("/").pop()!.split("#")[0]} end={<span className="strong"><Icon name="next" /></span>} />
        </a>
      </Group>
    </div>
  )
}

/** On a phone the example comes in from the side, as a page does in an app. */
function Push({ component, onBack }: { component: Component; onBack: () => void }) {
  const say = useSay()
  const demo = useDemo(component)
  const page = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    const opener = document.activeElement
    page.current?.showModal()
    // Otherwise the way back would be marked as if the keyboard had led there
    page.current?.focus()
    document.documentElement.classList.add("covered")
    return () => {
      document.documentElement.classList.remove("covered")
      if (opener instanceof HTMLElement) opener.focus({ preventScroll: true })
    }
  }, [])
  return (
    <dialog ref={page} className="push" tabIndex={-1} aria-label={say(component.zh, component.en)} onCancel={(event) => { event.preventDefault(); onBack() }}>
      <div className="push-bar">
        <button type="button" className="bar-icon" aria-label={say("返回组件列表", "Back to the components")} onClick={onBack}><Icon name="back" /></button>
        <span>{say("示例", "Example")}</span>
        <a href={demo}>{say("单独打开", "On its own")}</a>
        <a href={`${REPO}/blob/main/${component.source}`}>{say("代码", "Code")}</a>
      </div>
      <div className="push-room"><Gallery page={component.api[0]} /></div>
    </dialog>
  )
}
