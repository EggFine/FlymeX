// Keeps what the download page needs to know about the newest release in src/data/release.json.
const answer = await fetch("https://api.github.com/repos/EggFine/FlymeX/releases/latest", {
  headers: { accept: "application/vnd.github+json" },
})
if (!answer.ok) throw new Error(`GitHub answered ${answer.status}`)
const release = (await answer.json()) as {
  tag_name: string
  published_at: string
  html_url: string
  assets: { name: string; size: number; digest: string | null; browser_download_url: string }[]
}
const data = {
  version: release.tag_name.replace(/^v/, ""),
  date: release.published_at.slice(0, 10),
  url: release.html_url,
  assets: release.assets
    .filter((one) => /\.(apk|msi|zip|dmg|deb|tar\.gz|ipa)$/.test(one.name))
    .map((one) => {
      const sha256 = one.digest?.match(/^sha256:([0-9a-f]{64})$/)?.[1]
      if (!sha256) throw new Error(`GitHub has no checksum for ${one.name}`)
      return { name: one.name, size: one.size, sha256, url: one.browser_download_url }
    })
    .sort((a, b) => (a.name < b.name ? -1 : 1)),
}
await Bun.write(new URL("../src/data/release.json", import.meta.url), JSON.stringify(data, null, 2) + "\n")
console.log(`FlymeX ${data.version} with ${data.assets.length} files`)
