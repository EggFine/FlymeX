import { type AnimatedValue, Canvas, createAnimatedValue, effect, PanResponder, type StyleProp, untracked, View, type ViewRef, type ViewStyle } from "nsh";
import { area, path } from "./basics";
import { tick } from "./haptics";
import { focusRing } from "./press";
import { fade, useFlyme } from "./theme";

/** The colours of MzRatingBar, the same on light and dark. */
const Stars = ["#FBC106", "#FCB10F", "#FC9C1B", "#FC8F21", "#FD7D2C"];

/** Milliseconds: a star grows, then settles, and the next one follows a little later. */
const Grow = 220;
const Settle = 280;
const Next = 16;

/** Around the middle of its own area, one unit from there to a point. */
const Star = area(
  0.13,
  ...Array.from({ length: 10 }, (_, i) => {
    const far = i % 2 === 0 ? 1.06 : 0.52;
    return [far * Math.sin((i * Math.PI) / 5), -far * Math.cos((i * Math.PI) / 5)];
  }).flat(),
);

export interface FlymeRatingProps {
  /** Also a part of a star. */
  rating: number;
  count?: number;
  small?: boolean;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
  testID?: string;
  /** A touch, a finger that moves along or an arrow key gives whole stars. Without it the stars only show the rating. */
  onChange?: (stars: number) => void;
}

/** MzRatingBar: stars from yellow to orange. New ones pop up one after the other. */
export function FlymeRating(props: FlymeRatingProps) {
  const f = useFlyme();
  const count = () => props.count ?? 5;
  // No stars out of no votes is not a number, and shows none
  const stars = () => (Number.isNaN(props.rating) ? 0 : Math.min(Math.max(props.rating, 0), count()));
  const active = () => !props.disabled && props.onChange !== undefined;
  const cell = () => (props.small ? 12 : 29);
  const high = () => (props.small ? 15 : 29.33);
  const size: AnimatedValue[] = [];
  const grown = (i: number) => (size[i] ??= createAnimatedValue(1));
  let before = Math.ceil(untracked(stars));
  effect(() => {
    const now = Math.ceil(stars());
    const from = before;
    before = now;
    if (now <= from || !untracked(() => props.onChange)) return;
    for (let i = from; i < now; i++) {
      const long = Next * i + Grow + Settle;
      grown(i).keyframes(
        [
          { offset: 0, value: 0.1 },
          { offset: (Next * i) / long, value: 0.1, easing: [0.2, 0.04, 0.08, 1] },
          { offset: (Next * i + Grow) / long, value: 1.03, easing: [0.35, 0.56, 0, 1] },
          { offset: 1, value: 1 },
        ],
        { duration: long },
      );
    }
  });
  // What was told last, since several moves may come before the next frame
  let told = -1;
  let left: number | null = null;
  let row: ViewRef | undefined;
  const choose = (to: number) => {
    if (to === told) return;
    told = to;
    tick();
    props.onChange?.(to);
  };
  const move = (x: number) => choose(Math.min(Math.max(Math.ceil((f.rtl() ? cell() * count() - x : x) / cell()), 0), count()));
  const touch = PanResponder.create({
    // A page scrolls from here as from anywhere else, only a finger that moves sideways is meant for the stars
    onMoveShouldSetPanResponder: (_, g) => active() && Math.abs(g.dx) > 4 && Math.abs(g.dx) > Math.abs(g.dy),
    onPanResponderTerminationRequest: () => false,
    onPanResponderGrant: (_, g) => {
      // What was refused before can be tried again
      told = stars();
      left = null;
      const to = g.moveX;
      row?.measure().then((m) => {
        if (!m) return;
        left = m.pagePosition.x;
        move(to - left);
      });
    },
    onPanResponderMove: (_, g) => {
      if (left !== null) move(g.moveX - left);
    },
  });
  const step = (by: number) => {
    told = stars();
    choose(Math.min(Math.max((by > 0 ? Math.floor(stars()) : Math.ceil(stars())) + by, 0), count()));
  };
  const words = () => f.texts().stars(`${Math.round(stars() * 10) / 10}`, count());
  return (
    <View
      ref={(node) => (row = node)}
      testID={props.testID}
      role={props.onChange ? "adjustable" : "image"}
      focusable={active()}
      accessibilityLabel={props.onChange ? f.texts().rating : `${f.texts().rating}, ${words()}`}
      accessibilityValue={props.onChange ? { min: 0, max: count(), now: stars(), text: words() } : undefined}
      accessibilityState={{ disabled: props.disabled }}
      accessibilityActions={active() ? [{ name: "increment" }, { name: "decrement" }] : undefined}
      onAccessibilityAction={({ actionName }) => step(actionName === "increment" ? 1 : -1)}
      onKeyDown={({ key }) => {
        const on = f.rtl() ? -1 : 1;
        const by = { ArrowRight: on, ArrowUp: 1, ArrowLeft: -on, ArrowDown: -1 }[key];
        if (by && active()) step(by);
      }}
      onPress={
        active()
          ? ({ position, clickCount }) => {
              // The space bar presses no star
              if (!clickCount) return;
              told = stars();
              move(position.x);
            }
          : undefined
      }
      focusVisibleStyle={focusRing(f.colors().accent, 3)}
      {...touch.panHandlers}
      style={[{ width: cell() * count(), height: high(), borderRadius: 6 }, props.style]}
    >
      <Canvas
        style={{ width: cell() * count(), height: high(), pointerEvents: "none" }}
        draw={(cx, { width, height }) => {
          const far = props.small ? 5.25 : 10;
          const full = cell() * stars();
          const star = (i: number, color: string, much: AnimatedValue | number) => {
            cx.save();
            cx.translate(cell() * (i + 0.5), height * 0.53);
            cx.scale(far, far);
            cx.scale(much, much);
            cx.fillStyle = color;
            cx.fill(path(Star));
            cx.restore();
          };
          // Behind the pale colours of a disabled one the grey stars would show through
          const rest = props.disabled ? full : 0;
          if (f.rtl()) {
            cx.translate(width, 0);
            cx.scale(-1, 1);
          }
          cx.save();
          cx.beginPath();
          cx.rect(rest, 0, width - rest, height);
          cx.clip();
          for (let i = 0; i < count(); i++) star(i, f.tones().mark, 1);
          cx.restore();
          cx.beginPath();
          cx.rect(0, 0, full, height);
          cx.clip();
          for (let i = 0; i < Math.ceil(stars()); i++) {
            const color = Stars[Math.min(i, Stars.length - 1)]!;
            star(i, props.disabled ? fade(color, 0.2) : color, grown(i));
          }
        }}
      />
    </View>
  );
}
