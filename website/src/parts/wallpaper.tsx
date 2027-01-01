import { CHEVRONS } from "@/flyme/icons"

/** The mark of FlymeX as a wallpaper: the two chevrons come in from both sides and hook into each other. */
export function Wallpaper() {
  const line = { fill: "none", strokeWidth: 14.4, strokeLinecap: "round", strokeLinejoin: "round" } as const
  return (
    <svg className="wallpaper" viewBox="0 0 108 60" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      <defs>
        <linearGradient id="w-back" gradientUnits="userSpaceOnUse" x1="52" x2="76" y1="31" y2="77">
          <stop className="w-b1" /><stop className="w-b2" offset="1" />
        </linearGradient>
        <linearGradient id="w-front" gradientUnits="userSpaceOnUse" x1="34" x2="60" y1="31" y2="77">
          <stop className="w-f1" /><stop className="w-f2" offset="1" />
        </linearGradient>
        <filter id="w-shade" filterUnits="userSpaceOnUse" x="0" y="0" width="108" height="108"><feGaussianBlur stdDeviation="2.4" /></filter>
      </defs>
      <g transform="translate(-52 -78) scale(2.1)">
        <g className="w-back">
          <path d={CHEVRONS.back} stroke="#00308f" opacity=".35" filter="url(#w-shade)" {...line} />
          <path d={CHEVRONS.back} stroke="url(#w-back)" {...line} />
        </g>
        <g className="w-front">
          <path d={CHEVRONS.front} stroke="#002a8a" opacity=".5" filter="url(#w-shade)" {...line} />
          <path d={CHEVRONS.front} stroke="url(#w-front)" {...line} />
        </g>
      </g>
    </svg>
  )
}
