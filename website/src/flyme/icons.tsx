// The icons of FlymeBasics.kt, drawn by the same rules: even lines, cut off flat, with corners that are only slightly round.
type Point = [x: number, y: number]
const pairs = (xy: number[]): Point[] => xy.flatMap((x, i) => (i % 2 ? [] : [[x, xy[i + 1]] as Point]))
const n = (value: number) => +value.toFixed(2)

/** The area between the points, with every corner rounded over the length `round`. */
function area(round: number, points: Point[]) {
  const towards = ([x, y]: Point, [a, b]: Point): Point => {
    const long = round / Math.hypot(a - x, b - y)
    return [x + (a - x) * long, y + (b - y) * long]
  }
  return points.map((at, i) => {
    const start = towards(at, points.at(i - 1)!)
    const end = towards(at, points[(i + 1) % points.length])
    return `${i ? "L" : "M"}${n(start[0])} ${n(start[1])}Q${n(at[0])} ${n(at[1])} ${n(end[0])} ${n(end[1])}`
  }).join("") + "Z"
}

/** A line through two or three points, given as x and y in turn. */
function line(width: number, ...xy: number[]) {
  const points = pairs(xy)
  const sides = points.slice(1).map(([x, y], i): Point => {
    const [a, b] = points[i]
    const long = Math.hypot(x - a, y - b)
    return [((y - b) / long) * (width / 2), (-(x - a) / long) * (width / 2)]
  })
  const edge = points.map((_, i): Point => {
    const before = sides[Math.max(i - 1, 0)]
    const after = sides[Math.min(i, sides.length - 1)]
    const both: Point = [before[0] + after[0], before[1] + after[1]]
    const scale = (width * width) / 2 / (both[0] ** 2 + both[1] ** 2)
    return [both[0] * scale, both[1] * scale]
  })
  const along = points.map(([x, y], i): Point => [x + edge[i][0], y + edge[i][1]])
  const back = points.map(([x, y], i): Point => [x - edge[i][0], y - edge[i][1]]).reverse()
  return area(width * 0.28, [...along, ...back])
}

function ring(x: number, y: number, outer: number, inner = 0) {
  const circle = (r: number, turn: 0 | 1) => `M${n(x + r)} ${y}a${r} ${r} 0 1 ${turn} ${n(-2 * r)} 0a${r} ${r} 0 1 ${turn} ${n(2 * r)} 0Z`
  return circle(outer, 1) + (inner ? circle(inner, 0) : "")
}

const paths = {
  back: line(2, 15.2, 3.7, 7, 12, 15.2, 20.3),
  next: line(1.6, 12.4, 6, 18, 12, 12.4, 18),
  choice: area(0.6, pairs([10.2, 9.3, 18.8, 9.3, 14.5, 14.5])),
  chosen: line(2.3, 5.4, 11.4, 9.7, 15.7, 18.9, 6.5),
  search: ring(10.4, 10.4, 7.9, 5.9) + line(2.2, 15.2, 15.2, 20.6, 20.6),
  clear: line(2.2, 5, 5, 19, 19) + line(2.2, 19, 5, 5, 19),
  more: [5, 12, 19].map((y) => ring(6, y, 2)).join(""),
  tick: line(2.1, 6.9, 11.9, 10.3, 15.3, 17.1, 8.5),
}

/** Those of the bottom bar are lines of 2 dp, as in the gallery. */
const lines = {
  home: "M3.5 10.5 12 3.8l8.5 6.7V20h-17ZM9.5 20v-6h5v6",
  parts: "M4 4h6.5v6.5H4ZM13.5 4H20v6.5h-6.5ZM4 13.5h6.5V20H4ZM13.5 13.5H20V20h-6.5Z",
  setup: "M8.5 6 2.8 12l5.7 6M15.5 6l5.7 6-5.7 6",
  download: "M12 3.5v11.8M6.8 10.5l5.2 5.2 5.2-5.2M4 20h16",
}

export type IconName = keyof typeof paths | keyof typeof lines

export function Icon({ name, size = 24 }: { name: IconName; size?: number }) {
  const wide = name === "more" ? 12 : 24
  return (
    <svg className="icon" width={(size * wide) / 24} height={size} viewBox={`0 0 ${wide} 24`} aria-hidden="true">
      {name in paths
        ? <path d={paths[name as keyof typeof paths]} fill="currentColor" />
        : <path d={lines[name as keyof typeof lines]} fill="none" stroke="currentColor" strokeWidth="2" />}
    </svg>
  )
}

/** The mark of FlymeX: two chevrons that hook into each other, see LauncherIcon.kt. */
export const CHEVRONS = { back: "M68.25 38.3 52.55 54 68.25 69.7", front: "M39.75 38.3 55.45 54 39.75 69.7" }

export function Mark({ size = 28, id }: { size?: number; id: string }) {
  const fall = (name: string, colors: string[]) => (
    <linearGradient id={`${id}-${name}`} gradientUnits="userSpaceOnUse" x1="0" x2="0" y1="31.1" y2="76.9">
      {colors.map((color, i) => <stop key={color} offset={i / 2} stopColor={color} />)}
    </linearGradient>
  )
  const stroke = { fill: "none", strokeWidth: 14.4, strokeLinecap: "round", strokeLinejoin: "round" } as const
  return (
    <svg width={size} height={size} viewBox="30 30 48 48" aria-hidden="true">
      <defs>{fall("b", ["#14beff", "#00d2f6", "#00ece2"])}{fall("f", ["#5ab2ff", "#2e86ff", "#0f62fa"])}</defs>
      <path className="mark-back" d={CHEVRONS.back} stroke={`url(#${id}-b)`} {...stroke} />
      <path className="mark-front" d={CHEVRONS.front} stroke={`url(#${id}-f)`} {...stroke} />
    </svg>
  )
}
