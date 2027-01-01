import release from "./data/release.json"

export type System = "android" | "windows" | "macos" | "linux" | "ios" | "web"
export type File = (typeof release.assets)[number]

/** What the files of a release are, by their names without the version. The download page shows them in this order. */
const known: [name: string, system: System, title: Say2, about: Say2][] = [
  ["FlymeX-Gallery-android.apk", "android", both("APK"), ["Android 8.0 以上", "Android 8.0 or later"]],
  // Until 0.2.0
  ["FlymeX-Gallery.apk", "android", both("APK"), ["Android 8.0 以上", "Android 8.0 or later"]],
  ["FlymeX-Gallery-windows-x64.msi", "windows", ["安装包", "Installer"], ["64 位 Windows，MSI", "64-bit Windows, MSI"]],
  ["FlymeX-Gallery-windows-x64.zip", "windows", ["免安装版", "Portable"], ["64 位 Windows，解压后打开 FlymeX.exe", "64-bit Windows, unpack it and open FlymeX.exe"]],
  ["FlymeX-Gallery-macos-arm64.dmg", "macos", ["Apple 芯片", "Apple silicon"], ["原生版，DMG", "Native, DMG"]],
  ["FlymeX-Gallery-macos-x64.dmg", "macos", ["Intel 芯片", "Intel"], ["JVM 版，DMG", "On the JVM, DMG"]],
  ["FlymeX-Gallery-linux-x64.deb", "linux", ["Debian 和 Ubuntu", "Debian and Ubuntu"], ["x86-64，DEB", "x86-64, DEB"]],
  ["FlymeX-Gallery-linux-x64.tar.gz", "linux", ["其他发行版", "Other distributions"], ["x86-64，解压后运行 bin/FlymeX", "x86-64, unpack it and run bin/FlymeX"]],
  ["FlymeX-Gallery-ios-unsigned.ipa", "ios", both("IPA"), ["没有签名，要用自己的证书签名后才能安装", "Not signed. Sign it with a certificate of your own to install it"]],
  ["FlymeX-Gallery-ios-simulator.zip", "ios", ["模拟器版", "For the simulator"], ["解压后拖进 Xcode 的模拟器", "Unpack it and drag it into the simulator of Xcode"]],
  ["FlymeX-Gallery-web.zip", "web", ["静态网页", "Static files"], ["解压后放到任意网页服务器", "Unpack them on any web server"]],
]
type Say2 = [zh: string, en: string]
function both(text: string): Say2 { return [text, text] }

const plain = (name: string) => name.replace(`-${release.version}`, "")

export const galleries = known.flatMap(([name, system, title, about]) => {
  const file = release.assets.find((one) => plain(one.name) === name)
  return file ? [{ file, system, title, about }] : []
})

/** Those of the other two versions, named by what follows FlymeX-GPUI-Gallery. */
export const others = (["GPUI", "NSH"] as const).map((kit) => ({
  kit,
  files: release.assets.filter((one) => plain(one.name).startsWith(`FlymeX-${kit}-Gallery`)).map((file) => ({ file, about: platform(plain(file.name)) })),
}))

function platform(name: string): Say2 {
  const system = ([["windows", "Windows"], ["macos", "macOS"], ["linux", "Linux"], ["android", "Android"], ["ios", "iOS"], ["web", "Web"]] as const).find(([one]) => name.includes(one))?.[1] ?? name
  const chip = name.includes("arm64") ? "arm64" : name.includes("x64") ? "x86-64" : ""
  const title = (word: string) => [word, chip].filter(Boolean).join(" ")
  return system === "Web" ? ["网页", "Web"] : both(title(system))
}

/** Files that no part of the page would show. A test keeps this empty. */
export const unknown = release.assets.filter((one) => !galleries.some(({ file }) => file === one) && !others.some(({ files }) => files.some(({ file }) => file === one)))

export const sizeOf = (bytes: number) => (bytes < 1e7 ? `${(bytes / 1e6).toFixed(1)} MB` : `${Math.round(bytes / 1e6)} MB`)

/** The system of this device, as far as the browser tells. */
export function systemHere(): System | null {
  const agent = navigator.userAgent
  if (/android/i.test(agent)) return "android"
  // An iPad says that it is a Mac, but no Mac can be touched
  if (/iphone|ipad/i.test(agent) || (/macintosh/i.test(agent) && navigator.maxTouchPoints > 1)) return "ios"
  if (/windows/i.test(agent)) return "windows"
  if (/macintosh/i.test(agent)) return "macos"
  return /linux/i.test(agent) ? "linux" : null
}
export { release }
