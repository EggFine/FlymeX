// The components of FlymeX that the site is made of, written once more for the web. Sizes are those of the library, 1 dp being 1 px.
// Colors and springs come from src/data/flyme.css, which is made from the library.
import { useEffect, useId, useLayoutEffect, useRef, useState } from "react"
import type { ComponentProps, CSSProperties, KeyboardEvent, PointerEvent, ReactNode } from "react"
import { Icon } from "./icons"
import { useNote } from "./state"

const useEarly = typeof window === "undefined" ? useEffect : useLayoutEffect

// Cards and rows

export const Group = ({ children, className = "" }: { children: ReactNode; className?: string }) => <div className={`group ${className}`}>{children}</div>
export const Section = ({ children, as: Tag = "h2" }: { children: ReactNode; as?: "h2" | "h3" }) => <Tag className="section">{children}</Tag>

type RowText = { title: ReactNode; summary?: ReactNode; end?: ReactNode }
export const RowBody = ({ title, summary, end }: RowText) => (
  <>
    <span className="row-text">
      <span className="row-title">{title}</span>
      {summary && <span className="row-summary">{summary}</span>}
    </span>
    {end}
  </>
)

/** Leads on to something, or only says it when there is neither `href` nor `onClick`. */
export function Action({ title, summary, end, href, chosen, ...rest }: RowText & { href?: string; chosen?: boolean } & Omit<ComponentProps<"a">, "title">) {
  const body = <RowBody title={title} summary={summary} end={end ?? ((href || rest.onClick) && <span className="strong"><Icon name="next" /></span>)} />
  if (!href) return <div className="row">{body}</div>
  return <a className="row press" href={href} aria-current={chosen || undefined} {...rest}>{body}</a>
}

export function Command({ title, summary, onClick }: RowText & { onClick: () => void }) {
  return <button type="button" className="row press command" onClick={onClick}><RowBody title={title} summary={summary} /></button>
}

export function Toggle({ title, summary, checked, onChange }: RowText & { checked: boolean; onChange: (on: boolean) => void }) {
  return (
    <button type="button" role="switch" aria-checked={checked} className="row press" onClick={() => onChange(!checked)}>
      <RowBody title={title} summary={summary} end={<span className="switch"><i /></span>} />
    </button>
  )
}

export function Choice({ title, options, selected, cancel, onSelect }: { title: string; options: string[]; selected: number; cancel: string; onSelect: (at: number) => void }) {
  const [open, setOpen] = useState(false)
  return (
    <>
      <button type="button" className="row press" aria-haspopup="dialog" onClick={() => setOpen(true)}>
        <RowBody title={title} summary={options[selected]} end={<span className="strong"><Icon name="choice" /></span>} />
      </button>
      <Sheet show={open} title={title} gap={22} onDismiss={() => setOpen(false)}>
        <div className="choices">
          {options.map((name, i) => (
            <button key={name} type="button" className="choice press" aria-pressed={i === selected} onClick={() => { setOpen(false); if (i !== selected) onSelect(i) }}>
              <span>{name}</span>{i === selected && <Icon name="chosen" />}
            </button>
          ))}
        </div>
        <div className="foot-line" />
        <button type="button" className="foot-action press" onClick={() => setOpen(false)}>{cancel}</button>
      </Sheet>
    </>
  )
}

/** A slider that only rests at its stops. */
export function StepBar({ title, labels, selected, onSelect }: { title: string; labels: string[]; selected: number; onSelect: (at: number) => void }) {
  const bar = useRef<HTMLDivElement>(null)
  const last = labels.length - 1
  const go = (at: number) => { const to = Math.min(Math.max(at, 0), last); if (to !== selected) onSelect(to) }
  const follow = (event: PointerEvent) => {
    const box = bar.current!.getBoundingClientRect()
    go(Math.round(((event.clientX - box.left - 11) / (box.width - 22)) * last))
  }
  const keys = (event: KeyboardEvent) => {
    const to = { ArrowLeft: selected - 1, ArrowDown: selected - 1, ArrowRight: selected + 1, ArrowUp: selected + 1, Home: 0, End: last }[event.key]
    if (to !== undefined) { event.preventDefault(); go(to) }
  }
  return (
    <div className="steps">
      <div className="steps-title">{title}</div>
      <div className="steps-labels" aria-hidden="true">{labels.map((one) => <span key={one}>{one}</span>)}</div>
      <div ref={bar} className="steps-bar" role="slider" tabIndex={0} aria-label={title} aria-valuemin={0} aria-valuemax={last} aria-valuenow={selected}
        aria-valuetext={labels[selected]} onKeyDown={keys} style={{ "--at": selected / last } as CSSProperties}
        onPointerDown={(event) => { event.currentTarget.setPointerCapture(event.pointerId); follow(event) }}
        onPointerMove={(event) => { if (event.currentTarget.hasPointerCapture(event.pointerId)) follow(event) }}>
        {labels.map((one, i) => <i key={one} style={{ "--stop": i / last } as CSSProperties} />)}
        <b />
      </div>
    </div>
  )
}

