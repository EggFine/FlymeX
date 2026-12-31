import { cleanup, createAnimatedValue, List, type ListRef, signal, Text, View } from "nsh";
import { FlymeText } from "./basics";
import { tick } from "./haptics";
import { focusRing } from "./press";
import { useFlyme } from "./theme";

const Rows = 5;
const RowHeight = 40;
/** The row in the middle. Two lie above it. */
const Middle = 2;

/** Stands at one of the values from `first` to `last`. One that goes `round` begins again behind the last one, any other ends there. */
export interface WheelState {
  readonly first: number;
  readonly last: number;
  readonly rows: number;
  /** What it stands at, also while it turns. */
  value: () => number;
  turning: () => boolean;
  valueAt: (row: number) => number | undefined;
  /** The row at the top while `value` is in the middle. */
  topOf: (value: number) => number;
  scrolled: (offset: number) => boolean;
  turn: (turning: boolean) => void;
  readonly start: number;
}

export function wheel(first: number, last: number, start: number, round = true): WheelState {
  const count = last - first + 1;
  // Far enough from both ends for any thumb
  const rounds = Math.max(Math.ceil(4000 / count), 20);
  const rows = round ? count * rounds : count + Rows - 1;
  const valueAt = (row: number) => {
    if (round) return first + (((row % count) + count) % count);
    const value = first + row - Middle;
    return value >= first && value <= last ? value : undefined;
  };
  const topOf = (value: number) => {
    const fit = Math.min(Math.max(value, first), last) - first;
    return round ? Math.floor(rounds / 2) * count + fit - Middle : fit;
  };
  const top = signal(topOf(start));
  const turning = signal(false);
  return {
    first,
    last,
    rows,
    start: topOf(start),
    valueAt,
    topOf,
    value: () => valueAt(top() + Middle) ?? first,
    turning,
    turn: turning.set,
    scrolled(offset) {
      const next = Math.min(Math.max(Math.round(offset / RowHeight), 0), rows - Rows);
      if (next === top()) return false;
      top.set(next);
      return true;
    },
  };
}

export interface WheelProps {
  wheel: WheelState;
  /** Stands right of the number. */
  unit: string;
  width?: number;
  /** How far the unit is from the middle. */
  apart?: number;
  /** What a screen reader calls it. */
  name?: string;
  onTick?: () => void;
  testID?: string;
}

/** WheelPicker, five rows high. A drag or the mouse wheel turns it, so do the arrow keys and a touch on a row. */
export function Wheel(props: WheelProps) {
  const f = useFlyme();
  const state = props.wheel;
  const offset = createAnimatedValue(state.start * RowHeight);
  let list: ListRef | undefined;
  const indexes = Array.from({ length: state.rows }, (_, i) => i);
  const pale = () => (f.colors().isDark ? "#FFFFFF1A" : "#0000001A");
  let goal = state.start;
  // A mouse wheel says neither when it begins nor when it ends: it has ended once nothing moves for a moment
  let loose: ReturnType<typeof setTimeout> | undefined;
  const hold = () => {
    clearTimeout(loose);
    loose = undefined;
  };
  cleanup(hold);
  const go = (row: number) => {
    hold();
    const to = Math.min(Math.max(row, 0), state.rows - Rows);
    if (to === goal && !state.turning()) return;
    goal = to;
    state.turn(true);
    list?.scrollToIndex({ index: goal, animated: true });
  };
  const by = (rows: number) => go(goal + rows);
  const at = () => `${state.value()}`;
  const width = () => props.width ?? 90;
  const rest = (y: number) => {
    hold();
    goal = Math.round(y / RowHeight);
    state.scrolled(y);
    state.turn(false);
  };
  return (
    <View
      testID={props.testID}
      role="adjustable"
      focusable
      accessibilityLabel={props.name ?? props.unit}
      accessibilityValue={{ min: state.first, max: state.last, now: state.value(), text: at() }}
      accessibilityActions={[{ name: "increment" }, { name: "decrement" }]}
      onAccessibilityAction={({ actionName }) => by(actionName === "increment" ? 1 : -1)}
      onKeyDown={({ key }) => {
        const step = { ArrowDown: 1, ArrowUp: -1, PageDown: 5, PageUp: -5 }[key];
        if (step) by(step);
      }}
      focusVisibleStyle={focusRing(f.colors().accent)}
      style={{ width: width(), height: RowHeight * Rows, borderRadius: 8 }}
    >
      <List
        ref={(node) => (list = node)}
        each={indexes}
        keyExtractor={(row) => `${row}`}
        estimatedItemSize={RowHeight}
        initialScrollIndex={state.start}
        snapToInterval={RowHeight}
        scrollbar={false}
        bounces={false}
        scrollValue={offset}
        fadingEdgeLength={RowHeight}
        style={{ flex: 1 }}
        onScrollDragStart={() => {
          hold();
          state.turn(true);
        }}
        onMomentumStart={() => {
          hold();
          state.turn(true);
        }}
        onScroll={({ offset: { y } }) => {
          const moved = state.scrolled(y);
          if (loose !== undefined || (moved && !state.turning())) {
            hold();
            state.turn(true);
            loose = setTimeout(() => {
              const row = Math.round(y / RowHeight);
              // It may have stopped between two rows
              if (Math.abs(y - row * RowHeight) > 1) go(row);
              else rest(y);
            }, 180);
          }
          if (!moved) return;
          tick();
          props.onTick?.();
        }}
        onScrollEnd={({ offset: { y } }) => rest(y)}
      >
        {(row) => {
          const value = () => state.valueAt(row());
          // How many rows it is away from the middle, by which it gets paler and smaller
          const middle = () => (row() - Middle) * RowHeight;
          return (
            <View
              focusable={false}
              accessibilityElementsHidden
              style={{ height: RowHeight, alignItems: "center", justifyContent: "center" }}
              onPress={() => value() !== undefined && go(row() - Middle)}
            >
              <If when={value() !== undefined}>
                <Text
                  style={{
                    fontSize: 28,
                    lineHeight: 32,
                    fontWeight: "500",
                    color: offset.interpolate({
                      inputRange: [middle() - RowHeight, middle(), middle() + RowHeight],
                      outputRange: [pale(), f.colors().primaryText, pale()],
                      extrapolate: "clamp",
                    }),
                    scale: offset.interpolate({
                      inputRange: [middle() - 4 * RowHeight, middle(), middle() + 4 * RowHeight],
                      outputRange: [0.4, 1, 0.4],
                      extrapolate: "clamp",
                    }),
                  }}
                >
                  {`${value()}`.padStart(2, "0")}
                </Text>
              </If>
            </View>
          );
        }}
      </List>
      <View style={{ position: "absolute", left: width() / 2 + (props.apart ?? 21), top: RowHeight * Middle, height: RowHeight + 9, justifyContent: "center", pointerEvents: "none" }}>
        <FlymeText text={props.unit} color={f.colors().primaryText} size={12} line={14} lines={1} style={{ fontWeight: "700" }} accessibilityElementsHidden />
      </View>
    </View>
  );
}
