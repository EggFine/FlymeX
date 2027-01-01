import { tanstackStart } from "@tanstack/react-start/plugin/vite"
import react from "@vitejs/plugin-react"
import { defineConfig } from "vite"
import { LANGS, PAGES, SITE, at } from "./src/address.ts"

export default defineConfig({
  resolve: { tsconfigPaths: true },
  // The pictures come from docs/images
  server: { fs: { allow: [".."] } },
  plugins: [
    // Every page becomes a file, so there is nothing to run on a server
    tanstackStart({
      pages: LANGS.flatMap((lang) => [
        ...PAGES.map((page) => ({
          path: at(page, lang),
          sitemap: { alternateRefs: LANGS.map((one) => ({ hreflang: one === "zh" ? "zh-CN" : one, href: SITE + at(page, one) })) },
        })),
        { path: at("/404", lang), sitemap: { exclude: true } },
      ]),
      // components.html instead of components/index.html, so that /components is served without a detour to /components/
      prerender: { enabled: true, crawlLinks: false, failOnError: true, autoSubfolderIndex: false },
      sitemap: { enabled: true, host: SITE },
    }),
    react(),
  ],
})
