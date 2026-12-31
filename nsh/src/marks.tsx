import { Canvas, createAnimatedValue, effect, PanResponder, type StyleProp, View, type ViewRef, type ViewStyle } from "nsh";
import { Button } from "nsh/base";
import { FlymeIcons, FlymeText, path } from "./basics";
import { tick } from "./haptics";
import { focusRing, Tone, toneHold, ToneTouch } from "./press";
import { fade, paler, useFlyme } from "./theme";

const FastOutSlowIn: [number, number, number, number] = [0.4, 0, 0.2, 1];
const TickCurve: [number, number, number, number] = [0.2, 0.3, 0.21, 0.97];

/** Several may be ticked: a ring that fills with the accent. It is only the mark, the row around it takes the touch. */
export function FlymeCheck(props: { checked: boolean; disabled?: boolean; size?: number; style?: StyleProp<ViewStyle> }) {
  const f = useFlyme();
  const disc = createAnimatedValue(props.checked ? 1 : 0);
  const stroke = createAnimatedValue(props.checked ? 1 : 0);
  let shown = props.checked;
  effect(() => {
    const now = props.checked;
    if (now === shown) return;
    shown = now;
    // Only the way in is animated
    if (now) {
      disc.timing(1, { duration: 100, easing: FastOutSlowIn });
      stroke.timing(1, { duration: 300, easing: FastOutSlowIn });
    } else {
      disc.set(0);
      stroke.set(0);
    }
  });
  return (
    <Canvas
      accessibilityElementsHidden
      style={[{pointerEvents: "none", width: props.size ?? 24, height: props.size ?? 24, opacity: props.disabled ? 0.25 : 1 }, props.style]}
      draw={(cx, { width }) => {
        const unit = width / 24;
        cx.scale(unit, unit);
        cx.lineWidth = 2;
        cx.strokeStyle = f.tones().ring;
        cx.globalAlpha = disc.interpolate({ inputRange: [0, 0.999, 1], outputRange: [1, 1, 0] });
        cx.beginPath();
        cx.arc(12, 12, 10, 0, Math.PI * 2);
        cx.stroke();
        cx.globalAlpha = disc;
        cx.fillStyle = f.colors().accent;
        cx.beginPath();
        cx.arc(12, 12, 11, 0, Math.PI * 2);
        cx.fill();
        // From its short end to the long one
        cx.beginPath();
        cx.rect(0, 0, stroke.interpolate({ inputRange: [0, 1], outputRange: [24 * 0.24, 24 * 0.76] }), 24);
        cx.clip();
        cx.fillStyle = f.tones().onBrand;
        cx.fill(path(FlymeIcons.Tick.path));
      }}
    />
  );
}

/** Only one can be chosen: Flyme has no ring for it, but a tick in the accent that draws itself. The others stay empty. */
export function FlymeRadio(props: { selected: boolean; disabled?: boolean; size?: number; style?: StyleProp<ViewStyle> }) {
  const f = useFlyme();
  const length = createAnimatedValue(1);
  const ink = createAnimatedValue(props.selected ? 1 : 0);
  let shown = props.selected;
  effect(() => {
    const now = props.selected;
    if (now === shown) return;
    shown = now;
    if (now) {
      length.set(0);
      ink.set(1);
      length.timing(1, { duration: 200, easing: TickCurve });
    } else ink.timing(0, { duration: 160, easing: TickCurve });
  });
  return (
    <Canvas
      accessibilityElementsHidden
      style={[{pointerEvents: "none", width: props.size ?? 24, height: props.size ?? 24, opacity: ink }, props.style]}
      draw={(cx, { width }) => {
        cx.scale(width / 24, width / 24);
        // Both parts of the tick are equally steep, so its length grows as fast as its width
        cx.beginPath();
        cx.rect(0, 0, length.interpolate({ inputRange: [0, 1], outputRange: [4, 20.5] }), 24);
        cx.clip();
        cx.fillStyle = props.disabled ? paler(f.colors().accent, 0.2) : f.colors().accent;
        cx.fill(path(FlymeIcons.Chosen.path));
      }}
    />
  );
}

export interface FlymeRadioRowProps {
  title: string;
  summary?: string;
  selected: boolean;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
  onSelect: () => void;
}

/** SelectorWithWidgetPreference: one choice of several as a row, its mark in front. */
export function FlymeRadioRow(props: FlymeRadioRowProps) {
  const f = useFlyme();
  return (
    <ToneTouch
      role="radio"
      accessibilityState={{ checked: props.selected }}
      disabled={props.disabled}
      onPress={() => props.onSelect()}
      style={[
        { flexDirection: "row", alignItems: "center", gap: 20, paddingHorizontal: 20, paddingVertical: 16 },
        f.rowStyle(props.title),
        props.style,
      ]}
    >
      <FlymeRadio selected={props.selected} disabled={props.disabled} />
      <View style={{ flex: 1, opacity: props.disabled ? 0.2 : 1 }}>
        <FlymeText text={props.title} color={f.colors().primaryText} size={17} line={22} medium />
        <If when={props.summary?.trim()}>
          <FlymeText text={props.summary!} color={f.colors().secondaryText} size={14} line={20} />
        </If>
      </View>
    </ToneTouch>
  );
}

const switched = (days: ReadonlySet<number>, day: number): ReadonlySet<number> => {
  const next = new Set(days);
  if (!next.delete(day)) next.add(day);
  return next;
};

