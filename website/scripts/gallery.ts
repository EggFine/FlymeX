// Puts the web version of the example app at /demo. The site shows it inside of its phone.
// It comes from the release named in src/data/release.json. FLYMEX_GALLERY names a local build to take instead:
// FLYMEX_GALLERY=../example/shared/build/dist/composeWebCompatibility/productionExecutable
import { cp, mkdir, mkdtemp, rm } from "node:fs/promises"
import { tmpdir } from "node:os"
import { join } from "node:path"
import release from "../src/data/release.json"

const target = new URL("../public/demo/", import.meta.url).pathname
const local = process.env.FLYMEX_GALLERY

if (local) {
  await rm(target, { recursive: true, force: true })
  await cp(local, target, { recursive: true, filter: (path) => !path.endsWith(".map") })
  console.log(`The gallery of ${local} is at /demo`)
} else {
  const asset = release.assets.find((one) => one.name === `FlymeX-Gallery-${release.version}-web.zip`)
  if (!asset) throw new Error(`src/data/release.json has no web version of ${release.version}. Run: bun run sync:release`)
  const stamp = Bun.file(join(target, ".sha256"))
  if ((await stamp.exists()) && (await stamp.text()) === asset.sha256) {
    console.log(`The gallery ${release.version} is already at /demo`)
    process.exit()
  }
  const answer = await fetch(asset.url)
  if (!answer.ok) throw new Error(`${asset.url} answered ${answer.status}`)
  const bytes = new Uint8Array(await answer.arrayBuffer())
  const sum = new Bun.CryptoHasher("sha256").update(bytes).digest("hex")
  if (sum !== asset.sha256) throw new Error(`${asset.name} has the checksum ${sum}, not ${asset.sha256}`)
  const folder = await mkdtemp(join(tmpdir(), "flymex-"))
  const zip = join(folder, asset.name)
  await Bun.write(zip, bytes)
  await rm(target, { recursive: true, force: true })
  await mkdir(target, { recursive: true })
  await unpack(zip, target)
  await rm(folder, { recursive: true })
  await rm(join(target, "originJsGallery.js.map"), { force: true })
  await rm(join(target, "originWasmGallery.js.map"), { force: true })
  await Bun.write(join(target, ".sha256"), sum)
  console.log(`The gallery ${release.version} is at /demo`)
}

async function unpack(zip: string, into: string) {
  // Cloudflare has unzip, other machines may only have Python
  const command = Bun.which("unzip") ? ["unzip", "-q", zip, "-d", into] : ["python3", "-I", "-m", "zipfile", "-e", zip, into]
  const run = Bun.spawn(command, { stdout: "inherit", stderr: "inherit" })
  if ((await run.exited) !== 0) throw new Error(`${command[0]} could not unpack ${zip}`)
}
