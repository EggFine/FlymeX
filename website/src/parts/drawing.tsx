// Drawings with the sizes of the library. One unit is one dp.
import { useState } from "react"
import { useSay } from "@/say"

/** A dimension line between two points on one axis, with its length in the middle. */
function Size({ x, y, long, down = false, side = 1, unit = 1 }: { x: number; y: number; long: number; down?: boolean; side?: 1 | -1; unit?: number }) {
  const end = 2 * unit
  return (
    <g className="size" transform={`translate(${x} ${y})`}>
      <path d={down ? `M0 0V${long}M${-end} 0H${end}M${-end} ${long}H${end}` : `M0 0H${long}M0 ${-end}V${end}M${long} ${-end}V${end}`} />
      {down ? <text x={side * 4 * unit} y={long / 2} dominantBaseline="central" textAnchor={side > 0 ? "start" : "end"}>{long}</text>
        : <text x={long / 2} y={side * 6 * unit + side * 2 * (unit === 1 ? 1 : 0)} dominantBaseline="central" textAnchor="middle">{long}</text>}
    </g>
  )
}

export function SwitchDrawing() {
  const say = useSay()
  const [on, setOn] = useState(true)
  return (
    <svg className="drawing" viewBox="-12 -12 66 48">
      <g role="switch" aria-checked={on} aria-label={say("开关", "Switch")} tabIndex={0} className="big-switch" onClick={() => setOn(!on)}
        onKeyDown={(event) => { if (event.key === " " || event.key === "Enter") { event.preventDefault(); setOn(!on) } }}>
        <rect width="40" height="22" rx="11" />
        <circle cx="11" cy="11" r="7" />
      </g>
      <g className="thin" pointerEvents="none">
        <Size x={0} y={-5} long={40} side={-1} unit={0.5} />
        <Size x={46} y={0} long={22} down unit={0.5} />
        <Size x={11} y={27} long={18} unit={0.5} />
        <path className="guide" d="M11 11V25M29 11V25" />
        <Size x={-5} y={4} long={14} down side={-1} unit={0.5} />
      </g>
    </svg>
  )
}

export function RowDrawing() {
  const say = useSay()
  return (
    <svg className="drawing" viewBox="-26 -18 348 148">
      <rect width="296" height="90" rx="10" className="card" />
      <rect x="0" y="8" width="296" height="74" className="tint" />
      <text x="16" y="40" className="title">{say("铃声", "Ringtone")}</text>
      <text x="16" y="62" className="summary">{say("默认", "Default")}</text>
      <path d="M264.4 39l5.6 6-5.6 6" className="arrow" />
      <Size x={0} y={-7} long={16} side={-1} />
      <Size x={-8} y={8} long={74} down side={-1} />
      <Size x={306} y={0} long={8} down />
      <Size x={256} y={102} long={24} />
      <Size x={280} y={102} long={16} />
      <path className="guide" d="M16 -5V86M256 30V100M280 30V100" />
      <path className="corner" d="M0 80A10 10 0 0 0 10 90" />
      <text x="2" y="104" className="note">{say("圆角 10", "Radius 10")}</text>
    </svg>
  )
}

export function ButtonDrawing() {
  const say = useSay()
  return (
    <svg className="drawing" viewBox="-30 -22 260 116">
      <rect width="180" height="48" rx="12" className="accent" />
      <text x="90" y="25" className="on-accent" textAnchor="middle" dominantBaseline="central">{say("保存", "Save")}</text>
      <rect x="4.5" y="1.2" width="171" height="45.6" rx="11.4" className="pressed" />
      <Size x={-9} y={0} long={48} down side={-1} />
      <path className="corner" d="M168 0A12 12 0 0 1 180 12" />
      <text x="184" y="-6" className="note">{say("圆角 12", "Radius 12")}</text>
      <text x="0" y="-9" className="note">{say("按住时缩小到 95%", "95% of its size while held")}</text>
      <rect x="0" y="64" width="62" height="26" rx="13" className="soft" />
      <text x="31" y="77.5" className="on-soft" textAnchor="middle" dominantBaseline="central">{say("安装", "Install")}</text>
      <Size x={70} y={64} long={26} down />
    </svg>
  )
}

export function PanelDrawing() {
  const say = useSay()
  return (
    <svg className="drawing" viewBox="-22 -8 404 232">
      <path d="M0 0H360V214H0Z" className="screen-ground" />
      <rect x="18" y="26" width="324" height="170" rx="16" className="card" />
      <text x="180" y="79" className="heading" textAnchor="middle">{say("删除这张壁纸？", "Delete this wallpaper?")}</text>
      <rect x="42" y="124" width="132" height="48" rx="8" className="quiet" />
      <rect x="186" y="124" width="132" height="48" rx="8" className="quiet tinted" />
      <text x="108" y="149" className="answer" textAnchor="middle" dominantBaseline="central">{say("取消", "Cancel")}</text>
      <text x="252" y="149" className="answer" textAnchor="middle" dominantBaseline="central">{say("确定", "OK")}</text>
      <Size x={0} y={205} long={18} side={-1} />
      <Size x={180} y={26} long={38} down />
      <Size x={174} y={114} long={12} side={-1} />
      <Size x={30} y={124} long={48} down side={-1} />
      <Size x={180} y={172} long={24} down />
      <path className="corner" d="M326 26A16 16 0 0 1 342 42" />
      <text x="336" y="18" className="note" textAnchor="end">{say("圆角 16", "Radius 16")}</text>
    </svg>
  )
}
