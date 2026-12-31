import { Canvas, context, createAnimatedValue, type JSX, signal, type StyleProp, View, type ViewStyle } from "nsh";
import { Button } from "nsh/base";
import { FlymeIcon, FlymeIcons, type FlymeGlyph, FlymeText, line, ring } from "./basics";
import { focusRing, IconTouch, Tone, toneHold } from "./press";
import { useFlyme } from "./theme";

/** An empty tray, drawn for this library. */
const Tray: FlymeGlyph = {
  path: [
    line(1.2, 7.2, 5, 3, 13.6),
    line(1.2, 16.8, 5, 21, 13.6),
    line(1.2, 6.8, 5.4, 17.2, 5.4),
    line(1.2, 3, 13, 3, 19.4),
    line(1.2, 21, 13, 21, 19.4),
    line(1.2, 2.4, 18.8, 21.6, 18.8),
    line(1.2, 2.4, 13.4, 8.6, 13.4),
    line(1.2, 15.4, 13.4, 21.6, 13.4),
    line(1.2, 8.2, 13.2, 9.6, 15.8),
    line(1.2, 15.8, 13.2, 14.4, 15.8),
    line(1.2, 9.2, 15.6, 14.8, 15.6),
  ].join(""),
};

export interface FlymeEmptyProps {
  title: string;
  summary?: string;
  /** The name of a button below. */
  action?: string;
  onAction?: () => void;
  /** Has room for 120 by 120 points. `null` leaves it out. */
  icon?: JSX.Element | null;
  style?: StyleProp<ViewStyle>;
}

/** MzPAGEmptyLayout: what a page says while it has no content. It fills its place and stands a little above the middle. The words fade in. */
export function FlymeEmpty(props: FlymeEmptyProps) {
  const f = useFlyme();
  const fade = createAnimatedValue(0);
  fade.timing(1, { duration: 500, easing: [0.33, 0, 0.67, 1] });
  return (
    <View style={[{ flex: 1, alignItems: "center" }, props.style]}>
      <View style={{ flexGrow: 57 }} />
      <If when={props.icon !== null}>
        <View style={{ width: 120, height: 120, alignItems: "center", justifyContent: "center" }}>
          {props.icon ?? <FlymeIcon icon={Tray} tint={f.tones().mark} size={80} />}
        </View>
      </If>
      <View style={{ opacity: fade, alignItems: "center", paddingHorizontal: 64 }}>
        <FlymeText text={props.title} color={f.colors().secondaryText} size={14} line={20} medium align="center" />
        <If when={props.summary?.trim()}>
          <FlymeText text={props.summary!} color={f.colors().secondaryText} size={14} line={20} align="center" style={{ marginTop: 4 }} />
        </If>
        <If when={props.action}>
          <IconTouch style={{ marginTop: 24, borderRadius: 13 }} onPress={() => props.onAction?.()}>
            <View
              style={{
                minWidth: 56,
                minHeight: 26,
                alignItems: "center",
                justifyContent: "center",
                paddingHorizontal: 15,
                paddingVertical: 3,
                borderRadius: 13,
                backgroundColor: f.tones().soft,
              }}
            >
              <FlymeText text={props.action!} color={f.colors().accent} size={13} line={18} medium align="center" />
            </View>
          </IconTouch>
        </If>
      </View>
      <View style={{ flexGrow: 100 }} />
    </View>
  );
}

/** PageIndicator: a dot for each of `count` pages that lie side by side. The one of `page`, counted from 0, stands out. */
export function FlymePageDots(props: { count: number; page: number; style?: StyleProp<ViewStyle> }) {
  const f = useFlyme();
  const color = (on: boolean) => (f.colors().isDark ? (on ? "#EBEBF5" : "#88888C") : on ? "#8A8A8E" : "#D2D2D2");
  return (
    <View role="image" accessibilityLabel={f.texts().pageOf(props.page + 1, props.count)} style={[{ flexDirection: "row", gap: 10 }, props.style]}>
      <Each of={Array.from({ length: props.count }, (_, i) => i)}>
        {(i) => (
          <View
            style={{
              width: 6,
              height: 6,
              borderRadius: 3,
              backgroundColor: color(i() === props.page),
              transitionProperty: "background-color",
              transitionDuration: 200,
              transitionTimingFunction: "cubic-bezier(0.37, 0, 0.63, 1)",
            }}
          />
        )}
      </Each>
    </View>
  );
}

