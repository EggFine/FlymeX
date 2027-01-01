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

/** What the files of the other two versions are, by what follows FlymeX-GPUI-Gallery and FlymeX-NSH-Gallery. */
const ends: [end: string, title: Say2, about: Say2, only?: "GPUI" | "NSH"][] = [
  ["android.apk", both("Android"), ["签名是临时的，更新时先卸载旧版", "Signed with a temporary key, remove the old one before an update"]],
  ["windows-x64.zip", both("Windows"), ["64 位，解压后打开", "64-bit, unpack it and open it"]],
  ["macos-arm64.zip", both("macOS"), ["Apple 芯片，解压后打开", "Apple silicon, unpack it and open it"], "GPUI"],
  ["macos-arm64.zip", both("macOS"), ["Apple 芯片，macOS 14 以上，解压后打开", "Apple silicon, macOS 14 or later, unpack it and open it"], "NSH"],
  ["linux-x64.tar.gz", both("Linux"), ["x86-64，需要 Vulkan 驱动", "x86-64, needs a Vulkan driver"], "GPUI"],
  ["linux-x64.tar.gz", both("Linux"), ["x86-64，需要 GTK 4，Ubuntu 24.04 或更新", "x86-64, needs GTK 4, Ubuntu 24.04 or later"], "NSH"],
  ["ios-unsigned.ipa", ["iOS 和 iPadOS", "iOS and iPadOS"], ["没有签名，要用自己的证书签名后才能安装", "Not signed. Sign it with a certificate of your own to install it"]],
  ["ios-simulator.zip", ["iOS 模拟器", "iOS simulator"], ["解压后拖进 Xcode 的模拟器", "Unpack it and drag it into the simulator of Xcode"]],
  ["web.zip", ["网页", "Web"], ["解压后放到任意网页服务器", "Unpack it on any web server"]],
]

export const others = (["GPUI", "NSH"] as const).map((kit) => ({
  kit,
  files: ends.flatMap(([end, title, about, only]) => {
    const file = (!only || only === kit) && release.assets.find((one) => plain(one.name) === `FlymeX-${kit}-Gallery-${end}`)
    return file ? [{ file, title, about }] : []
  }),
}))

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
