import { useEffect, useRef, useState } from "react"
import { Button } from "@/flyme"
import { useLook } from "@/flyme/state"
import { useLang, useSay } from "@/say"
import enDark from "@/pictures/phone-en-dark.webp"
import enLight from "@/pictures/phone-en-light.webp"
import zhDark from "@/pictures/phone-zh-dark.webp"
import zhLight from "@/pictures/phone-zh-light.webp"

const posters = { zh: { light: zhLight, dark: zhDark }, en: { light: enLight, dark: enDark } }

/** What the gallery reads from its address, see Main.web.kt. Without a `page` it stays where it is. */
export const demoAt = (lang: string, look: string, page?: string, time = 0) =>
  `/demo/#${new URLSearchParams({ ...(page && { page }), dark: look === "dark" ? "1" : "0", lang, ...(time && { time: String(time) }) })}`

type Shown = { page?: string; /** Goes up when the same page is asked for again */ time?: number; onReady?: () => void }

/** The gallery itself. It follows the look of the site, and opens the component named by `page`. */
export function Gallery(props: Shown & { waits?: boolean }) {
  const [tries, setTries] = useState(0)
  return <Frame key={tries} {...props} onRetry={() => setTries(tries + 1)} />
}

function Frame({ page, time = 0, onReady, onRetry, waits = true }: Shown & { waits?: boolean; onRetry: () => void }) {
  const say = useSay()
  const lang = useLang()
  const look = useLook()
  const frame = useRef<HTMLIFrameElement>(null)
  const [first] = useState(() => demoAt(lang, look, page, time))
  const asked = useRef({ page, time })
  const [ready, setReady] = useState(false)
  const [slow, setSlow] = useState(false)
  useEffect(() => {
    const inside = frame.current?.contentWindow?.location
    if (!ready || !inside) return
    // Another look does not take the visitor away from the page that is open inside
    const moves = page !== asked.current.page || time !== asked.current.time
    asked.current = { page, time }
    // Replaced and not assigned, so that the way back leads to the page before and not through the gallery.
    // The whole address, as a part of one would belong to this page and not to the one inside.
    inside.replace(new URL(demoAt(lang, look, moves ? page : undefined, time), inside.href).href)
  }, [ready, lang, look, page, time])
  useEffect(() => {
    if (ready) return
    const late = setTimeout(() => setSlow(true), 20000)
    let drawn = 0
    const wait = setInterval(() => {
      const inside = frame.current?.contentWindow
      // Compose puts its element there together with the first picture. There is no document when the browser shows an error instead.
      if (!inside || !frame.current?.contentDocument?.querySelector("#gallery > *")) return
      clearTimeout(late)
      const now = inside.performance.now()
      drawn ||= now
      // It then downloads the fonts for Chinese, and draws boxes until they are there. Without them it shows after 6 seconds.
      const fonts = (inside.performance.getEntriesByType("resource") as PerformanceResourceTiming[]).filter((one) => one.name.endsWith(".woff2"))
      const still = now - Math.max(drawn, ...fonts.map((one) => one.responseEnd)) > 700
      if (!(still && (lang === "en" || fonts.length)) && now - drawn < 6000) return
      clearInterval(wait)
      setReady(true)
      onReady?.()
    }, 200)
    return () => { clearInterval(wait); clearTimeout(late) }
  }, [ready, onReady, lang])
  return (
    <>
      {waits && !ready && (
        <div className="gallery-wait" role="status">
          <span className="ring" />
          {slow ? say("还没有加载出来，可能是网络较慢", "Still not there, the network may be slow") : say("正在加载示例，第一次约 5 MB", "Loading the example, about 5 MB at first")}
          {slow && <Button look="light" small onClick={onRetry}>{say("重新加载", "Try again")}</Button>}
        </div>
      )}
      {/* The gallery keeps the Tab key to itself, so the keyboard would not get out again. Links to /demo/ open it on its own. */}
      <iframe ref={frame} className="gallery" tabIndex={-1} data-ready={ready || undefined} src={first} title={say("正在运行的 FlymeX 示例应用", "The FlymeX example app, running")} />
    </>
  )
}

/** A phone with a picture of the gallery in it, and on wide screens soon the gallery itself. */
export function Phone({ poster = false, ...shown }: Shown & { poster?: boolean }) {
  const say = useSay()
  const lang = useLang()
  const look = useLook()
  const [live, setLive] = useState(false)
  const [asks, setAsks] = useState(false)
  useEffect(() => {
    if (!matchMedia("(min-width: 900px)").matches) return
    if ((navigator as { connection?: { saveData?: boolean } }).connection?.saveData) { setAsks(true); return }
    // The page comes first, the gallery is some megabytes
    let wait: ReturnType<typeof setTimeout>
    const start = () => { wait = setTimeout(() => setLive(true), 400) }
    if (document.readyState === "complete") start()
    else addEventListener("load", start, { once: true })
    return () => { clearTimeout(wait); removeEventListener("load", start) }
  }, [])
  return (
    <div className="phone">
      <div className="screen">
        {poster && <img src={posters[lang][look]} width={336} height={690} alt={say("示例应用的组件列表", "The list of components in the example app")} />}
        {live ? <Gallery {...shown} waits={!poster} /> : asks && !poster && (
          <div className="gallery-wait">
            {say("示例约 5 MB，流量较少时不自动加载", "The example is about 5 MB and waits while you save data")}
            <Button look="light" small onClick={() => setLive(true)}>{say("加载示例", "Load it")}</Button>
          </div>
        )}
      </div>
    </div>
  )
}
