import { useRouterState } from "@tanstack/react-router"
import { useSyncExternalStore } from "react"
import { REPO, SITE, at, langOf, without } from "./address"
import type { Lang } from "./address"

export const useLang = (): Lang => useRouterState({ select: (state) => langOf(state.location.publicHref) })

/** False for the first picture of a page that was made ahead, which knows nothing of what follows the ? in its address. */
export const useLoaded = () => useSyncExternalStore(() => () => {}, () => true, () => false)

/** The site speaks two languages. Both stand side by side where they are used, as in the gallery. */
export type Say = (zh: string, en: string) => string
export function useSay(): Say {
  const lang = useLang()
  return (zh, en) => (lang === "zh" ? zh : en)
}

/** What search engines and chats show of a page. */
export function headOf(path: string, title: [string, string], about: [string, string]) {
  return ({ match }: { match: { context: { lang: Lang } } }) => {
    const { lang } = match.context
    const i = lang === "zh" ? 0 : 1
    return {
      meta: [
        { title: title[i] },
        { name: "description", content: about[i] },
        { property: "og:title", content: title[i] },
        { property: "og:description", content: about[i] },
        { property: "og:url", content: SITE + at(path, lang) },
        { property: "og:locale", content: lang === "zh" ? "zh_CN" : "en_US" },
      ],
      links: [
        { rel: "canonical", href: SITE + at(path, lang) },
        { rel: "alternate", hrefLang: "zh-CN", href: SITE + at(path, "zh") },
        { rel: "alternate", hrefLang: "en", href: SITE + at(path, "en") },
      ],
    }
  }
}

/** The page that is open, in the other language. */
export const otherLang = (lang: Lang) => at(without(location.pathname), lang === "zh" ? "en" : "zh") + location.search

export const readme = (lang: Lang, zhPart = "", enPart = "") =>
  lang === "zh" ? `${REPO}/blob/main/README.md${zhPart}` : `${REPO}/blob/main/docs/README.en.md${enPart}`
