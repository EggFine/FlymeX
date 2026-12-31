const bend = (a: number, b: number, c: number, d: number, t: number) =>
  a * (1 - t) ** 3 + 3 * b * t * (1 - t) ** 2 + 3 * c * t * t * (1 - t) + d * t ** 3;

/** One corner as two curves, in parts of its radius. */
const Curves = [
  [0, 1.2, 0, 0.73205, 0.1166, 0.4692, 0.29289, 0.29289],
  [0.29289, 0.29289, 0.4692, 0.1166, 0.73205, 0, 1.2, 0],
] as const;

const Corner = Curves.flatMap(([ax, ay, bx, by, cx, cy, dx, dy], half) =>
  Array.from({ length: half ? 12 : 13 }, (_, i) => {
    const t = (half ? i + 1 : i) / 12;
    return [bend(ax, bx, cx, dx, t), bend(ay, by, cy, dy, t)] as const;
  }),
);

const at = (x: number, y: number) => `${Math.round(x * 1e4) / 100}% ${Math.round(y * 1e4) / 100}%`;

/**
 * The shape of icons on the Flyme desktop: a radius of 20 percent, with continuous tangent transitions at each corner.
 * It is the `clipPath` of a square view. The desktops do not clip to a path yet: a `borderRadius` of 22 percent beside it
 * comes close there, and lies outside the shape everywhere else.
 */
export const FlymeIconShape = `polygon(${(
  [
    [0, 0, 1, 0],
    [1, 0, 0, 1],
    [1, 1, -1, 0],
    [0, 1, 0, -1],
  ] as const
)
  .flatMap(([x, y, dx, dy]) => Corner.map(([u, v]) => at(x + 0.2 * (u * dx - v * dy), y + 0.2 * (v * dx + u * dy))))
  .join(", ")})`;