/** A row that opens to show more. */
export function Fold({ title, summary, children }: { title: string; summary?: string; children: ReactNode }) {
  const [open, setOpen] = useState(false)
  const id = useId()
  return (
    <div className="fold" data-open={open || undefined}>
      <button type="button" className="row press" aria-expanded={open} aria-controls={id} onClick={() => setOpen(!open)}>
        <RowBody title={title} summary={summary} end={<span className="strong fold-arrow"><Icon name="next" /></span>} />
      </button>
      <div className="fold-room" id={id} inert={!open}><div>{children}</div></div>
    </div>
  )
}

// Buttons, tabs and fields

type ButtonLook = "filled" | "light" | "outline"
export const buttonClass = (look: ButtonLook = "filled", small = false) => `button ${look} ${small ? "small" : ""}`
export function Button({ look, small, className = "", ...rest }: { look?: ButtonLook; small?: boolean } & ComponentProps<"button">) {
  return <button type="button" className={`${buttonClass(look, small)} ${className}`} {...rest} />
}

/** Separate capsules. */
export function Tabs({ names, selected, onSelect, label }: { names: string[]; selected: number; onSelect: (at: number) => void; label: string }) {
  const turn = (event: KeyboardEvent<HTMLDivElement>) => {
    const by = { ArrowLeft: -1, ArrowRight: 1 }[event.key]
    if (!by) return
    event.preventDefault()
    const to = (selected + by + names.length) % names.length
    onSelect(to)
    ;(event.currentTarget.children[to] as HTMLElement).focus()
  }
  return (
    <div className="tabs" role="tablist" aria-label={label} data-count={names.length} onKeyDown={turn}>
      {names.map((name, i) => (
        <button key={name} type="button" role="tab" aria-selected={i === selected} tabIndex={i === selected ? 0 : -1} onClick={() => onSelect(i)}>{name}</button>
      ))}
    </div>
  )
}

/** Names with a short line that slides below the chosen one. The end that leads goes first, so the line grows on its way. */
export function SlideTabs({ items, selected, label }: { items: { name: string; link: (props: { className: string; children: ReactNode; "aria-current"?: "page" }) => ReactNode }[]; selected: number; label: string }) {
  const strip = useRef<HTMLElement>(null)
  const line = useRef<HTMLSpanElement>(null)
  const before = useRef(-1)
  useEarly(() => {
    const place = () => {
      const tab = strip.current?.querySelectorAll<HTMLElement>(".slide-tab")[selected]
      if (!tab || !line.current) { if (line.current) line.current.style.opacity = "0"; return }
      const middle = tab.offsetLeft + tab.offsetWidth / 2
      line.current.style.opacity = "1"
      line.current.dataset.way = before.current < 0 ? "none" : before.current < selected ? "right" : "left"
      line.current.style.left = `${middle - 5}px`
      line.current.style.right = `${strip.current!.offsetWidth - middle - 5}px`
      before.current = selected
    }
    place()
    const size = new ResizeObserver(() => { before.current = -1; place() })
    size.observe(strip.current!)
    return () => size.disconnect()
  }, [selected])
  return (
    <nav ref={strip} className="slide-tabs" aria-label={label}>
      {items.map(({ name, link: Link }, i) => <Link key={name} className="slide-tab" aria-current={i === selected ? "page" : undefined}>{name}</Link>)}
      <span ref={line} className="slide-line" />
    </nav>
  )
}

export function Search({ value, onChange, placeholder, clear }: { value: string; onChange: (to: string) => void; placeholder: string; clear: string }) {
  const field = useRef<HTMLInputElement>(null)
  return (
    <div className="search">
      <Icon name="search" size={16} />
      <input ref={field} type="search" value={value} placeholder={placeholder} aria-label={placeholder} enterKeyHint="search" onChange={(event) => onChange(event.target.value)} />
      {value && <button type="button" className="search-clear" aria-label={clear} onClick={() => { onChange(""); field.current?.focus() }}><span><Icon name="clear" size={10} /></span></button>}
    </div>
  )
}

// Menus, panels and messages

/** Keeps what closes on the page until its motion has ended. */
function usePresence(show: boolean, time: number) {
  const [there, setThere] = useState(show)
  useEffect(() => {
    if (show) { setThere(true); return }
    const slow = Number(getComputedStyle(document.documentElement).getPropertyValue("--slow")) || 1
    const wait = setTimeout(() => setThere(false), time * slow)
    return () => clearTimeout(wait)
  }, [show, time])
  return show || there
}

export type MenuItem = { text: string; href?: string; onClick?: () => void }

