import { toast } from "./flyme/state"
import type { Say } from "./say"

/** Some browsers inside of other apps have no clipboard at all, others refuse. */
export async function copy(text: string, say: Say) {
  try {
    await navigator.clipboard.writeText(text)
    toast(say("已复制", "Copied"), true)
  } catch {
    toast(say("浏览器不允许复制", "The browser does not allow copying"))
  }
}
