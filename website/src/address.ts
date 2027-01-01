/** Where the site will be. The domain is also in wrangler.jsonc and public/robots.txt. */
export const SITE = "https://flymex.eggfine.com"
export const REPO = "https://github.com/EggFine/FlymeX"

export const PAGES = ["/", "/components", "/setup", "/download"] as const
export const LANGS = ["zh", "en"] as const
export type Lang = (typeof LANGS)[number]

/** Chinese is at the root, English below /en. */
export const at = (path: string, lang: Lang) => (lang === "zh" ? path : path === "/" ? "/en" : "/en" + path)
/** Of a path, or of a whole address below the root with what follows its ? and #. */
export const langOf = (path: string): Lang => (/^\/en(?=[/?#]|$)/.test(path) ? "en" : "zh")
export const without = (path: string) => path.replace(/^\/en(?=\/|$)/, "") || "/"
