// The motion of the library is made of springs, which CSS only knows as a list of points.

const points = (at: (t: number) => number, count: number) =>
  `linear(${Array.from({ length: count + 1 }, (_, i) => (i === count ? 1 : +at(i / count).toFixed(4))).join(", ")})`

/** The spring of Compose for a way of 1 without a speed at the start, until less than a thousandth is left. */
export function spring(damping: number, stiffness: number) {
  const own = Math.sqrt(stiffness)
  const turn = own * Math.sqrt(1 - damping * damping)
  const time = Math.log(1000) / (damping * own)
  const at = (t: number) => {
    const s = t * time
    return 1 - Math.exp(-damping * own * s) * (Math.cos(turn * s) + ((damping * own) / turn) * Math.sin(turn * s))
  }
  return { time: Math.round(time * 1000), ease: points(at, 30) }
}

/** The curve with which FlymeMenu grows, see FlymeMenu.kt. */
export const swing = () =>
  points((t) => (t <= 0 ? 0 : 1 + 2 ** (-10 * t) * Math.sin(((t - 1.04 / 4) * 2 * Math.PI) / 1.04)), 30)
