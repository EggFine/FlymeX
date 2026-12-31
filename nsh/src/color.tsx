import { Canvas, type CanvasRenderingContext2D, computed, PanResponder, Scroll, signal, type StyleProp, untracked, View, type ViewRef, type ViewStyle } from "nsh";
import { Button, Slider } from "nsh/base";
import { FlymeText } from "./basics";
import { FlymePanelInput } from "./panel";
import { FlymePickerBar, FlymePickerWindow } from "./picker";
import { focusRing } from "./press";
import { channels, useFlyme } from "./theme";

const two = (part: number) => Math.round(part * 255).toString(16).padStart(2, "0").toUpperCase();

/** The colour of a hue from 0 to 360, a saturation and a brightness from 0 to 1. */
export function hsv(hue: number, saturation: number, light: number): string {
  const part = (n: number) => {
    const k = (n + hue / 60) % 6;
    return light - light * saturation * Math.max(0, Math.min(k, 4 - k, 1));
  };
  return `#${two(part(5))}${two(part(3))}${two(part(1))}`;
}

/** What {@link hsv} was given. Grey has no hue and counts as red. */
export function toHsv(color: string): { hue: number; saturation: number; light: number } {
  const [r, g, b] = channels(color);
  const most = Math.max(r, g, b);
  const span = most - Math.min(r, g, b);
  if (span === 0) return { hue: 0, saturation: 0, light: most / 255 };
  const sixth = most === r ? (g - b) / span : most === g ? 2 + (b - r) / span : 4 + (r - g) / span;
  return { hue: (sixth * 60 + 360) % 360, saturation: span / most, light: most / 255 };
}

