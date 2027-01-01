import { HeadContent, Outlet, Scripts, createRootRoute } from "@tanstack/react-router"
import { useEffect } from "react"
import type { ReactNode } from "react"
import { SITE, langOf } from "@/address"
import { Toasts } from "@/flyme"
import { lookScript, restoreLook } from "@/flyme/state"
import { BottomBar, Foot, TitleBar } from "@/parts/frame"
import { NotFound } from "@/parts/not-found"
import { useLang, useSay } from "@/say"
import css from "../styles.css?url"

export const Route = createRootRoute({
  beforeLoad: ({ location }) => ({ lang: langOf(location.publicHref) }),
  head: () => ({
    meta: [
      { charSet: "utf-8" },
      { name: "viewport", content: "width=device-width, initial-scale=1, viewport-fit=cover" },
      { name: "color-scheme", content: "light dark" },
      { property: "og:type", content: "website" },
      { property: "og:site_name", content: "FlymeX" },
      { property: "og:image", content: `${SITE}/og.png` },
      { name: "twitter:card", content: "summary_large_image" },
    ],
    links: [
      { rel: "stylesheet", href: css },
      { rel: "icon", href: "/icon.png", type: "image/png" },
      { rel: "apple-touch-icon", href: "/icon.png" },
    ],
  }),
  shellComponent: Document,
  component: Site,
  notFoundComponent: NotFound,
})

function Document({ children }: { children: ReactNode }) {
  const lang = useLang()
  return (
    // The script sets the look before React takes over
    <html lang={lang === "zh" ? "zh-CN" : "en"} suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: lookScript }} />
        <HeadContent />
        <meta name="theme-color" content="#f5f5f5" media="(prefers-color-scheme: light)" />
        <meta name="theme-color" content="#0b0b0c" media="(prefers-color-scheme: dark)" />
      </head>
      <body>
        {children}
        <Scripts />
      </body>
    </html>
  )
}

function Site() {
  const say = useSay()
  useEffect(restoreLook, [])
  return (
    <>
      <a className="skip" href="#content">{say("跳到正文", "Skip to the content")}</a>
      <TitleBar />
      <main id="content" tabIndex={-1}><Outlet /></main>
      <Foot />
      <BottomBar />
      <Toasts />
    </>
  )
}
