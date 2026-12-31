import { Canvas, Path2D, type StyleProp, Text, type TextProps, type TextStyle, View, type ViewStyle } from "nsh";
import { useFlyme } from "./theme";

export interface FlymeTextProps extends Omit<TextProps, "style" | "children"> {
  text: string;
  color: string;
  size: number;
  line: number;
  medium?: boolean;
  align?: "left" | "center" | "right";
  lines?: number;
  style?: StyleProp<TextStyle>;
}

/** The type scale of Flyme has no letter spacing at all. */
export function FlymeText(props: FlymeTextProps) {
  return (
    <Text
      role={props.role}
      accessibilityLevel={props.accessibilityLevel}
      accessibilityElementsHidden={props.accessibilityElementsHidden}
      onTextLayout={props.onTextLayout}
      onLayout={props.onLayout}
      testID={props.testID}
      style={[
        {
          color: props.color,
          fontSize: props.size,
          lineHeight: props.line,
          fontWeight: props.medium ? "500" : "400",
          textAlign: props.align,
          numberOfLines: props.lines,
        },
        props.style,
      ]}
    >
      {props.text}
    </Text>
  );
}

type Point = [number, number];
const n = (value: number) => Math.round(value * 1000) / 1000;

/** The area between the points, given as x and y in turn, with every corner rounded over the length `round`. */
export function area(round: number, ...xy: number[]): string {
  const points: Point[] = [];
  for (let i = 0; i < xy.length; i += 2) points.push([xy[i]!, xy[i + 1]!]);
  const towards = (at: Point, other: Point): Point => {
    const way = Math.hypot(other[0] - at[0], other[1] - at[1]);
    return [at[0] + ((other[0] - at[0]) * round) / way, at[1] + ((other[1] - at[1]) * round) / way];
  };
  const parts = points.map((at, i) => {
    const start = towards(at, points[(i + points.length - 1) % points.length]!);
    const end = towards(at, points[(i + 1) % points.length]!);
    return `${i === 0 ? "M" : "L"}${n(start[0])} ${n(start[1])}Q${n(at[0])} ${n(at[1])} ${n(end[0])} ${n(end[1])}`;
  });
  return `${parts.join("")}Z`;
}

/** A line `width` wide through two or three points, given as x and y in turn. */
export function line(width: number, ...xy: number[]): string {
  const points: Point[] = [];
  for (let i = 0; i < xy.length; i += 2) points.push([xy[i]!, xy[i + 1]!]);
  const sides = points.slice(1).map((to, i): Point => {
    const from = points[i]!;
    const way = Math.hypot(to[0] - from[0], to[1] - from[1]);
    return [(((to[1] - from[1]) / way) * width) / 2, ((-(to[0] - from[0]) / way) * width) / 2];
  });
  // Where the line bends, its edges meet in a point
  const edge = points.map((_, i): Point => {
    const before = sides[Math.max(i - 1, 0)]!;
    const after = sides[Math.min(i, sides.length - 1)]!;
    const both: Point = [before[0] + after[0], before[1] + after[1]];
    const grow = (width * width) / 2 / (both[0] * both[0] + both[1] * both[1]);
    return [both[0] * grow, both[1] * grow];
  });
  const there = points.flatMap((p, i) => [p[0] + edge[i]![0], p[1] + edge[i]![1]]);
  const back = points.flatMap((p, i) => [p[0] - edge[i]![0], p[1] - edge[i]![1]].reverse()).reverse();
  return area(width * 0.28, ...there, ...back);
}

/** A disc, or a ring where there is an `inner` radius. */
export function ring(x: number, y: number, outer: number, inner = 0): string {
  const circle = (r: number, sweep: number) => `M${n(x + r)} ${y}a${r} ${r} 0 1 ${sweep} ${n(-2 * r)} 0a${r} ${r} 0 1 ${sweep} ${n(2 * r)} 0Z`;
  return circle(outer, 1) + (inner > 0 ? circle(inner, 0) : "");
}

/** An icon in one colour, as the path data of an SVG on a field of 24 by 24. */
export interface FlymeGlyph {
  path: string;
  /** The path is a line of this width instead of an area. */
  stroke?: number;
  /** The width of the field, 24 if it is left out. */
  width?: number;
  /** It points along the line, so it turns round where rows run from the right. */
  mirror?: boolean;
}

/**
 * Drawn for this library in the manner of Flyme, none of them comes from the firmware: even lines of about 2 points, cut off flat,
 * with corners that are only slightly round.
 */
export const FlymeIcons = {
  Back: { path: line(2, 15.2, 3.7, 7, 12, 15.2, 20.3), mirror: true },
  /** Behind a row that leads on. */
  Next: { path: line(1.6, 12.4, 6, 18, 12, 12.4, 18), mirror: true },
  /** Behind a row that opens a choice. */
  Choice: { path: area(0.6, 10.2, 9.3, 18.8, 9.3, 14.5, 14.5) },
  /** Behind the chosen line. */
  Chosen: { path: line(2.3, 5.4, 11.4, 9.7, 15.7, 18.9, 6.5) },
  Search: { path: ring(10.4, 10.4, 7.9, 5.9) + line(2.2, 15.2, 15.2, 20.6, 20.6) },
  Clear: { path: line(2.2, 5, 5, 19, 19) + line(2.2, 19, 5, 5, 19) },
  /** Three dots above each other, half as wide as the others. */
  More: { path: ring(6, 5, 2) + ring(6, 12, 2) + ring(6, 19, 2), width: 12 },
  /** Inside a round mark that takes up the whole area. */
  Tick: { path: line(2.1, 6.9, 11.9, 10.3, 15.3, 17.1, 8.5) },
} satisfies Record<string, FlymeGlyph>;

const paths = new Map<string, Path2D>();

/** The same path is only read once. */
export function path(data: string): Path2D {
  let known = paths.get(data);
  if (!known) paths.set(data, (known = new Path2D(data)));
  return known;
}

/** An icon in one colour. It says nothing by itself, the control around it does. */
export function FlymeIcon(props: { icon: FlymeGlyph; tint: string; size?: number; style?: StyleProp<ViewStyle> }) {
  const f = useFlyme();
  return (
    <Canvas
      accessibilityElementsHidden
      style={[{pointerEvents: "none", width: ((props.icon.width ?? 24) * (props.size ?? 24)) / 24, height: props.size ?? 24 }, props.style]}
      draw={(cx, { width, height }) => {
        const unit = height / 24;
        if (props.icon.mirror && f.rtl()) {
          cx.translate(width, 0);
          cx.scale(-1, 1);
        }
        cx.scale(unit, unit);
        const { path: data, stroke } = props.icon;
        if (stroke) {
          cx.strokeStyle = props.tint;
          cx.lineWidth = stroke;
          cx.stroke(path(data));
        } else {
          cx.fillStyle = props.tint;
          cx.fill(path(data));
        }
      }}
    />
  );
}

/** A line of one point across a card or a panel. */
export function FlymeLine(props: { inset?: number }) {
  const f = useFlyme();
  return <View style={{ height: 1, marginHorizontal: props.inset ?? 0, backgroundColor: f.colors().divider }} />;
}