/** An exclamation mark in a ring, drawn for this library. */
const Warning: FlymeGlyph = { path: ring(12, 12, 10.5, 8.3) + line(2.4, 12, 6.8, 12, 13.6) + ring(12, 16.6, 1.4) };

export interface FlymeNoticeProps {
  text: string;
  /** The word at its end. Without one there is an arrow, and the whole bar leads on. */
  action?: string;
  onAction?: () => void;
  warning?: boolean;
  /** A cross takes it away. */
  onClose?: () => void;
  style?: StyleProp<ViewStyle>;
}

/** ContentToastLayout: something the reader should know, above the content of a page. */
export function FlymeNotice(props: FlymeNoticeProps) {
  const f = useFlyme();
  const red = "#DB594C";
  const end = () => (props.onClose ? 8 : 18);
  const hold = toneHold();
  const look = (): ViewStyle => ({
    flexDirection: "row",
    alignItems: "center",
    alignSelf: "center",
    width: "100%",
    maxWidth: 320,
    minHeight: 50,
    paddingLeft: 18,
    paddingRight: props.onClose ? 8 : 0,
    borderRadius: 8,
    backgroundColor: props.warning && !f.colors().isDark ? "#F2F2F2" : f.colors().cardSurface,
    boxShadow: "0 10px 30px #00000014, 0 0 12px #0000000A",
  });
  const content = () => [
    <If when={props.warning}>
      <FlymeIcon icon={Warning} tint={red} size={16} style={{ marginRight: 8 }} />
    </If>,
    <FlymeText
      text={props.text}
      color={props.warning ? red : f.colors().primaryText}
      size={14}
      line={21}
      medium
      style={{ flex: 1, marginVertical: 18 }}
    />,
    <If when={props.onAction && props.action}>
      <IconTouch style={{ paddingLeft: 20, paddingRight: end(), paddingVertical: 12 }} onPress={() => props.onAction?.()}>
        <FlymeText text={props.action!} color={f.colors().accent} size={14} line={19} medium lines={1} />
      </IconTouch>
    </If>,
    <If when={props.onAction && !props.action}>
      <FlymeIcon icon={FlymeIcons.Next} tint={props.warning ? red : f.tones().strong} style={{ marginLeft: 20, marginRight: end() }} />
    </If>,
    <If when={!props.onAction && !props.onClose}>
      <View style={{ width: 18 }} />
    </If>,
    <If when={props.onClose}>
      <FlymeCross tint={f.tones().strong} onPress={() => props.onClose?.()} />
    </If>,
  ];
  // The whole bar leads on where no word does
  const leads = !!props.onAction && !props.action;
  return (
    <View accessibilityLiveRegion="polite" style={[{ padding: 20 }, props.style]}>
      {leads ? (
        <Button style={look()} focusVisibleStyle={focusRing(f.colors().accent)} onPressDown={hold.down} onPressUp={hold.up} onPress={() => props.onAction?.()}>
          <Tone hold={hold} round={8} />
          {content()}
        </Button>
      ) : (
        <View style={look()}>{content()}</View>
      )}
    </View>
  );
}

/** A small cross with 10 points to touch around it. */
export function FlymeCross(props: { tint: string; onPress: () => void }) {
  const f = useFlyme();
  return (
    <IconTouch accessibilityLabel={f.texts().close} style={{ padding: 10 }} onPress={() => props.onPress()}>
      <FlymeIcon icon={FlymeIcons.Clear} tint={props.tint} size={16} />
    </IconTouch>
  );
}

/** Where a badge lies on something: how wide the line around it is, and how far a number stands off the upper outer corner. */
export const LocalBadge = context<{ edge: number; dx: number; dy: number } | null>(null);

