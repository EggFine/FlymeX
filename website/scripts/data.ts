// Takes what the site says about the library from the library itself, so that the two cannot drift apart:
// colors and curves into src/data/flyme.css, components and code samples into src/data/library.json.
import { mkdir } from "node:fs/promises"
import { spring, swing } from "./curves.ts"

const root = new URL("../../", import.meta.url)
const read = (path: string) => Bun.file(new URL(path, root)).text()
const need = <T>(value: T | null | undefined | false, what: string): T => {
  if (!value) throw new Error(`${what} was not found. Has its source changed? See website/scripts/data.ts`)
  return value
}

const kotlin = "flymex/src/commonMain/kotlin/com/eggfine/flymex"
const pages = "example/shared/src/commonMain/kotlin/com/eggfine/flymex/example"

// Colors

const theme = await read(`${kotlin}/FlymeTheme.kt`)
const named: Record<string, string> = { White: "#ffffff", Black: "#000000", Red: "#ff0000" }
const kebab = (name: string) => name.replace(/[A-Z]/g, (c) => "-" + c.toLowerCase())

function colors(group: string, look: "Light" | "Dark") {
  const body = need(theme.match(new RegExp(`val ${look} = ${group}\\(([\\s\\S]*?)\\n        \\)`))?.[1], `${group}.${look}`)
  const found = [...body.matchAll(/(\w+) = Color(?:\(0x([0-9A-F]{2})([0-9A-F]{6})\)|\.(\w+))/g)]
  if (found.length < 7) throw new Error(`Only ${found.length} colors in ${group}.${look}`)
  return found.map(([, name, alpha, rgb, word]) => {
    const value = word ? need(named[word], `Color.${word}`) : `#${rgb}${alpha}`.toLowerCase().replace(/^(#.{6})ff$/, "$1")
    return `  --${kebab(name)}: ${value};`
  })
}

const look = (which: "Light" | "Dark") => [...colors("FlymeColors", which), ...colors("FlymeTones", which)].join("\n")

// The springs that CSS has to be told point by point
const curves = {
  "toggle-on": spring(0.81, 570),
  "toggle-off": spring(0.69, 570),
  hold: spring(0.9, 250),
}
const css = `/* Written by scripts/data.ts from FlymeTheme.kt. Do not change it here. */
:root {
${look("Light")}
${Object.entries(curves).map(([name, { time, ease }]) => `  --${name}-time: ${time}ms;\n  --${name}: ${ease};`).join("\n")}
  --swing: ${swing()};
}
:root[data-look="dark"] {
${look("Dark")}
}
`

// Components

const list = await read(`${pages}/Components.kt`)
const kinds = [...need(list.match(/enum class Kind[^{]*\{([\s\S]*?)\n\}/)?.[1], "Kind").matchAll(/(\w+)\("([^"]+)", "([^"]+)"\)/g)]
  .map(([, id, zh, en]) => ({ id, zh, en }))

const sources = new Map<string, string>()
for await (const file of new Bun.Glob("*.kt").scan(new URL(pages, root).pathname)) {
  const text = await read(`${pages}/${file}`)
  for (const [i, line] of text.split("\n").entries()) {
    const name = line.match(/^(?:internal |private )?fun (\w+)\(/)?.[1]
    if (name) sources.set(name, `${pages}/${file}#L${i + 1}`)
  }
}

const components = [...list.matchAll(/Component\(Kind\.(\w+), "([^"]+)", "([^"]+)", "([^"]+)",\s*"([^"]+)",\s*"([^"]+)", ::(\w+)\)/g)]
  .map(([, kind, zh, en, api, aboutZh, aboutEn, page]) => ({
    kind, zh, en, api: api.split(", "), aboutZh, aboutEn, source: need(sources.get(page), page),
  }))
const written = list.match(/^ {4}Component\(Kind\./gm)?.length
if (components.length !== written) throw new Error(`${components.length} of ${written} components were understood`)

// Versions and code samples

const version = need((await read("flymex/build.gradle.kts")).match(/^version = "(.+)"/m)?.[1], "The version")
const catalog = await read("gradle/libs.versions.toml")
const tool = (name: string) => need(catalog.match(new RegExp(`^${name} = "(.+)"`, "m"))?.[1], name)

/** The blocks of code below a heading of a README, up to the next heading of the same rank. */
async function samples(path: string, heading: string) {
  const text = await read(path)
  const part = need(text.split(/^## /m).find((one) => one.startsWith(heading + "\n")), `${heading} in ${path}`)
  return [...part.matchAll(/^```(\w+)\n([\s\S]*?)^```/gm)].map(([, language, code]) => ({ language, code: code.trimEnd() }))
}
const sample = async (path: string, heading: string, at = 0) =>
  need((await samples(path, heading))[at], `Code ${at} below ${heading} in ${path}`)

const guide = async (zh: [string, string], en: [string, string], at = 0) =>
  ({ zh: await sample(zh[0], zh[1], at), en: await sample(en[0], en[1], at) })

const code = {
  compose: {
    add: await guide(["README.md", "接入"], ["docs/README.en.md", "Setup"]),
    use: await guide(["README.md", "用法"], ["docs/README.en.md", "Usage"]),
  },
  gpui: {
    add: await guide(["gpui/README.md", "接入"], ["gpui/README.en.md", "Setup"]),
    use: await guide(["gpui/README.md", "用法"], ["gpui/README.en.md", "Usage"]),
  },
  nsh: {
    add: await guide(["nsh/README.md", "接入"], ["nsh/README.en.md", "Add it"]),
    use: await guide(["nsh/README.md", "用法"], ["nsh/README.en.md", "Use it"]),
  },
}

const out = new URL("../src/data/", import.meta.url)
await mkdir(out, { recursive: true })
await Bun.write(new URL("flyme.css", out), css)
await Bun.write(new URL("library.json", out), JSON.stringify({ version, agp: tool("agp"), kotlin: tool("kotlin"), kinds, components, code }, null, 1) + "\n")
console.log(`FlymeX ${version}: ${components.length} components in ${kinds.length} groups`)
