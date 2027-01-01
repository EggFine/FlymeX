import { useSyncExternalStore } from "react"

/** What the visitor has set. It stays in the browser. */
export type Look = "light" | "dark"
export const SPEEDS = [0.5, 1, 2] as const

const heard = new Set<() => void>()
const tell = () => heard.forEach((one) => one())
const listen = (one: () => void) => { heard.add(one); return () => void heard.delete(one) }
const root = () => document.documentElement

function pickLook() {
  let look: string | undefined
  try { look = localStorage.look } catch { /* Then the system decides */ }
  if (look !== "light" && look !== "dark") look = matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light"
  document.documentElement.dataset.look = look
}
/** Runs before anything is drawn, so that a dark page does not flash up light. */
export const lookScript = `(${pickLook})()`

/** Should React have to draw the whole document anew, what the script has set is gone. */
export function restoreLook() {
  if (!root().dataset.look) { pickLook(); tell() }
}

export const useLook = () => useSyncExternalStore<Look>(listen, () => (root().dataset.look === "dark" ? "dark" : "light"), () => "light")
export function setLook(look: Look) {
  root().dataset.look = look
  try { localStorage.look = look } catch { /* Without storage it holds for this page */ }
  tell()
}

let speed = 1
export const useSpeed = () => useSyncExternalStore(listen, () => speed, () => 1)
export function setSpeed(at: number) {
  speed = at
  root().style.setProperty("--slow", String(1 / SPEEDS[at]))
  tell()
}

type Note = { text: string; done: boolean; id: number }
let note: Note | null = null
export const useNote = () => useSyncExternalStore(listen, () => note, () => null)
export function toast(text: string, done = false) {
  note = { text, done, id: (note?.id ?? 0) + 1 }
  const { id } = note
  tell()
  setTimeout(() => { if (note?.id === id) { note = null; tell() } }, text.length > 24 ? 3500 : 2000)
}
