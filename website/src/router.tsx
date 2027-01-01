import { createRouter } from "@tanstack/react-router"
import { at, langOf, without } from "./address"
import type { Lang } from "./address"
import { routeTree } from "./routeTree.gen"

export function getRouter() {
  // Another language is another document, so the first address decides for every link
  let lang: Lang = "zh"
  return createRouter({
    routeTree,
    scrollRestoration: true,
    defaultPreload: "intent",
    // The routes know nothing of languages: /en/setup is /setup to them
    rewrite: {
      input: ({ url }) => { lang = langOf(url.pathname); url.pathname = without(url.pathname); return url },
      output: ({ url }) => { url.pathname = at(url.pathname, lang); return url },
    },
  })
}

declare module "@tanstack/react-router" {
  interface Register { router: ReturnType<typeof getRouter> }
}
