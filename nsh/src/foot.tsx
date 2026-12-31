import { type AnimatedNode, createAnimatedValue, type JSX, signal, type StyleProp, View, type ViewStyle, windowSize } from "nsh";
import { type FlymeGlyph, FlymeIcon, FlymeText } from "./basics";
import { insets } from "./insets";
import { IconTouch } from "./press";
import { LocalBadge } from "./status";
import { useFlyme } from "./theme";

/** A section of the app in a {@link FlymeBottomBar}. */
export interface FlymeBottomItem {
  text: string;
  icon: FlymeGlyph;
  /** Stands in place of the icon while the section is open. */
  selectedIcon?: FlymeGlyph;
  disabled?: boolean;
  /** A FlymeBadge. It lies on the upper outer corner of the icon: a dot within it, a number around it. */
  badge?: () => JSX.Element;
}

export interface FlymeBottomBarProps {
  items: readonly FlymeBottomItem[];
  selected: number;
  onSelect: (index: number) => void;
  style?: StyleProp<ViewStyle>;
}

/** What {@link FlymeBottomBar} and {@link FlymeSelectActions} stand on. Its ground reaches behind the navigation bar. */
function FootBar(props: { away?: AnimatedNode; tabs?: boolean; style?: StyleProp<ViewStyle>; children?: JSX.Element }) {
  const f = useFlyme();
  return (
    <View style={[{ paddingLeft: 20 + insets().left, paddingRight: 20 + insets().right }, props.style]}>
      <View style={{ position: "absolute", left: 0, right: 0, top: 0, height: 400, backgroundColor: f.colors().pageBackground }} />
      <View role={props.tabs ? "tablist" : "toolbar"} style={{ flexDirection: "row", alignItems: "center", translate: [0, props.away ?? 0] }}>
        {props.children}
      </View>
    </View>
  );
}

/** In a window that is wider than high, the name stands beside the icon. */
function BarItem(props: {
  text: string;
  icon: FlymeGlyph;
  ink: string;
  tab?: boolean;
  selected?: boolean;
  disabled?: boolean;
  badge?: () => JSX.Element;
  onPress: () => void;
}) {
  const wide = () => windowSize().width > windowSize().height;
  return (
    <IconTouch
      role={props.tab ? "tab" : "button"}
      selected={props.tab ? props.selected : undefined}
      disabled={props.disabled}
      style={{ flex: 1, minHeight: 64 }}
      onPress={() => props.onPress()}
    >
      <View style={{ flexDirection: wide() ? "row" : "column", alignItems: "center", justifyContent: "center", gap: wide() ? 8 : 2 }}>
        <View>
          <FlymeIcon icon={props.icon} tint={props.ink} />
          <If when={props.badge}>
            {(badge) => <LocalBadge.Provider value={{ edge: 0, dx: 0, dy: 0 }}>{badge()()}</LocalBadge.Provider>}
          </If>
        </View>
        <FlymeText text={props.text} color={props.ink} size={10} line={13} medium lines={1} style={{ marginHorizontal: 5 }} />
      </View>
    </IconTouch>
  );
}

/** BottomNavigationView: the main sections of an app, for the foot of a FlymeScaffold. */
export function FlymeBottomBar(props: FlymeBottomBarProps) {
  const f = useFlyme();
  return (
    <FootBar tabs style={props.style}>
      <Each of={props.items}>
        {(item, index) => {
          const on = () => index() === props.selected;
          return (
            <BarItem
              tab
              text={item().text}
              icon={on() ? (item().selectedIcon ?? item().icon) : item().icon}
              ink={item().disabled ? f.tones().hint : on() ? f.colors().accent : f.colors().primaryText}
              selected={on()}
              disabled={item().disabled}
              badge={item().badge}
              onPress={() => props.onSelect(index())}
            />
          );
        }}
      </Each>
    </FootBar>
  );
}

/** Something that {@link FlymeSelectActions} can do with everything that is chosen. */
export interface FlymeSelectAction {
  text: string;
  icon: FlymeGlyph;
  disabled?: boolean;
  onPress: () => void;
}

/** The split action bar: what can be done with the chosen things, for the foot of a FlymeScaffold. It rises as it appears. */
export function FlymeSelectActions(props: { actions: readonly FlymeSelectAction[]; style?: StyleProp<ViewStyle> }) {
  const f = useFlyme();
  const away = createAnimatedValue(64);
  away.timing(0, { duration: 260, easing: [0.2, 0.028, 0.1, 1] });
  return (
    <FootBar away={away} style={props.style}>
      <Each of={props.actions}>
        {(action) => (
          <BarItem
            text={action().text}
            icon={action().icon}
            ink={action().disabled ? f.tones().hint : f.colors().primaryText}
            disabled={action().disabled}
            onPress={() => action().onPress()}
          />
        )}
      </Each>
    </FootBar>
  );
}

export interface FlymeSelectBarProps {
  /** Shows until something is chosen. */
  title: string;
  count: number;
  total: number;
  onCancel: () => void;
  /** Takes everything, or nothing once everything is chosen. */
  onSelectAll: (all: boolean) => void;
  style?: StyleProp<ViewStyle>;
}

/** MultiChoiceView: stands in place of the title while several things of a list are being chosen, as `titleBar` of a FlymeScaffold. */
export function FlymeSelectBar(props: FlymeSelectBarProps) {
  const f = useFlyme();
  const all = () => props.total > 0 && props.count >= props.total;
  const there = createAnimatedValue(0);
  there.timing(1, { duration: 200 });
  const room = signal(0);
  const sides = signal<readonly [number, number]>([0, 0]);
  const middle = signal(0);
  // In the middle of the bar, unless it would touch one of the two texts
  const shift = () => {
    const [start, end] = sides();
    const centred = (room() - middle()) / 2;
    return centred >= start && centred + middle() <= room() - end ? (end - start) / 2 : 0;
  };
  const word = (text: () => string, side: 0 | 1, disabled: () => boolean, press: () => void) => (
    <View
      style={{ paddingLeft: side ? 7 : 12, paddingRight: side ? 12 : 7, maxWidth: "40%" }}
      onLayout={({ bounds }) => sides.update(([start, end]) => (side ? [start, bounds.size.width] : [bounds.size.width, end]))}
    >
      <IconTouch disabled={disabled()} style={{ paddingHorizontal: 6, paddingVertical: 13 }} onPress={press}>
        <FlymeText text={text()} color={disabled() ? f.tones().hint : f.colors().primaryText} size={17} line={22} medium lines={1} />
      </IconTouch>
    </View>
  );
  return (
    <View
      style={[{ flexDirection: "row", alignItems: "center", minHeight: 64, opacity: there }, props.style]}
      onLayout={({ bounds }) => room.set(bounds.size.width)}
    >
      {word(() => f.texts().cancel, 0, () => false, () => props.onCancel())}
      <View accessibilityLiveRegion="polite" style={{ flex: 1, alignItems: "center", translate: [shift(), 0] }}>
        <FlymeText
          role="header"
          text={props.count > 0 ? f.texts().selected(props.count) : props.title}
          color={f.colors().primaryText}
          size={20}
          line={26}
          medium
          lines={2}
          align="center"
          onLayout={({ bounds }) => middle.set(bounds.size.width)}
        />
      </View>
      {word(() => (all() ? f.texts().selectNone : f.texts().selectAll), 1, () => props.total <= 0, () => props.onSelectAll(!all()))}
    </View>
  );
}