/** The menu behind the three dots. It grows out of its upper outer corner. */
export function Menu({ label, items }: { label: string; items: MenuItem[] }) {
  const [open, setOpen] = useState(false)
  const there = usePresence(open, 200)
  const box = useRef<HTMLDivElement>(null)
  const dots = useRef<HTMLButtonElement>(null)
  useEffect(() => {
    if (!open) return
    box.current?.querySelector<HTMLElement>("[role=menuitem]")?.focus({ preventScroll: true })
    const away = (event: Event) => { if (!box.current?.contains(event.target as Node) && !dots.current?.contains(event.target as Node)) setOpen(false) }
    addEventListener("pointerdown", away)
    return () => removeEventListener("pointerdown", away)
  }, [open])
  const keys = (event: KeyboardEvent) => {
    const all = [...box.current!.querySelectorAll<HTMLElement>("[role=menuitem]")]
    const at = all.indexOf(document.activeElement as HTMLElement)
    const to = { ArrowDown: at + 1, ArrowUp: at - 1, Home: 0, End: all.length - 1 }[event.key]
    if (to !== undefined) { event.preventDefault(); all.at(to % all.length)?.focus() }
    if (event.key === "Escape") { setOpen(false); dots.current?.focus() }
    if (event.key === "Tab") setOpen(false)
  }
  return (
    <div className="menu-place">
      <button ref={dots} type="button" className="bar-icon" aria-label={label} aria-haspopup="menu" aria-expanded={open} onClick={() => setOpen(!open)}><Icon name="more" /></button>
      {there && (
        <div ref={box} className="menu" role="menu" aria-label={label} data-open={open || undefined} onKeyDown={keys}>
          {items.map(({ text, href, onClick }) => href
            ? <a key={text} role="menuitem" tabIndex={-1} className="press" href={href} onClick={() => setOpen(false)}>{text}</a>
            : <button key={text} type="button" role="menuitem" tabIndex={-1} className="press" onClick={() => { setOpen(false); dots.current?.focus(); onClick?.() }}>{text}</button>)}
        </div>
      )}
    </div>
  )
}

/** A floating panel at the foot of the screen. Tall ones take a little longer to arrive. */
export function Sheet({ show, title, gap = 24, onDismiss, children }: { show: boolean; title: string; gap?: number; onDismiss: () => void; children: ReactNode }) {
  const dialog = useRef<HTMLDialogElement>(null)
  const opener = useRef<HTMLElement | null>(null)
  const there = usePresence(show, 300)
  useEffect(() => {
    // Once the panel is gone, the keyboard goes on where it was before
    if (there) return
    opener.current?.focus({ preventScroll: true })
    opener.current = null
  }, [there])
  useEffect(() => {
    const it = dialog.current
    if (!there || !it) return
    opener.current ??= document.activeElement as HTMLElement | null
    if (!it.open) it.showModal()
    const part = it.offsetHeight / innerHeight
    it.style.setProperty("--more", part < 0.33 ? "0ms" : part < 0.65 ? "50ms" : "100ms")
  }, [there])
  useEffect(() => { if (there) dialog.current?.toggleAttribute("data-open", show) }, [show, there])
  if (!there) return null
  return (
    <dialog ref={dialog} className="sheet" aria-label={title} onCancel={(event) => { event.preventDefault(); onDismiss() }}
      onClick={(event) => { if (event.target === dialog.current) onDismiss() }}>
      <div className="sheet-body">
        <h2 style={{ paddingBottom: gap }}>{title}</h2>
        {children}
      </div>
    </dialog>
  )
}
export const SheetText = ({ children }: { children: ReactNode }) => <p className="sheet-text">{children}</p>
export function Answers({ cancel, ok, onCancel, onOk }: { cancel: string; ok: string; onCancel: () => void; onOk: () => void }) {
  return (
    <div className="answers">
      <button type="button" className="panel-button press" onClick={onCancel}>{cancel}</button>
      <button type="button" className="panel-button press primary" onClick={onOk}>{ok}</button>
    </div>
  )
}

/** The one message that shows at a time. One that is done stands in the middle, with a tick. */
export function Toasts() {
  const note = useNote()
  const last = useRef(note)
  if (note) last.current = note
  const there = usePresence(!!note, note?.done || last.current?.done ? 500 : 150)
  const shown = note ?? last.current
  return (
    <div role="status" aria-live="polite">
      {there && shown && (
        <div key={shown.id} className={shown.done ? "toast done" : "toast"} data-open={note ? "" : undefined}>
          {shown.done && <span className="toast-tick"><Icon name="tick" size={30} /></span>}
          <span>{shown.text}</span>
        </div>
      )}
    </div>
  )
}

/** A bubble that points down at what it explains. */
export function Tip({ show, text, close, onDismiss }: { show: boolean; text: string; close: string; onDismiss: () => void }) {
  const there = usePresence(show, 120)
  if (!there) return null
  return (
    <div className="tip" role="status" data-open={show || undefined}>
      <span>{text}</span><i />
      <button type="button" aria-label={close} onClick={onDismiss}><Icon name="clear" size={16} /></button>
    </div>
  )
}
