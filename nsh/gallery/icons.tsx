import { Canvas, Path2D } from "nsh";
import { type FlymeGlyph, useFlyme } from "flymex";

/** Icons of the examples, in lines of 2 points like those of the library. */
const icon = (path: string): FlymeGlyph => ({ path, stroke: 2 });
const box = (left: number, top: number, right: number, bottom: number) => `M${left} ${top}H${right}V${bottom}H${left}Z`;
const circle = (x: number, y: number, r: number) => `M${x - r} ${y}a${r} ${r} 0 1 1 ${2 * r} 0a${r} ${r} 0 1 1 ${-2 * r} 0Z`;

export const Download = icon("M12 3.5V15.5M6.5 10L12 15.5L17.5 10M4.5 20H19.5");
export const Mail = icon(`${box(3, 5.5, 21, 18.5)}M3 6.5L12 13L21 6.5`);
export const Folder = icon("M3 5H9.5L12 8H21V19H3Z");
export const Photo = icon(`${box(3, 4, 21, 20)}${circle(8.5, 9.5, 1.5)}M4 18L14.5 11.5L21 16.5`);
export const Saved = icon("M6 3.5H18V20L12 15.5L6 20Z");
export const Person = icon(`${circle(12, 8, 4)}M4 20.5C5 12.5 19 12.5 20 20.5`);
export const Share = icon("M12 15V4M7.5 8L12 3.7L16.5 8M4 13V20H20V13");
export const Rename = icon("M4 20V15.5L15.5 4L20 8.5L8.5 20Z");
export const Bin = icon(`M3 6H21M9 5V3H15V5${box(5.5, 6, 18.5, 20.5)}`);

export function Icon(props: { icon: FlymeGlyph; size?: number; color?: string }) {
  const f = useFlyme();
  const size = props.size ?? 24;
  return (
    <Canvas
      style={{ width: size, height: size, pointerEvents: "none" }}
      draw={(cx) => {
        cx.scale(size / 24, size / 24);
        cx.strokeStyle = props.color ?? f.colors().primaryText;
        cx.lineWidth = props.icon.stroke ?? 2;
        cx.stroke(new Path2D(props.icon.path));
      }}
    />
  );
}
