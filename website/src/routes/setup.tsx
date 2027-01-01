import { createFileRoute } from "@tanstack/react-router"
import { REPO } from "@/address"
import { Action, Group, Section, Tabs } from "@/flyme"
import library from "@/data/library.json"
import { Code } from "@/parts/code"
import { headOf, readme, useLang, useLoaded, useSay } from "@/say"

const frameworks = ["compose", "gpui", "nsh"] as const
type Framework = (typeof frameworks)[number]

export const Route = createFileRoute("/setup")({
  validateSearch: (search: Record<string, unknown>): { for?: Framework } => {
    const named = frameworks.find((one) => one === search.for)
    return named ? { for: named } : {}
  },
  head: headOf("/setup", ["接入，FlymeX", "Setup, FlymeX"], [
    "在 Compose Multiplatform、GPUI Kit 和 NSH 应用里接入 FlymeX。", "How to add FlymeX to an app made with Compose Multiplatform, GPUI Kit or NSH.",
  ]),
  component: Setup,
})

function Setup() {
  const say = useSay()
  const lang = useLang()
  const go = Route.useNavigate()
  const search = Route.useSearch()
  const chosen = (useLoaded() && search.for) || "compose"
  const code = library.code[chosen]
  const about: Record<Framework, { intro: string; needs: [string, string][]; guide: string }> = {
    compose: {
      intro: say("还没有发布到 Maven。把仓库放在应用旁边，用 Gradle 组合构建接入。", "FlymeX is not on Maven yet. Put the repository beside your app and add it as a composite build."),
      needs: [
        [say("Android Gradle 插件", "Android Gradle plugin"), say(`${library.agp}，两边要相同`, `${library.agp}, the same on both sides`)],
        ["Kotlin", say(`${library.kotlin}，两边应一致`, `${library.kotlin}, which both sides should share`)],
      ],
      guide: readme(lang, "#接入", "#setup"),
    },
    gpui: {
      intro: say("还没有发布到 crates.io，用 git 依赖接入。", "The crate is not on crates.io yet. Add it from Git."),
      needs: [["Rust", say("1.95 以上", "1.95 or later")], ["Linux", say("给 gpui-kit 加上 x11，才能在 X11 里打开窗口", "Add x11 to gpui-kit to open windows on X11")]],
      guide: `${REPO}/blob/main/gpui/README${lang === "en" ? ".en" : ""}.md`,
    },
    nsh: {
      intro: say("没有发布到包仓库，用本地路径接入。", "The package is in no registry. Add it by its path."),
      needs: [["NSH", say("0.12 以上", "0.12 or later")]],
      guide: `${REPO}/blob/main/nsh/README${lang === "en" ? ".en" : ""}.md`,
    },
  }
  const { intro, needs, guide } = about[chosen]
  return (
    <div className="page narrow">
      <h1>{say("接入", "Setup")}</h1>
      <p className="lead">{intro}</p>
      <Tabs label={say("框架", "Framework")} names={["Compose", "GPUI Kit", "NSH"]} selected={frameworks.indexOf(chosen)}
        onSelect={(at) => void go({ search: { for: frameworks[at] }, replace: true, resetScroll: false })} />
      <Section>{say("需要", "What it needs")}</Section>
      <Group>{needs.map(([title, summary]) => <Action key={title} title={title} summary={summary} />)}</Group>
      <Section>{say("加到应用里", "Add it to your app")}</Section>
      <Code {...code.add[lang]} />
      <Section>{say("写一个页面", "Write a page")}</Section>
      <Code {...code.use[lang]} />
      <p className="aside">{say("所有组件都放在 FlymeTheme 里。组件自带的文字默认是英文，翻译放进 FlymeTexts。",
        "All components belong inside a FlymeTheme. Their own texts are in English, put your translations into FlymeTexts.")}</p>
      <Section>{say("继续看", "Read on")}</Section>
      <Group>
        <Action title={say("完整说明", "The full guide")} summary={say("常见问题、平台差别和从源码构建", "Questions, differences and building from source")} href={guide} />
        <Action title={say("反馈问题", "Report a problem")} summary="github.com/EggFine/FlymeX/issues" href={`${REPO}/issues`} />
      </Group>
    </div>
  )
}
