import type { ReactNode } from "react"
import { copy } from "@/copy"
import { useSay } from "@/say"

const words: Record<string, string> = {
  kotlin: "val|var|fun|class|object|import|package|if|else|when|return|true|false|null",
  rust: "use|let|mut|fn|struct|impl|for|pub|self|Self|move|true|false|match|mod",
  tsx: "import|from|const|let|function|return|true|false|null|export",
  shell: "git|nsh|cargo",
}

/** Comments, texts and words of the language in their own tones. Enough for the few samples on this site. */
function paint(language: string, code: string): ReactNode[] {
  const comment = language === "shell" || language === "toml" ? "#[^\\n]*" : "//[^\\n]*"
  const parts = new RegExp(`(${comment})|("(?:[^"\\\\\\n]|\\\\.)*")|\\b(${words[language] ?? "true|false"})\\b|\\b(Flyme\\w+)`, "g")
  const out: ReactNode[] = []
  let end = 0
  for (const match of code.matchAll(parts)) {
    out.push(code.slice(end, match.index))
    const kind = match[1] ? "c-note" : match[2] ? "c-text" : match[3] ? "c-word" : "c-name"
    out.push(<span key={match.index} className={kind}>{match[0]}</span>)
    end = match.index + match[0].length
  }
  out.push(code.slice(end))
  return out
}

export function Code({ language, code }: { language: string; code: string }) {
  const say = useSay()
  return (
    <div className="group code">
      <div className="code-bar"><span>{language}</span><button type="button" onClick={() => void copy(code, say)}>{say("复制", "Copy")}</button></div>
      <pre tabIndex={0}><code>{paint(language, code)}</code></pre>
    </div>
  )
}
