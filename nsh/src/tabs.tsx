import { Canvas, createAnimatedValue, effect, type ScrollRef, Scroll, signal, type StyleProp, untracked, View, type ViewStyle } from "nsh";
import { Button } from "nsh/base";
import { FlymeText } from "./basics";
import { focusRing } from "./press";
import { useFlyme } from "./theme";

export interface FlymeTabsProps {
  names: readonly string[];
  selected: number;
  onSelect: (index: number) => void;
  style?: StyleProp<ViewStyle>;
}

/** Left and right lead from one tab to the next, as they lie on the screen. */
export const tabKeys = (props: FlymeTabsProps, rtl: () => boolean) => (e: { key: string }) => {
  const by = (e.key === "ArrowRight" ? 1 : e.key === "ArrowLeft" ? -1 : 0) * (rtl() ? -1 : 1);
  const to = props.selected + by;
  if (by && to >= 0 && to < props.names.length) props.onSelect(to);
};

/** AloneTabContainer: separate capsules. Their fill fades over, the text changes at once. */
export function FlymeTabs(props: FlymeTabsProps) {
  const f = useFlyme();
  const side = () => (props.names.length === 2 ? 47 : props.names.length === 3 ? 25 : 20);
  return (
    <View
      role="tablist"
      onKeyDown={tabKeys(props, f.rtl)}
      style={[
        {
          flexDirection: "row",
          alignItems: "center",
          justifyContent: "center",
          gap: 16,
          minHeight: 55,
          paddingHorizontal: 15,
          paddingVertical: 8,
        },
        props.style,
      ]}
    >
      <Each of={props.names}>
        {(name, index) => {
          const on = () => index() === props.selected;
          return (
            <Button
              role="tab"
              selected={on()}
              onPress={() => props.onSelect(index())}
              focusVisibleStyle={focusRing(f.colors().accent, 2)}
              style={{
                flexShrink: 1,
                paddingHorizontal: side(),
                paddingVertical: 10,
                borderRadius: 20,
                backgroundColor: on() ? f.colors().accent : f.tones().track,
                transitionProperty: "background-color",
                transitionDuration: 300,
                transitionTimingFunction: "cubic-bezier(0.37, 0, 0.63, 1)",
              }}
            >
              <FlymeText text={name()} color={on() ? "#FFFFFF" : f.colors().primaryText} size={13} line={19} medium lines={1} align="center" />
            </Button>
          );
        }}
      </Each>
    </View>
  );
}

/** A cubic curve by its x, as CSS and Compose define it. */
export function cubic(x1: number, y1: number, x2: number, y2: number) {
  const at = (a: number, b: number, t: number) => 3 * a * t * (1 - t) ** 2 + 3 * b * t * t * (1 - t) + t ** 3;
  return (x: number) => {
    if (x <= 0 || x >= 1) return Math.min(Math.max(x, 0), 1);
    let low = 0;
    let high = 1;
    for (let i = 0; i < 24; i++) {
      const middle = (low + high) / 2;
      if (at(x1, x2, middle) < x) low = middle;
      else high = middle;
    }
    return at(y1, y2, (low + high) / 2);
  };
}

const LineMove = cubic(0.17, 0.17, 0.2, 1);
const LineStretch = cubic(0.33, 0, 0.83, 0.83);
const Wide = 10;
const Stretch = 14;
const mix = (a: number, b: number, t: number) => a + (b - a) * t;

export interface TabLine {
  left: number;
  right: number;
}

/** The end that leads takes the way, the other one follows, so that the line grows at first. */
export function slideTabLine(time: number, from: TabLine, to: TabLine): TabLine {
  const more = time < 0.325 ? LineStretch(time / 0.325) : LineMove((1 - time) / 0.675);
  const long = Wide + more * Stretch;
  const way = LineMove(time);
  if (to.left >= from.left) {
    const right = mix(from.right, to.right, way);
    return { left: right - long, right };
  }
  const left = mix(from.left, to.left, way);
  return { left, right: left + long };
}

