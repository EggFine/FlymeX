import { type AccessibilityState, createAnimatedValue, effect, type JSX, signal, type StyleProp, untracked, View, type ViewStyle } from "nsh";
import type { AccessibilityRole } from "nsh/base";
import { FlymeIcon, FlymeIcons, FlymeText } from "./basics";
import { thud } from "./haptics";
import { FlymeChoiceSheet } from "./panel";
import { CardEdge, LocalCard, spring, ToneTouch } from "./press";
import { paler, useFlyme } from "./theme";

/** Rows on one card. The next card or header follows after 16 points. */
export function FlymeGroup(props: { style?: StyleProp<ViewStyle>; children?: JSX.Element }) {
  const f = useFlyme();
  const height = signal(0);
  return (
    <LocalCard.Provider value={{ height }}>
      <View
        style={[
          {
            marginHorizontal: 16,
            marginBottom: 16,
            paddingVertical: CardEdge,
            borderRadius: 10,
            overflow: "hidden",
            backgroundColor: f.colors().cardSurface,
          },
          props.style,
        ]}
        onLayout={({ bounds }) => height.set(bounds.size.height)}
      >
        {props.children}
      </View>
    </LocalCard.Provider>
  );
}

/** The header above a {@link FlymeGroup}. */
export function FlymeSection(props: { label: string; style?: StyleProp<ViewStyle> }) {
  const f = useFlyme();
  return (
    <View style={[{ paddingStart: 32, paddingEnd: 20, paddingTop: 18, paddingBottom: 8 }, f.rowStyle(props.label), props.style]}>
      <FlymeText role="header" text={props.label} color={f.colors().secondaryText} size={13} line={18} medium />
    </View>
  );
}

export interface FlymeRowProps {
  title: string;
  /** Stands below the title. */
  summary?: string;
  /** Pale, and nothing can be done with it. */
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
  testID?: string;
}

/** The title and what stands below it, both of them pale when the row is off. */
function Titles(props: { title: string; summary?: string; disabled?: boolean; ink?: string }) {
  const f = useFlyme();
  const off = () => f.tones().hint;
  return (
    <View style={{ flex: 1 }}>
      <FlymeText text={props.title} color={props.disabled ? off() : (props.ink ?? f.colors().primaryText)} size={17} line={22} medium />
      <If when={props.summary?.trim()}>
        <FlymeText text={props.summary!} color={props.disabled ? off() : f.colors().secondaryText} size={14} line={20} />
      </If>
    </View>
  );
}

const rowLook: ViewStyle = { flexDirection: "row", alignItems: "center", gap: 14, padding: 16 };

export function FlymeRow(
  props: FlymeRowProps & {
    role?: AccessibilityRole;
    state?: AccessibilityState;
    hasPopup?: boolean;
    onPress?: () => void;
    trailing?: JSX.Element;
  },
) {
  const f = useFlyme();
  const content = () => [<Titles title={props.title} summary={props.summary} disabled={props.disabled} />, props.trailing];
  // Whether a row can be touched is settled when it is made
  if (!props.onPress)
    return (
      <View testID={props.testID} style={[rowLook, f.rowStyle(props.title), props.style]}>
        {content()}
      </View>
    );
  return (
    <ToneTouch
      testID={props.testID}
      role={props.role ?? "button"}
      accessibilityState={props.state}
      hasPopup={props.hasPopup}
      disabled={props.disabled}
      style={[rowLook, f.rowStyle(props.title), props.style]}
      onPress={() => props.onPress?.()}
    >
      {content()}
    </ToneTouch>
  );
}

export interface FlymeToggleProps extends FlymeRowProps {
  checked: boolean;
  onCheckedChange?: (checked: boolean) => void;
}

const Travel = 18;