export interface FlymeBadgeProps {
  /** A short word. Without one, and without a `count`, there is only a dot. */
  text?: string;
  /** How many there are. None at all shows nothing. */
  count?: number;
  /** More than this show as `99+`. */
  max?: number;
  style?: StyleProp<ViewStyle>;
}

/** NewMessageView: a short word or a number on red, or only a dot. */
export function FlymeBadge(props: FlymeBadgeProps) {
  const f = useFlyme();
  const place = LocalBadge();
  const size = signal({ width: 0, height: 0 });
  const max = () => props.max ?? 99;
  const words = () => props.text || (props.count === undefined ? "" : props.count > max() ? `${max()}+` : `${props.count}`);
  const ink = () => (f.colors().isDark ? "#FFEDEA" : "#FFFFFF");
  const edge = place?.edge ?? 0;
  const rim = (): ViewStyle => (edge ? { padding: edge, borderRadius: 99, backgroundColor: ink() } : {});
  const corner = (dot: boolean): ViewStyle => {
    if (!place) return {};
    if (dot) return { position: "absolute", right: 0, top: 0 };
    const { width, height } = size();
    // It lies around the corner without taking up room
    return { position: "absolute", left: "100%", marginLeft: place.dx - width / 2, top: place.dy - height / 2, opacity: width ? 1 : 0 };
  };
  return (
    <If when={props.count === undefined || props.count > 0}>
      <If
        when={words()}
        else={
          <View role="image" accessibilityLabel={f.texts().unread} style={[rim(), corner(true), props.style]}>
            <View style={{ width: 8, height: 8, borderRadius: 4, backgroundColor: f.tones().error }} />
          </View>
        }
      >
        <View onLayout={({ bounds }) => size.set(bounds.size)} style={[rim(), corner(false), props.style]}>
          <View
            style={{
              minWidth: 18,
              minHeight: 18,
              alignItems: "center",
              justifyContent: "center",
              paddingHorizontal: edge ? 3 : 5,
              paddingVertical: 2,
              borderRadius: 9,
              backgroundColor: f.tones().error,
            }}
          >
            <FlymeText text={words()} color={ink()} size={10} line={14} lines={1} style={{ fontWeight: "700" }} />
          </View>
        </View>
      </If>
    </If>
  );
}

/**
 * NewBadgeView: lays a {@link FlymeBadge} on the upper outer corner of an icon, set off by a fine line. A dot stays inside the corner,
 * and a number reaches beyond it without taking up room.
 */
export function FlymeBadgeBox(props: { badge: JSX.Element; style?: StyleProp<ViewStyle>; children?: JSX.Element }) {
  return (
    <View style={[{ alignSelf: "center" }, props.style]}>
      {props.children}
      <LocalBadge.Provider value={{ edge: 1, dx: -2, dy: 3 }}>{props.badge}</LocalBadge.Provider>
    </View>
  );
}

/** Three dots that go down and up, one a little after the other: SwimmingAnimationView. */
export function SwimmingDots() {
  const f = useFlyme();
  const frames = (i: number) => {
    const value = createAnimatedValue(0);
    const play = () =>
      value.keyframes(
        [
          { offset: 0, value: 0, easing: [0.66, 0, 0.67, 1] },
          { offset: 450 / 970, value: 1, easing: [0.33, 0, 0.27, 1] },
          { offset: 1, value: 0 },
        ],
        { duration: 970, iterations: "infinite" },
      );
    if (i) setTimeout(play, 83 * i);
    else play();
    return value;
  };
  const dots = [0, 1, 2].map(frames);
  return (
    <Canvas
      style={{ width: 48, height: 17 }}
      draw={(cx) => {
        cx.fillStyle = f.colors().accent;
        dots.forEach((dot, i) => {
          cx.beginPath();
          cx.arc(5 + 19 * i, dot.interpolate({ inputRange: [0, 1], outputRange: [5, 12] }), 5, 0, Math.PI * 2);
          cx.fill();
        });
      }}
    />
  );
}
