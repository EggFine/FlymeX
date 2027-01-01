import { createFileRoute } from "@tanstack/react-router"
import { useEffect, useState } from "react"
import { REPO } from "@/address"
import { Action, Fold, Group, Section, buttonClass } from "@/flyme"
import { galleries, others, release, sizeOf, systemHere } from "@/files"
import type { System } from "@/files"
import { headOf, useSay } from "@/say"

export const Route = createFileRoute("/download")({
  head: headOf("/download", ["下载，FlymeX", "Download, FlymeX"], [
    `FlymeX ${release.version} 的示例应用，支持 Android、iOS、iPadOS、macOS、Windows、Linux 和网页。`,
    `The example app of FlymeX ${release.version} for Android, iOS, iPadOS, macOS, Windows, Linux and the web.`,
  ]),
  component: Download,
})

const systems: System[] = ["android", "windows", "macos", "linux", "ios", "web"]

function Download() {
  const say = useSay()
  const names: Record<System, string> = {
    android: "Android", windows: "Windows", macos: "macOS", linux: "Linux", ios: say("iOS 和 iPadOS", "iOS and iPadOS"), web: say("网页", "Web"),
  }
  const [here, setHere] = useState<System | null>(null)
  useEffect(() => setHere(systemHere()), [])
  const mine = here && here !== "ios" ? galleries.filter((one) => one.system === here) : []
  // No browser tells for sure which chip a Mac has, so both are offered
  const first = here === "macos" ? mine : mine.slice(0, 1)
  return (
    <div className="page narrow">
      <h1>{say("下载示例应用", "Get the example app")}</h1>
      <p className="lead">{say(`当前版本是 ${release.version}，发布于 ${release.date}。每个组件一页，可以直接操作。`,
        `The newest version is ${release.version} of ${release.date}. Every component has a page on which it can be tried.`)}</p>
      <div className="get">
        {first.map(({ file, system, title }, i) => (
          <a key={file.name} className={buttonClass(i ? "light" : "filled")} href={file.url}>
            {system === "macos" ? say(`下载 macOS 版，${title[0]}`, `Get it for macOS, ${title[1]}`) : say(`下载 ${names[system]} 版，${sizeOf(file.size)}`, `Get it for ${names[system]}, ${sizeOf(file.size)}`)}
          </a>
        ))}
        <a className={buttonClass(first.length ? "light" : "filled")} href="/demo/">{say("在浏览器里打开", "Open it in the browser")}</a>
      </div>
      {systems.map((system) => {
        const those = galleries.filter((one) => one.system === system)
        if (!those.length) return null
        return (
          <section key={system}>
            <Section>{names[system]}</Section>
            <Group>
              {those.map(({ file, title, about }) => (
                <Action key={file.name} title={say(...title)} summary={`${say(...about)}${say("，", ", ")}${sizeOf(file.size)}`} href={file.url} />
              ))}
            </Group>
          </section>
        )
      })}
      {others.filter((one) => one.files.length).map(({ kit, files }) => (
        <section key={kit}>
          <Section>{say(`${kit === "GPUI" ? "GPUI Kit" : kit} 版`, `For ${kit === "GPUI" ? "GPUI Kit" : kit}`)}</Section>
          <Group>{files.map(({ file, about }) => <Action key={file.name} title={say(...about)} summary={`${file.name.split(".").slice(-1)[0].toUpperCase().replace("GZ", "TAR.GZ")}${say("，", ", ")}${sizeOf(file.size)}`} href={file.url} />)}</Group>
        </section>
      ))}
      <Section>{say("安装说明", "About installing")}</Section>
      <Group>
        {galleries.some((one) => one.system === "macos") && (
          <Fold title={say("macOS 提示无法验证开发者", "macOS cannot verify the developer")}>
            <p>{say("应用没有经过 Apple 公证。先打开一次，再到「系统设置」的「隐私与安全性」里点「仍要打开」。", "The app is not notarized by Apple. Open it once, then choose Open Anyway under Privacy & Security in the System Settings.")}</p>
          </Fold>
        )}
        {galleries.some((one) => one.system === "windows") && (
          <Fold title={say("Windows 弹出蓝色提示", "Windows shows a blue warning")}>
            <p>{say("应用没有数字签名。点「更多信息」，再点「仍要运行」。", "The app has no digital signature. Choose More info, and then Run anyway.")}</p>
          </Fold>
        )}
        <Fold title={say("核对下载的文件", "Check what you have downloaded")} summary="SHA-256">
          <dl className="sums">{release.assets.map((one) => <div key={one.name}><dt>{one.name}</dt><dd>{one.sha256}</dd></div>)}</dl>
        </Fold>
        <Action title={say("更新说明和旧版本", "Release notes and older versions")} summary="GitHub Releases" href={`${REPO}/releases`} />
      </Group>
    </div>
  )
}