const Steps = Array.from({ length: 41 }, (_, i) => i / 40);

/**
 * MzActionBarTabContainer: names side by side, with a short line that slides below the chosen one. Where there are more than
 * fit, they scroll and the chosen one moves to the middle.
 */
export function FlymeSlideTabs(props: FlymeTabsProps) {
  const f = useFlyme();
  let scroll: ScrollRef | undefined;
  const room = signal(0);
  const middles = signal<readonly number[]>([]);
  const time = createAnimatedValue(1);
  let target = props.selected;
  const way = signal<{ from: TabLine; to: TabLine } | null>(null);
  const at = (tab: number): TabLine | undefined => {
    const middle = middles()[tab];
    return middle === undefined ? undefined : { left: middle - Wide / 2, right: middle + Wide / 2 };
  };
  effect(() => {
    const to = props.selected;
    const end = at(to);
    const space = room();
    untracked(async () => {
      if (!end) return;
      const moves = to !== target;
      const now = way();
      target = to;
      // Another touch takes the line from where it just was
      const from = now && moves ? slideTabLine(await time.getValue(), now.from, now.to) : end;
      if (target !== to) return;
      if (moves) time.set(0);
      way.set({ from, to: end });
      if (moves) time.timing(1, { duration: 400, easing: "linear" });
      scroll?.scrollTo({ x: Math.max((end.left + end.right) / 2 - space / 2, 0), animated: moves });
    });
  });
  // Two names stand further apart, three to five share the room evenly
  const side = () => (props.names.length === 2 ? 42 : 17);
  const least = () => ({ 3: 108, 4: 81, 5: 63 })[props.names.length] ?? 46;
  return (
    <Scroll
      ref={(node) => (scroll = node)}
      horizontal
      scrollbar={false}
      fadingEdgeLength={25}
      style={[{ flexGrow: 0, flexShrink: 0 }, props.style]}
      onLayout={({ bounds }) => room.set(bounds.size.width)}
    >
      <View role="tablist" onKeyDown={tabKeys(props, f.rtl)} style={{ flexDirection: "row", justifyContent: "center", minWidth: room() }}>
        <Each of={props.names}>
          {(name, index) => {
            const on = () => index() === props.selected;
            return (
              <Button
                role="tab"
                selected={on()}
                onPress={() => props.onSelect(index())}
                onLayout={({ bounds }) => {
                  const next = [...untracked(middles)];
                  next[index()] = bounds.origin.x + bounds.size.width / 2;
                  middles.set(next);
                }}
                focusVisibleStyle={focusRing(f.colors().accent)}
                style={{
                  minWidth: least(),
                  minHeight: 39,
                  alignItems: "center",
                  justifyContent: "center",
                  paddingHorizontal: side(),
                  paddingVertical: 9,
                  borderRadius: 8,
                }}
              >
                <FlymeText
                  text={name()}
                  color={on() ? f.colors().accent : f.colors().primaryText}
                  size={16}
                  line={21}
                  medium
                  lines={1}
                  style={{ maxWidth: 180 }}
                />
              </Button>
            );
          }}
        </Each>
        <Canvas
          accessibilityElementsHidden
          style={{pointerEvents: "none", position: "absolute", left: 0, right: 0, bottom: 6, height: 3 }}
          draw={(cx) => {
            const move = way();
            if (!move) return;
            const places = Steps.map((step) => slideTabLine(step, move.from, move.to));
            const still = move.from === move.to;
            const left = still ? move.to.left : time.interpolate({ inputRange: Steps, outputRange: places.map((it) => it.left) });
            const width = still ? Wide : time.interpolate({ inputRange: Steps, outputRange: places.map((it) => it.right - it.left) });
            cx.fillStyle = f.colors().accent;
            cx.beginPath();
            cx.roundRect(left, 0, width, 3, 1.5);
            cx.fill();
          }}
        />
      </View>
    </Scroll>
  );
}
