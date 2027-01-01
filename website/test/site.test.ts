import { expect, test } from "bun:test"
import { LANGS, PAGES, SITE, at, langOf, without } from "../src/address.ts"
import library from "../src/data/library.json"
import { galleries, release, unknown } from "../src/files.ts"
import { spring } from "../scripts/curves.ts"

const read = (path: string) => Bun.file(new URL(path, import.meta.url)).text()

test("every page has an address in both languages", () => {
  for (const lang of LANGS) for (const page of PAGES) {
    expect(langOf(at(page, lang))).toBe(lang)
    expect(without(at(page, lang))).toBe(page)
  }
  expect(langOf("/english")).toBe("zh")
  for (const end of ["?ref=x", "#content", "/setup?for=nsh"]) expect(langOf("/en" + end)).toBe("en")
})

test("the domain is the same everywhere", async () => {
  const host = new URL(SITE).host
  expect(await read("../wrangler.jsonc")).toContain(`"pattern": "${host}"`)
  expect(await read("../public/robots.txt")).toContain(`Sitemap: ${SITE}/sitemap.xml`)
})

test("the download page shows every file of the release", () => {
  expect(unknown).toEqual([])
  expect(galleries.length).toBeGreaterThan(0)
  for (const { url, sha256 } of release.assets) {
    expect(url).toStartWith(`https://github.com/EggFine/FlymeX/releases/download/v${release.version}/`)
    expect(sha256).toMatch(/^[0-9a-f]{64}$/)
  }
})

test("components can be told apart by their first name, which is what an address holds", () => {
  const names = library.components.map((one) => one.api[0])
  expect(new Set(names).size).toBe(names.length)
  for (const { kind } of library.components) expect(library.kinds.map((one) => one.id)).toContain(kind)
})

test("a spring starts at rest and ends where it should", () => {
  const { ease, time } = spring(0.81, 570)
  const points = ease.slice(7, -1).split(", ").map(Number)
  expect(points[0]).toBe(0)
  expect(points.at(-1)).toBe(1)
  expect(Math.max(...points)).toBeGreaterThan(1)
  expect(time).toBeGreaterThan(200)
})

test("the sizes on the home page are those of the library", async () => {
  const library = "../../flymex/src/commonMain/kotlin/com/eggfine/flymex"
  const controls = await read(`${library}/FlymeControls.kt`)
  const panel = await read(`${library}/FlymePanel.kt`)
  const button = await read(`${library}/FlymeButton.kt`)
  const press = await read(`${library}/FlymePress.kt`)
  for (const part of ["Modifier.size(40.dp, 22.dp)", "offset(x = 18.dp * position).size(14.dp)", "if (checked) .81f else .69f, stiffness = 570f", "RoundedCornerShape(10.dp)", "padding(16.dp)", "title, if (enabled) c.primaryText else off, 17.sp, 22.sp", "14.sp, 20.sp"])
    expect(controls).toContain(part)
  for (const part of ["padding(horizontal = 18.dp).padding(bottom = 18.dp)", "RoundedCornerShape(16.dp)", "19.sp, 25.sp", "top = 38.dp", "time(250)", "time(200)", "0 else if (height < screen * .65f) 50 else 100"])
    expect(panel).toContain(part)
  for (const part of ["if (small) 20.dp else 12.dp", "if (small) 26.dp else 48.dp", "1f - .05f * hold", "if (small) 13.sp else 17.sp"]) expect(button).toContain(part)
  expect(press).toContain("FlymeCardEdge = 8.dp")
  expect(press).toContain("tween(200, easing = PressCurve)")
  expect(press).toContain("spring(.9f, 250f)")
})