/** A row with a switch. The whole row can be tapped, the switch itself can also be dragged. One that is off limits is pale. */
export function FlymeToggle(props: FlymeToggleProps) {
  const f = useFlyme();
  // How far the thumb is from the left, where it rests while it is off or, from right to left, on
  const end = (on: boolean) => (on !== f.rtl() ? Travel : 0);
  const place = () => end(props.checked);
  const slide = createAnimatedValue(place());
  const settle = () => void slide.spring(place(), spring(props.checked ? 0.81 : 0.69, 570));
  const change = (next: boolean) => {
    if (next === props.checked) return;
    thud();
    props.onCheckedChange?.(next);
  };
  let shown = props.checked;
  effect(() => {
    const now = props.checked;
    if (now !== shown) settle();
    shown = now;
  });
  let rtl = f.rtl();
  effect(() => {
    if (f.rtl() === rtl) return;
    rtl = f.rtl();
    untracked(() => slide.set(place()));
  });
  // mz_switch_track_on_color_state and its other half: a quarter of the colour that is there, for the thumb only in the dark
  const part = () => (props.disabled ? 0.25 : 1);
  const ground = (on: boolean) => paler(on ? f.colors().accent : f.tones().mark, part());
  return (
    <FlymeRow
      title={props.title}
      summary={props.summary}
      disabled={props.disabled}
      style={props.style}
      testID={props.testID}
      role="switch"
      state={{ checked: props.checked }}
      onPress={() => change(!props.checked)}
      trailing={
        <View
          style={{
            width: 40,
            height: 22,
            padding: 4,
            borderRadius: 11,
            direction: "ltr",
            backgroundColor: slide.interpolate({
              inputRange: [0, Travel],
              outputRange: f.rtl() ? [ground(true), ground(false)] : [ground(false), ground(true)],
              extrapolate: "clamp",
            }),
          }}
          testID="flyme-switch"
          pan={props.disabled ? undefined : { x: slide }}
          panActivation={{ activeOffsetX: 6, failOffsetY: 10 }}
          onPanEnd={(e) => {
            const right = Math.abs(e.velocity.x) > 50 ? e.velocity.x > 0 : (e.value?.x ?? 0) > Travel / 2;
            const next = right !== f.rtl();
            // Under a finger it stands at its end at once, only a tap lets it swing
            shown = next;
            slide.set(end(next));
            if (!e.cancelled) change(next);
            // One whose change is refused goes back
            queueMicrotask(() => {
              shown = props.checked;
              if (props.checked !== next) settle();
            });
          }}
        >
          <View
            style={{
              width: 14,
              height: 14,
              borderRadius: 7,
              backgroundColor: props.disabled && f.colors().isDark ? paler(f.tones().onBrand, 0.25) : f.tones().onBrand,
              // It swings a little past its end, but no finger pulls it further than that
              translate: [slide.interpolate({ inputRange: [-60, -1, Travel + 1, 78], outputRange: [-1, -1, Travel + 1, Travel + 1] }), 0],
            }}
          />
        </View>
      }
    />
  );
}

export interface FlymeActionProps extends FlymeRowProps {
  /** In place of the arrow. */
  trailing?: JSX.Element;
  onPress?: () => void;
}

/** Leads on to something. The current value, where there is one, stands below the title. */
export function FlymeAction(props: FlymeActionProps) {
  const own = props.trailing;
  return (
    <FlymeRow
      title={props.title}
      summary={props.summary}
      disabled={props.disabled}
      style={props.style}
      testID={props.testID}
      onPress={props.onPress ? () => props.onPress?.() : undefined}
      trailing={own !== undefined ? <View style={{ flexDirection: "row", alignItems: "center" }}>{own}</View> : props.onPress ? <FlymeArrow /> : undefined}
    />
  );
}

/** What a {@link FlymeAction} shows by itself, for one with other content of its own. */
export function FlymeArrow() {
  const f = useFlyme();
  return <FlymeIcon icon={FlymeIcons.Next} tint={f.tones().strong} />;
}

/** A row that acts at once instead of leading on. It has no arrow and speaks in the accent. */
export function FlymeCommand(props: FlymeRowProps & { onPress: () => void }) {
  const f = useFlyme();
  const ink = () => f.colors().accent;
  return (
    <ToneTouch
      testID={props.testID}
      disabled={props.disabled}
      style={[{ padding: 16 }, f.rowStyle(props.title), props.style]}
      onPress={() => props.onPress()}
    >
      <FlymeText text={props.title} color={props.disabled ? paler(ink(), 0.2) : ink()} size={17} line={22} medium />
      <If when={props.summary?.trim()}>
        <FlymeText text={props.summary!} color={props.disabled ? f.tones().hint : f.colors().secondaryText} size={14} line={20} />
      </If>
    </ToneTouch>
  );
}

export interface FlymeChoiceProps extends Omit<FlymeRowProps, "summary"> {
  options: readonly string[];
  selectedIndex: number;
  /** Stands below the title in place of the chosen option. */
  shown?: string;
  /** A touch on the option that is chosen already counts as well. */
  again?: boolean;
  onSelectedIndexChange?: (index: number) => void;
}

/** One of several. The current value stands below the title, as on every list preference. */
export function FlymeChoice(props: FlymeChoiceProps) {
  const f = useFlyme();
  const open = signal(false);
  return [
    <FlymeRow
      title={props.title}
      summary={props.shown ?? props.options[props.selectedIndex]}
      disabled={props.disabled}
      style={props.style}
      testID={props.testID}
      hasPopup
      state={{ expanded: open() }}
      onPress={() => open.set(true)}
      trailing={<FlymeIcon icon={FlymeIcons.Choice} tint={f.tones().strong} />}
    />,
    <FlymeChoiceSheet
      show={open()}
      title={props.title}
      options={props.options}
      selected={props.selectedIndex}
      again={props.again}
      onDismiss={() => open.set(false)}
      onSelect={(index) => props.onSelectedIndexChange?.(index)}
    />,
  ];
}
