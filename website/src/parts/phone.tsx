import { useEffect, useRef, useState } from "react"
import { useLook } from "@/flyme/state"
import { useLang, useSay } from "@/say"
import enDark from "@/pictures/phone-en-dark.webp"
import enLight from "@/pictures/phone-en-light.webp"
import zhDark from "@/pictures/phone-zh-dark.webp"
import zhLight from "@/pictures/phone-zh-light.webp"

const posters = { zh: { light: zhLight, dark: zhDark }, en: { light: enLight, dark: enDark } }

export const demoAt = (lang: string, look: string, page = "") => `#${new URLSearchParams({ page, dark: look === "dark" ? "1" : "0", lang })}`

/** The gallery itself. It follows the look of the site, and opens the component named by `page`. */
export function Gallery({ page, onReady }: { page?: string; onReady?: () => void }) {
  const say = useSay()
  const lang = useLang()
  const look = useLook()
  const frame = useRef<HTMLIFrameElement>(null)
  const [first] = useState(() => `/demo/${demoAt(lang, look, page)}`)
  const [ready, setReady] = useState(false)
  useEffect(() => {
    const inside = frame.current?.contentWindow?.location
    // Replaced and not assigned, so that the way back leads to the page before and not through the gallery.
    // The whole address, as a part of one would belong to this page and not to the one inside.
    if (ready && inside) inside.replace(new URL(demoAt(lang, look, page), inside.href).href)
  }, [ready, lang, look, page])
  useEffect(() => {
    if (ready) return
    const wait = setInterval(() => {
      // Compose puts its element there together with the first picture
      if (!frame.current?.contentDocument?.querySelector("#gallery > *")) return
      clearInterval(wait)
      setTimeout(() => { setReady(true); onReady?.() }, 900)
    }, 200)
    return () => clearInterval(wait)
  }, [ready, onReady])
  return <iframe ref={frame} className="gallery" data-ready={ready || undefined} src={first} title={say("正在运行的 FlymeX 示例应用", "The FlymeX example app, running")} />
}

/** A phone with a picture of the gallery in it, and on wide screens soon the gallery itself. */
export function Phone({ page, onReady }: { page?: string; onReady?: () => void }) {
  const say = useSay()
  const lang = useLang()
  const look = useLook()
  const [live, setLive] = useState(false)
  useEffect(() => {
    const saves = (navigator as { connection?: { saveData?: boolean } }).connection?.saveData
    if (saves || !matchMedia("(min-width: 900px)").matches) return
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
        {!page && <img src={posters[lang][look]} width={336} height={690} alt={say("示例应用的组件列表", "The list of components in the example app")} />}
        {live && <Gallery page={page} onReady={onReady} />}
      </div>
    </div>
  )
}
