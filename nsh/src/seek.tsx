import { createAnimatedValue, effect, type JSX, signal, type StyleProp, Text, untracked, View, type ViewStyle } from "nsh";
import { Slider } from "nsh/base";
import { FlymeText } from "./basics";
import { tick } from "./haptics";
import { IconTouch, spring } from "./press";
import { paler, useFlyme } from "./theme";

/** A word above a bar that can be touched, such as the way back to the first value. */
export function SeekWord(props: { text: string; disabled?: boolean; onPress?: () => void }) {
  const f = useFlyme();
  if (!props.onPress)
    return (
      <View style={{ paddingVertical: 10 }}>
        <FlymeText text={props.text} color={f.colors().accent} size={13} line={18} medium />
      </View>
    );
  return (
    <IconTouch disabled={props.disabled} style={{ paddingVertical: 10 }} onPress={() => props.onPress?.()}>
      <FlymeText text={props.text} color={f.colors().accent} size={13} line={18} medium />
    </IconTouch>
  );
}

/** The track itself. It swells a little under a finger. */
function Bar(props: { height: number; onHold?: () => void; onWidth?: (width: number) => void; children?: JSX.Element }) {
  const f = useFlyme();
  const swell = createAnimatedValue(1);
  const to = (scale: number) => void swell.spring(scale, spring(0.89, 250));
  return (
    <View
      style={{ height: props.height, scale: swell }}
      onLayout={({ bounds }) => props.onWidth?.(bounds.size.width)}
      onTouchStart={() => {
        props.onHold?.();
        to(1.05);
      }}
      onTouchEnd={() => to(1)}
      onTouchCancel={() => to(1)}
    >
      <View
        style={{pointerEvents: "none", position: "absolute", left: 0, right: 0, top: (props.height - 22) / 2, height: 22, borderRadius: 11, backgroundColor: f.tones().track }}
      />
      {props.children}
    </View>
  );
}

export interface FlymeSeekBarProps {
  title: string;
  value: number;
  min?: number;
  max?: number;
  /** The value in words. */
  label: string;
  /** How far an arrow key goes, a hundredth of the range if it is left out. A finger can stop anywhere between. */
  step?: number;
  disabled?: boolean;
  onValueChange: (value: number) => void;
  /** Follows when the finger leaves. */
  onFinish?: (value: number) => void;
  /** A touch on the label can lead to an exact value. */
  onLabelPress?: () => void;
  onReset?: () => void;
  style?: StyleProp<ViewStyle>;
  testID?: string;
}

/** Flyme's filled seek bar has a 22 point track, an inset 14 point dot and no external thumb. */
export function FlymeSeekBar(props: FlymeSeekBarProps) {
  const f = useFlyme();
  const min = () => props.min ?? 0;
  const max = () => props.max ?? 1;
  let end = props.value;
  return (
    <View style={[{ paddingHorizontal: 16, paddingBottom: 20 }, props.style]}>
      <View style={{ flexDirection: "row", alignItems: "center", gap: 12, minHeight: 38 }}>
        <FlymeText text={props.title} color={f.colors().secondaryText} size={13} line={18} medium style={{ flex: 1 }} />
        <If when={props.onReset}>
          <SeekWord text={f.texts().reset} onPress={() => props.onReset?.()} />
        </If>
        <SeekWord text={props.label} disabled={props.disabled} onPress={props.onLabelPress ? () => props.onLabelPress?.() : undefined} />
      </View>
      <Bar height={30}>
        <Slider
          testID={props.testID}
          value={props.value}
          min={min()}
          max={max()}
          step={props.step ?? 0}
          disabled={props.disabled}
          accessibilityLabel={`${props.title}, ${props.label}`}
          onChange={({ value }) => {
            const next = value as number;
            // Only the two ends can be felt.
            if (next !== end && (next === min() || next === max())) tick();
            end = next;
            props.onValueChange(next);
          }}
          onChangeEnd={({ value }) => props.onFinish?.(value as number)}
          trackStyle={{ height: 30, justifyContent: "center", paddingHorizontal: 11 }}
          indicatorStyle={{ height: 22 }}
          rangeStyle={{
            height: 22,
            marginStart: -11,
            marginEnd: -11,
            borderRadius: 11,
            backgroundColor: props.disabled ? paler(f.colors().accent, 0.2) : f.colors().accent,
          }}
          thumbClass="focus-visible:outline-2 focus-visible:outline-offset-6"
          thumbStyle={{ width: 14, height: 14, borderRadius: 7, backgroundColor: f.tones().onBrand, outlineColor: f.colors().accent }}
        />
      </Bar>
    </View>
  );
}

export interface FlymeStepBarProps {
  title: string;
  selected: number;
  /** How many places it can rest at. */
  stops: number;
  /** Stand above the stops, one for each. */
  labels?: readonly string[];
  disabled?: boolean;
  onSelect: (stop: number) => void;
  /** Follows when the finger leaves. */
  onFinish?: (stop: number) => void;
  onReset?: () => void;
  style?: StyleProp<ViewStyle>;
  testID?: string;
}