/** `#RRGGBB` or `#AARRGGBB`, also without the `#`, as `#RRGGBB` or `#RRGGBBAA`. */
export function parseColorCode(text: string): string | null {
  const digits = text.trim().replace(/^#/, "").toUpperCase();
  if (!/^([0-9A-F]{6}|[0-9A-F]{8})$/.test(digits)) return null;
  if (digits.length === 6) return `#${digits}`;
  const alpha = digits.slice(0, 2);
  return `#${digits.slice(2)}${alpha === "FF" ? "" : alpha}`;
}

/** As it is written in Flyme, with the alpha in front. */
export function formatColorCode(color: string): string {
  const digits = color.slice(1).toUpperCase();
  if (digits.length !== 8 || digits.endsWith("FF")) return `#${digits.slice(0, 6)}`;
  return `#${digits.slice(6)}${digits.slice(0, 6)}`;
}

const same = (a: string | null | undefined, b: string) => !!a && formatColorCode(a) === formatColorCode(b);

/** The colours of ColorPickerPreference. */
const Swatches = ["#FFFFFF", "#FF5757", "#FF833E", "#FFF066", "#F051E0", "#ABF137", "#59E742", "#50F0F2", "#26CBFF", "#C13DFF"];

/** All hues, round to the first one. */
export const FlymeHues: readonly string[] = Array.from({ length: 25 }, (_, i) => hsv((i * 15) % 360, 1, 1));

export interface FlymeColorItemProps {
  title: string;
  value: string | null;
  /** Comes first among the swatches. */
  defaultValue?: string;
  style?: StyleProp<ViewStyle>;
  onConfirm: (color: string) => void;
}

/** The swatches lie on the card itself and work at a touch. The last one opens the wheel for any other colour. */
export function FlymeColorItem(props: FlymeColorItemProps) {
  const f = useFlyme();
  const custom = signal(false);
  const swatches = computed(() => {
    const all = props.defaultValue ? [props.defaultValue, ...Swatches] : Swatches;
    return all.filter((it, i) => all.findIndex((other) => same(other, it)) === i).slice(0, 9);
  });
  const row = (from: number) => (
    <View style={{ flexDirection: "row", justifyContent: "space-between" }}>
      <Each of={[0, 1, 2, 3, 4].map((i) => swatches()[from + i] ?? null)} key={(_, i) => i}>
        {(color) => (
          <Swatch
            color={color()}
            selected={color() ? same(props.value, color()!) : !!props.value && !swatches().some((it) => same(props.value, it))}
            name={color() ? formatColorCode(color()!) : f.texts().customColor}
            onPress={() => (color() ? props.onConfirm(color()!) : custom.set(true))}
          />
        )}
      </Each>
    </View>
  );
  return (
    <View style={[{ padding: 16 }, f.rowStyle(props.title), props.style]}>
      <FlymeText text={props.title} color={f.colors().primaryText} size={17} line={22} medium />
      <View style={{ marginTop: 16, marginBottom: 4, gap: 24 }}>
        {row(0)}
        {row(5)}
      </View>
      <FlymeColorWindow
        show={custom()}
        title={props.title}
        start={props.value ?? "#FFFFFF"}
        onDismiss={() => custom.set(false)}
        onConfirm={(color) => props.onConfirm(color)}
      />
    </View>
  );
}

const disc = (cx: CanvasRenderingContext2D, x: number, y: number, radius: number) => {
  cx.beginPath();
  cx.arc(x, y, radius, 0, Math.PI * 2);
};

function Swatch(props: { color: string | null; selected: boolean; name: string; onPress: () => void }) {
  const f = useFlyme();
  return (
    <Button
      role="radio"
      accessibilityLabel={props.name}
      accessibilityState={{ checked: props.selected }}
      style={{ width: 44, height: 44, borderRadius: 22 }}
      focusVisibleStyle={focusRing(f.colors().accent, 1)}
      onPress={() => props.onPress()}
    >
      <Canvas
        style={{ width: 44, height: 44, pointerEvents: "none" }}
        draw={(cx) => {
          if (props.color) cx.fillStyle = props.color;
          else {
            const hues = cx.createConicGradient(0, 22, 22);
            FlymeHues.forEach((hue, i) => hues.addColorStop(i / 24, hue));
            cx.fillStyle = hues;
          }
          disc(cx, 22, 22, 18);
          cx.fill();
          cx.strokeStyle = props.selected ? "#1368FB" : f.colors().isDark ? "#FFFFFF0F" : "#00000008";
          cx.lineWidth = 2;
          disc(cx, 22, 22, 21);
          cx.stroke();
        }}
      />
    </Button>
  );
}

export interface FlymeColorWindowProps {
  show: boolean;
  title: string;
  start: string;
  onDismiss: () => void;
  onConfirm: (color: string) => void;
}

/** The wheel with the code of the colour below it. */
export function FlymeColorWindow(props: FlymeColorWindowProps) {
  return (
    <FlymePickerWindow show={props.show} label={props.title} onDismiss={() => props.onDismiss()}>
      <ColorWheel
        title={props.title}
        start={props.start}
        onCancel={() => props.onDismiss()}
        onConfirm={(color) => {
          props.onDismiss();
          props.onConfirm(color);
        }}
      />
    </FlymePickerWindow>
  );
}

/** FlymePalettePopupActivity: a ring of hues, below it saturation and brightness. */
function ColorWheel(props: { title: string; start: string; onCancel: () => void; onConfirm: (color: string) => void }) {
  const f = useFlyme();
  const start = untracked(() => props.start);
  const first = toHsv(start);
  const hue = signal(first.hue);
  const saturation = signal(first.saturation);
  const light = signal(first.light);
  const color = () => hsv(hue(), saturation(), light());
  const text = signal(formatColorCode(untracked(color)));
  const valid = () => parseColorCode(text()) !== null;
  const moved = () => text.set(formatColorCode(untracked(color)));
  let ring: ViewRef | undefined;
  let middle: { x: number; y: number } | undefined;
  const turn = (x: number, y: number) => {
    if (!middle) return;
    hue.set(((Math.atan2(y - middle.y, x - middle.x) * 180) / Math.PI + 360) % 360);
    moved();
  };
  const touch = PanResponder.create({
    // Only the ring itself takes the finger
    onStartShouldSetPanResponder: (e) => Math.abs(Math.hypot(e.locationX - 108, e.locationY - 108) - 88) <= 20,
    onPanResponderTerminationRequest: () => false,
    onPanResponderGrant: (_, g) => {
      const { x0, y0 } = g;
      ring?.measure().then((m) => {
        if (!m) return;
        middle = { x: m.pagePosition.x + 108, y: m.pagePosition.y + 108 };
        turn(x0, y0);
      });
    },
    onPanResponderMove: (_, g) => turn(g.moveX, g.moveY),
  });
  const step = (by: number) => {
    hue.set((hue() + by + 360) % 360);
    moved();
  };
  return (
    <View style={{ flex: 1 }}>
      <FlymePickerBar
        title={props.title}
        disabled={!valid()}
        onCancel={() => props.onCancel()}
        onConfirm={() => {
          const chosen = parseColorCode(text());
          if (chosen) props.onConfirm(chosen);
        }}
      />
      <Scroll style={{ flex: 1 }} keyboardShouldPersistTaps="handled" contentStyle={{ paddingHorizontal: 20, paddingBottom: 48 }}>
        <View
          ref={(node) => (ring = node)}
          testID="flyme-hue"
          role="adjustable"
          focusable
          accessibilityLabel={f.texts().hue}
          accessibilityValue={{ min: 0, max: 359, now: Math.round(hue()) }}
          accessibilityActions={[{ name: "increment" }, { name: "decrement" }]}
          onAccessibilityAction={({ actionName }) => step(actionName === "increment" ? 5 : -5)}
          onKeyDown={({ key }) => {
            const by = { ArrowRight: 5, ArrowUp: 5, ArrowLeft: -5, ArrowDown: -5 }[key];
            if (by) step(by);
          }}
          focusVisibleStyle={focusRing(f.colors().accent, 0)}
          {...touch.panHandlers}
          style={{ width: 216, height: 216, borderRadius: 108, alignSelf: "center" }}
        >
          <Canvas
            style={{ width: 216, height: 216, pointerEvents: "none" }}
            draw={(cx) => {
              const hues = cx.createConicGradient(0, 108, 108);
              FlymeHues.forEach((it, i) => hues.addColorStop(i / 24, it));
              cx.strokeStyle = hues;
              cx.lineWidth = 40;
              disc(cx, 108, 108, 88);
              cx.stroke();
              cx.fillStyle = color();
              disc(cx, 108, 108, 45);
              cx.fill();
              cx.strokeStyle = f.colors().divider;
              cx.lineWidth = 1;
              disc(cx, 108, 108, 45);
              cx.stroke();
              const angle = (hue() * Math.PI) / 180;
              cx.strokeStyle = "#FFFFFF";
              cx.lineWidth = 4;
              disc(cx, 108 + Math.cos(angle) * 88, 108 + Math.sin(angle) * 88, 14);
              cx.stroke();
            }}
          />
        </View>
        <View style={{ height: 24 }} />
        <FlymeColorBar
          name={f.texts().saturation}
          value={saturation()}
          colors={["#FFFFFF", hsv(hue(), 1, 1)]}
          onValueChange={(value) => {
            saturation.set(value);
            moved();
          }}
        />
        <View style={{ height: 20 }} />
        <FlymeColorBar
          name={f.texts().brightness}
          value={1 - light()}
          colors={["#FFFFFF", "#000000"]}
          fallsOff
          onValueChange={(value) => {
            light.set(1 - value);
            moved();
          }}
        />
        <View style={{ height: 32 }} />
        <FlymePanelInput
          testID="flyme-color-code"
          value={text()}
          label={f.texts().colorCode}
          placeholder={f.texts().colorCode}
          autoCapitalize="characters"
          autoCorrect={false}
          returnKeyType="done"
          error={valid() ? undefined : f.texts().invalidColorCode(formatColorCode(start))}
          onValueChange={(next) => {
            text.set(next);
            const code = parseColorCode(next);
            if (!code) return;
            const it = toHsv(code);
            if (it.saturation > 0 && it.light > 0) hue.set(it.hue);
            saturation.set(it.saturation);
            light.set(it.light);
          }}
        />
      </Scroll>
    </View>
  );
}

export interface FlymeColorBarProps {
  name: string;
  /** From 0 to 1. */
  value: number;
  /** From one end to the other. */
  colors: readonly string[];
  height?: number;
  /** It starts with the most of what its name says. */
  fallsOff?: boolean;
  style?: StyleProp<ViewStyle>;
  onValueChange: (value: number) => void;
  /** Follows when the finger leaves. */
  onFinish?: (value: number) => void;
}

/** The solid ends of a bar. */
const Cap = 0.06;

/** A bar of colours to choose along. */
export function FlymeColorBar(props: FlymeColorBarProps) {
  const f = useFlyme();
  const height = () => props.height ?? 40;
  const width = signal(0);
  // How much there is of what the name says, which is what the slider and a screen reader go by
  const much = (value: number) => (props.fallsOff ? 1 - value : value);
  return (
    <View style={[{ height: height(), direction: "ltr" }, props.style]} onLayout={({ bounds }) => width.set(bounds.size.width)}>
      <Canvas
        style={{ position: "absolute", left: 0, right: 0, top: 0, bottom: 0, pointerEvents: "none" }}
        draw={(cx, { width: wide, height: high }) => {
          const colors = cx.createLinearGradient(wide * Cap, 0, wide * (1 - Cap), 0);
          props.colors.forEach((it, i) => colors.addColorStop(i / Math.max(props.colors.length - 1, 1), it));
          cx.fillStyle = colors;
          cx.beginPath();
          cx.roundRect(0, 0, wide, high, high / 2);
          cx.fill();
          const x = wide * (Cap + (1 - 2 * Cap) * Math.min(Math.max(props.value, 0), 1));
          const circle = (radius: number, line: number, color: string) => {
            cx.strokeStyle = color;
            cx.lineWidth = line;
            disc(cx, x, high / 2, radius);
            cx.stroke();
          };
          circle(14, 4, "#FFFFFF");
          circle(16, 1, f.colors().divider);
          circle(12, 1, f.colors().divider);
          cx.beginPath();
          cx.roundRect(1, 1, wide - 2, high - 2, high / 2 - 1);
          cx.stroke();
        }}
      />
      {/* One that falls off has its most on the left, as a slider that runs from the right */}
      <View style={{ direction: props.fallsOff ? "rtl" : "ltr" }}>
        <Slider
          value={much(props.value)}
          min={0}
          max={1}
          step={0}
          accessibilityLabel={`${props.name}, ${Math.round(much(props.value) * 100)}%`}
          onChange={({ value }) => props.onValueChange(much(value as number))}
          onChangeEnd={({ value }) => props.onFinish?.(much(value as number))}
          trackStyle={{ height: height(), justifyContent: "center", paddingHorizontal: width() * Cap }}
          indicatorStyle={{ height: 28 }}
          thumbClass="focus-visible:outline-2 focus-visible:outline-offset-2"
          thumbStyle={{ width: 32, height: 32, borderRadius: 16, outlineColor: f.colors().accent }}
        />
      </View>
    </View>
  );
}
