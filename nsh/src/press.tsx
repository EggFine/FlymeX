import { type AnimatedValue, context, createAnimatedValue, Easing, signal, split, View, type ViewStyle } from "nsh";
import { Button, type ButtonProps } from "nsh/base";
import { useFlyme } from "./theme";

/** Compose names a spring by its damping ratio, here it takes the damping itself. */
export const spring = (ratio: number, stiffness: number) => ({ stiffness, damping: 2 * ratio * Math.sqrt(stiffness), mass: 1 });

/** AccelerateDecelerateInterpolator, which Android takes where Flyme names no curve. */
export const SineInOut = Easing.inOut(Easing.sin);

/** Space of a card above its first and below its last row. */
export const CardEdge = 8;

/** The card a row lies on. The first and the last row reach to its edge when pressed. */
export const LocalCard = context<{ height: () => number } | null>(null);

export interface Hold {
  value: AnimatedValue;
  down: () => void;
  up: () => void;
}

/** MzPressAnimationDrawable: one flat tone that fades in and out. A short tap still shows the whole tone. */
export function toneHold(): Hold {
  const value = createAnimatedValue(0);
  const way = { duration: 200, easing: [0.4, 0, 0.58, 1] as [number, number, number, number] };
  let arrival: Promise<unknown> = Promise.resolve();
  let holds = 0;
  return {
    value,
    down() {
      holds++;
      arrival = value.timing(1, way);
    },
    up() {
      const mine = holds;
      arrival.then(() => {
        if (mine === holds) value.timing(0, way);
      });
    },
  };
}

/** MzPressAnimationHelper: a spring that follows the finger. */
export function springHold(): Hold {
  const value = createAnimatedValue(0);
  return { value, down: () => void value.spring(1, spring(0.9, 250)), up: () => void value.spring(0, spring(0.9, 250)) };
}

/** From 1 while at rest down to `held`. */
export const during = (hold: Hold, held: number) => hold.value.interpolate({ inputRange: [0, 1], outputRange: [1, held] });

export type TouchProps = Omit<ButtonProps, "onPressDown" | "onPressUp">;

/** The ring that shows where the keyboard is. A touch or a click shows none. */
export const focusRing = (accent: string, offset = -2): ViewStyle => ({ outlineWidth: 2, outlineStyle: "solid", outlineColor: accent, outlineOffset: offset });

/** The tone itself, over what it is laid into. */
export function Tone(props: { hold: Hold; round?: number; top?: number; bottom?: number }) {
  const f = useFlyme();
  return (
    <View
      style={{pointerEvents: "none", position: "absolute",
        left: 0,
        right: 0,
        top: props.top ?? 0,
        bottom: props.bottom ?? 0,
        borderRadius: props.round ?? 0,
        backgroundColor: f.tones().pressed,
        opacity: props.hold.value,
      }}
    />
  );
}

/** A row, or a part of one, over which the tone of a press fades in. */
export function ToneTouch(props: TouchProps & { round?: number; focusOffset?: number }) {
  const f = useFlyme();
  const card = LocalCard();
  const hold = toneHold();
  const edge = signal({ top: 0, bottom: 0 });
  const [own, rest] = split(props, ["round", "focusOffset", "style", "children", "onLayout"]);
  return (
    <Button
      {...rest}
      style={[{ borderRadius: own.round ?? 0 }, own.style]}
      focusVisibleStyle={focusRing(f.colors().accent, own.focusOffset)}
      onLayout={(e) => {
        own.onLayout?.(e);
        if (!card) return;
        const { origin, size } = e.bounds;
        const near = (space: number) => (space > 0 && space <= CardEdge + 1 ? -space : 0);
        edge.set({ top: near(origin.y), bottom: near(card.height() - origin.y - size.height) });
      }}
      onPressDown={hold.down}
      onPressUp={hold.up}
    >
      <Tone hold={hold} round={own.round} top={edge().top} bottom={edge().bottom} />
      {own.children}
    </Button>
  );
}

/** An icon or a short word: a little smaller and paler while held. `half` keeps the size and is half as strong. */
export function IconTouch(props: TouchProps & { half?: boolean }) {
  const f = useFlyme();
  const hold = springHold();
  const [own, rest] = split(props, ["half", "style", "children"]);
  return (
    <Button
      {...rest}
      style={[{ alignItems: "center", justifyContent: "center", borderRadius: 8 }, own.style]}
      focusVisibleStyle={focusRing(f.colors().accent)}
      onPressDown={hold.down}
      onPressUp={hold.up}
    >
      <View style={{pointerEvents: "none", opacity: during(hold, own.half ? 0.5 : 0.6), scale: during(hold, own.half ? 1 : 0.95) }}>
        {own.children}
      </View>
    </Button>
  );
}