export interface FlymeWeekdaysProps {
  /** The days that are on, from 0 for Monday to 6 for Sunday. */
  chosen: ReadonlySet<number>;
  /** The day the week starts with. */
  first?: number;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
  onChange: (chosen: ReadonlySet<number>) => void;
}

/** WeekdayPicker of an alarm. A finger that moves along switches every day it comes to. */
export function FlymeWeekdays(props: FlymeWeekdaysProps) {
  const f = useFlyme();
  let row: ViewRef | undefined;
  let box = { left: 0, width: 0 };
  let now: ReadonlySet<number> = new Set();
  let last = -1;
  let before = -1;
  const day = (place: number) => (place + (props.first ?? 0)) % 7;
  const enter = (x: number) => {
    if (!box.width) return;
    const across = Math.min(Math.max(Math.floor(((x - box.left) * 7) / box.width), 0), 6);
    const place = f.rtl() ? 6 - across : across;
    if (place === last) return;
    // A fast finger is not seen on every day it passes
    while (last !== place) {
      const next = last < 0 ? place : place > last ? last + 1 : last - 1;
      // Turning back also takes back the day that is left
      if (next === before) now = switched(now, day(last));
      before = last;
      last = next;
      now = switched(now, day(next));
    }
    tick();
    props.onChange(now);
  };
  // Where the finger came down: by the time it counts as a swipe it may have left that day
  let start: number | null = null;
  const drag = PanResponder.create({
    onStartShouldSetPanResponderCapture: (e) => {
      start = e.pageX;
      return false;
    },
    onMoveShouldSetPanResponder: (_, g) => !props.disabled && Math.abs(g.dx) > 8 && Math.abs(g.dx) > Math.abs(g.dy),
    onPanResponderTerminationRequest: () => false,
    onPanResponderGrant: (_, g) => {
      now = props.chosen;
      last = before = -1;
      box = { left: 0, width: 0 };
      const from = start ?? g.x0;
      const to = g.moveX;
      row?.measure().then((m) => {
        if (!m) return;
        box = { left: m.pagePosition.x, width: m.bounds.size.width };
        enter(from);
        enter(to);
      });
    },
    onPanResponderMove: (_, g) => enter(g.moveX),
  });
  return (
    <View
      ref={(node) => (row = node)}
      style={[{ flexDirection: "row" }, props.style]}
      {...drag.panHandlers}
    >
      <Each of={[0, 1, 2, 3, 4, 5, 6]}>
        {(place) => {
          const mine = () => day(place());
          const on = () => props.chosen.has(mine());
          const hold = toneHold();
          return (
            <Button
              role="checkbox"
              accessibilityLabel={f.texts().weekdayNames[mine()]}
              accessibilityState={{ checked: on() }}
              disabled={props.disabled}
              class="group"
              style={{ flex: 1, alignItems: "center", borderRadius: 6 }}
              focusVisibleStyle={focusRing(f.colors().accent, 1)}
              onPressDown={hold.down}
              onPressUp={hold.up}
              onPress={() => props.onChange(switched(props.chosen, mine()))}
            >
              <View
                style={{
                  minWidth: 31,
                  minHeight: 34,
                  borderRadius: 6,
                  alignItems: "center",
                  justifyContent: "center",
                  backgroundColor: !on() ? f.tones().track : props.disabled ? f.tones().soft : f.colors().accent,
                }}
              >
                <Tone hold={hold} round={6} />
                <FlymeText
                  text={f.texts().weekdays[mine()] ?? ""}
                  color={
                    props.disabled
                      ? on()
                        ? fade(f.colors().accent, 0.3)
                        : f.tones().hint
                      : on()
                        ? f.tones().onBrand
                        : f.colors().primaryText
                  }
                  size={13}
                  line={18}
                  lines={1}
                />
              </View>
            </Button>
          );
        }}
      </Each>
    </View>
  );
}

export type FlymeChipsProps = {
  names: readonly string[];
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
} & (
  | {
      /** The one that is chosen, or -1. */
      selected: number;
      onSelect: (index: number) => void;
      chosen?: undefined;
      onChange?: undefined;
    }
  | {
      /** Several can be chosen. */
      chosen: ReadonlySet<number>;
      onChange: (chosen: ReadonlySet<number>) => void;
      selected?: undefined;
      onSelect?: undefined;
    }
);

/** LabelLayout: short names that wrap, one of them chosen or several. They lie on the page itself instead of a card. */
export function FlymeChips(props: FlymeChipsProps) {
  const f = useFlyme();
  return (
    <View style={[{ flexDirection: "row", flexWrap: "wrap", gap: 12, paddingHorizontal: 16 }, props.style]}>
      <Each of={props.names}>
        {(name, index) => {
          const on = () => (props.chosen ? props.chosen.has(index()) : props.selected === index());
          const ink = () => (on() ? f.colors().accent : f.colors().primaryText);
          return (
            <ToneTouch
              role={props.chosen ? "checkbox" : "radio"}
              accessibilityState={{ checked: on() }}
              disabled={props.disabled}
              round={8}
              style={{ paddingHorizontal: 14, paddingVertical: 10, backgroundColor: on() ? f.tones().soft : f.colors().cardSurface }}
              onPress={() => (props.chosen ? props.onChange!(switched(props.chosen, index())) : props.onSelect!(index()))}
            >
              <FlymeText text={name()} color={props.disabled ? fade(ink(), 0.3) : ink()} size={15} line={20} medium lines={1} />
            </ToneTouch>
          );
        }}
      </Each>
    </View>
  );
}