/** StepSeekBar: a slider that cannot rest between its stops, each of which can be felt. */
export function FlymeStepBar(props: FlymeStepBarProps) {
  const f = useFlyme();
  const last = () => Math.max(props.stops - 1, 0);
  const now = () => Math.min(Math.max(props.selected, 0), last());
  const way = signal(0);
  const place = createAnimatedValue(now());
  // How often it has moved since the finger came down
  let moves = 0;
  let shown = now();
  effect(() => {
    const to = now();
    if (to === shown) return;
    const before = shown;
    shown = to;
    untracked(() => {
      // Under the finger it jumps from stop to stop, otherwise it glides there
      if (moves > 1) place.set(to);
      else {
        const far = (Math.abs(to - before) * way()) / Math.max(last(), 1);
        place.timing(to, { duration: Math.round((far * 4) / 3), easing: [0.2, 0.31, 0.34, 1] });
      }
    });
  });
  const words = () => props.labels?.[now()] ?? `${now() + 1} / ${last() + 1}`;
  return (
    <View style={[{ paddingHorizontal: 16, paddingBottom: 8 }, props.style]}>
      <View style={{ flexDirection: "row", alignItems: "center", gap: 12, minHeight: 38 }}>
        <FlymeText text={props.title} color={f.colors().secondaryText} size={13} line={18} medium style={{ flex: 1 }} />
        <If when={props.onReset}>
          <SeekWord text={f.texts().reset} disabled={props.disabled} onPress={() => props.onReset?.()} />
        </If>
      </View>
      <If when={props.labels?.length}>
        <StepLabels labels={props.labels!} />
      </If>
      <Bar height={46} onHold={() => (moves = 0)} onWidth={(width) => way.set(width - 22)}>
        <View style={{pointerEvents: "none", position: "absolute", left: 11, right: 11, top: 20, height: 6 }}>
          <Each of={Array.from({ length: last() + 1 }, (_, i) => i)}>
            {(stop) => (
              <View
                style={{
                  position: "absolute",
                  left: `${(stop() * 100) / Math.max(last(), 1)}%`,
                  marginLeft: -3,
                  width: 6,
                  height: 6,
                  borderRadius: 3,
                  backgroundColor: f.tones().spot,
                }}
              />
            )}
          </Each>
        </View>
        <Slider
          testID={props.testID}
          value={now()}
          min={0}
          max={last()}
          step={1}
          disabled={props.disabled}
          accessibilityLabel={`${props.title}, ${words()}`}
          onChange={({ value }) => {
            const stop = value as number;
            if (stop === now()) return;
            moves++;
            tick();
            props.onSelect(stop);
          }}
          onChangeEnd={({ value }) => {
            moves = 0;
            props.onFinish?.(value as number);
          }}
          trackStyle={{ height: 46, justifyContent: "center", paddingHorizontal: 11 }}
          indicatorStyle={{ height: 22 }}
          thumbClass="focus-visible:outline-2 focus-visible:outline-offset-1"
          thumbStyle={{ width: 18, height: 18, borderRadius: 9, outlineColor: f.colors().accent }}
        />
        <View
          style={{pointerEvents: "none", position: "absolute",
            ...(f.rtl() ? { right: 2 } : { left: 2 }),
            top: 14,
            width: 18,
            height: 18,
            borderRadius: 9,
            alignItems: "center",
            justifyContent: "center",
            backgroundColor: props.disabled ? paler(f.colors().accent, 0.2) : f.colors().accent,
            translate: [place.interpolate({ inputRange: [0, Math.max(last(), 1)], outputRange: [0, f.rtl() ? -way() : way()] }), 0],
          }}
        >
          <View style={{ width: 8, height: 8, borderRadius: 4, backgroundColor: f.tones().onBrand }} />
        </View>
      </Bar>
    </View>
  );
}

/** The first one ends flush with the bar and so does the last one, those between them share the way evenly. */
function StepLabels(props: { labels: readonly string[] }) {
  const f = useFlyme();
  const room = signal(0);
  const sizes = signal<readonly { width: number; height: number }[]>([]);
  return (
    <View
      accessibilityElementsHidden
      style={{ marginVertical: 6, height: Math.max(18, ...props.labels.map((_, i) => sizes()[i]?.height ?? 0)) }}
      onLayout={({ bounds }) => room.set(bounds.size.width)}
    >
      <Each of={props.labels}>
        {(label, i) => (
          <Text
            style={{
              position: "absolute",
              top: 0,
              start: ((room() - (sizes()[i()]?.width ?? 0)) * i()) / Math.max(props.labels.length - 1, 1),
              maxWidth: room() ? room() / props.labels.length : undefined,
              color: f.colors().secondaryText,
              fontSize: 13,
              lineHeight: 18,
              fontWeight: "500",
            }}
            onLayout={({ bounds: { size } }) => {
              const next = [...untracked(sizes)];
              next[i()] = size;
              sizes.set(next);
            }}
          >
            {label()}
          </Text>
        )}
      </Each>
    </View>
  );
}
