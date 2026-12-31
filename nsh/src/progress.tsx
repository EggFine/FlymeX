import { type AnimatedNode, Canvas, type CanvasRenderingContext2D, createAnimatedValue, effect, signal, type StyleProp, untracked, View, type ViewStyle } from "nsh";
import { Button } from "nsh/base";
import { FlymeIcon, type FlymeGlyph, FlymeText } from "./basics";
import { during, focusRing, IconTouch, spring, springHold, Tone, toneHold } from "./press";
import { useFlyme } from "./theme";

const Turn = Math.PI / 180;

/** What a line or a ring of progress has not reached yet. */
const groove = (dark: boolean) => (dark ? "#FFFFFF26" : "#00000026");

/** Nothing of nothing is not a number, and counts as nothing here. */
const part = (progress: number) => (Number.isNaN(progress) ? 0 : Math.min(Math.max(progress, 0), 1));

const told = (progress: number | null) => (progress === null ? undefined : { min: 0, max: 100, now: Math.round(part(progress) * 100) });

/** Runs from 0 to 1 again and again. */
function again(duration: number) {
  const value = createAnimatedValue(0);
  value.keyframes([0, 1], { duration, easing: "linear", iterations: "infinite" });
  return value;
}

type Stroke = number | AnimatedNode;

function arc(cx: CanvasRenderingContext2D, size: number, line: number, color: string, from: Stroke, to: Stroke, cap: "butt" | "round") {
  cx.strokeStyle = color;
  cx.lineWidth = line;
  cx.lineCap = cap;
  cx.beginPath();
  cx.arc(size / 2, size / 2, (size - line) / 2, from, to);
  cx.stroke();
}

/** The ring of LoadingView, which grows and shrinks while it turns. */
export function FlymeTurningRing(props: { line: number; ground?: string; style?: StyleProp<ViewStyle> }) {
  const f = useFlyme();
  const turn = again(1760);
  // Where the line begins and ends, in degrees. It runs back from its start.
  const start = turn.interpolate({ inputRange: [0, 0.5, 1], outputRange: [-90 * Turn, 330 * Turn, 630 * Turn] });
  const end = turn.interpolate({ inputRange: [0, 0.5, 1], outputRange: [-90.5 * Turn, 186 * Turn, 629.5 * Turn] });
  return (
    <Canvas
      accessibilityElementsHidden
      style={[{ pointerEvents: "none" }, props.style]}
      draw={(cx, { width, height }) => {
        const size = Math.min(width, height);
        cx.translate((width - size) / 2, (height - size) / 2);
        arc(cx, size, props.line, props.ground ?? f.tones().soft, 0, Math.PI * 2, "butt");
        arc(cx, size, props.line, f.colors().accent, end, start, "round");
      }}
    />
  );
}

/** LoadingView with the text below its ring. */
export function FlymeLoading(props: { style?: StyleProp<ViewStyle> }) {
  const f = useFlyme();
  return (
    <View role="progressbar" accessibilityLabel={f.texts().loading} style={[{ alignItems: "center", gap: 6 }, props.style]}>
      <FlymeTurningRing line={3.5} style={{ width: 26, height: 26 }} />
      <FlymeText text={f.texts().loading} color={f.colors().secondaryText} size={14} line={19} medium />
    </View>
  );
}

export interface FlymeProgressProps {
  /** From 0 to 1. While it is not known, which is null, the line fills up again and again and the ring turns. */
  progress: number | null;
  /** A screen reader announces it as this. */
  label?: string;
  style?: StyleProp<ViewStyle>;
}

/** Widget.Flyme.Light.ProgressBar.Horizontal: a thin line. */
export function FlymeProgressBar(props: FlymeProgressProps) {
  const f = useFlyme();
  const time = again(3500);
  return (
    <Canvas
      role="progressbar"
      accessibilityLabel={props.label}
      accessibilityValue={told(props.progress)}
      style={[{ height: 2.4 }, props.style]}
      draw={(cx, { width, height }) => {
        if (f.rtl()) {
          cx.translate(width, 0);
          cx.scale(-1, 1);
        }
        cx.fillStyle = groove(f.colors().isDark);
        cx.fillRect(0, 0, width, height);
        cx.fillStyle = f.colors().accent;
        cx.fillRect(0, 0, props.progress === null ? time.interpolate({ inputRange: [0, 1], outputRange: [0, width] }) : width * part(props.progress), height);
      }}
    />
  );
}

export interface FlymeProgressRingProps extends FlymeProgressProps {
  /** Stands in the middle, for example the percentage. */
  text?: string;
  /** Stands in the middle in place of a text. */
  icon?: FlymeGlyph;
  /** How wide the line is. */
  line?: number;
}

/** CircleProgressBar: a ring that fills clockwise from the top. It grows with what stands in it, or takes the size of `style`. */
export function FlymeProgressRing(props: FlymeProgressRingProps) {
  const f = useFlyme();
  const line = () => props.line ?? 3;
  const least = () => (props.text === undefined && props.icon === undefined ? 26 : 56);
  const fill: ViewStyle = { position: "absolute", left: 0, right: 0, top: 0, bottom: 0 };
  return (
    <View
      role="progressbar"
      accessibilityLabel={props.label ?? props.text}
      accessibilityValue={told(props.progress)}
      style={[{ minWidth: least(), minHeight: least(), aspectRatio: 1, alignItems: "center", justifyContent: "center" }, props.style]}
    >
      <If
        when={props.progress === null}
        else={
          <Canvas
            style={fill}
            draw={(cx, { width, height }) => {
              const size = Math.min(width, height);
              const share = part(props.progress ?? 0);
              cx.translate((width - size) / 2, (height - size) / 2);
              arc(cx, size, line(), groove(f.colors().isDark), 0, Math.PI * 2, "butt");
              if (share > 0) arc(cx, size, line(), f.colors().accent, -90 * Turn, (360 * share - 90) * Turn, "butt");
            }}
          />
        }
      >
        <FlymeTurningRing line={line()} ground={groove(f.colors().isDark)} style={fill} />
      </If>
      <If when={props.text !== undefined}>
        <FlymeText text={props.text!} color={f.colors().primaryText} size={14} line={19} medium lines={1} style={{ margin: line() + 6 }} />
      </If>
      <If when={props.text === undefined ? props.icon : undefined}>
        {(icon) => <FlymeIcon icon={icon()} tint={f.colors().accent} style={{ margin: line() + 6 }} />}
      </If>
    </View>
  );
}

/** What a {@link FlymeProgressButton} stands at. */
export type FlymeProgressState = "ready" | "running" | "done" | "failed";

export interface FlymeProgressButtonProps {
  text: string;
  state: FlymeProgressState;
  /** From 0 to 1. While it is null, the ring turns and the wide button stays empty. */
  progress?: number | null;
  /** Spans its place, keeps its text and fills from the start. */
  wide?: boolean;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
  testID?: string;
  /** A touch counts in every state, so that it can stop the work or try again. */
  onPress: () => void;
}

const Morph: [number, number, number, number] = [0.2, 0.38, 0.1, 1];

/**
 * A button that shows how far its work has come. CircularProgressButton is a small capsule that shrinks to a ring while it is
 * `running`, InstallProgressBar is the `wide` one.
 */
export function FlymeProgressButton(props: FlymeProgressButtonProps) {
  const running = () => props.state === "running";
  const share = () => (running() ? part(props.progress ?? 0) : 0);
  const filled = createAnimatedValue(share());
  let before = share();
  effect(() => {
    const to = share();
    const wide = untracked(() => props.wide);
    // One that starts over does not run backwards
    if (to === 0 || to < before - 0.1) filled.set(to);
    // News may come faster than a curve would end, a spring only takes a new direction
    else if (to !== before) filled.spring(to, spring(1, wide ? 170 : 70));
    before = to;
  });
  // Whether it is wide is settled when it is made
  return props.wide ? <WideProgress button={props} running={running()} filled={filled} /> : <SmallProgress button={props} running={running()} filled={filled} />;
}

interface Inner {
  button: FlymeProgressButtonProps;
  running: boolean;
  filled: AnimatedNode;
}

function WideProgress(props: Inner) {
  const f = useFlyme();
  const size = springHold();
  const tone = toneHold();
  const width = signal(0);
  const color = () => (props.button.state === "failed" ? f.tones().error : f.colors().accent);
  // How far the filled part is drawn back to the start
  const back = (sign: number) => (props.running ? props.filled.interpolate({ inputRange: [0, 1], outputRange: [(f.rtl() ? -sign : sign) * width(), 0], extrapolate: "clamp" }) : 0);
  const label = (ink: () => string) => (
    <FlymeText text={props.button.text} color={ink()} size={16} line={22} medium lines={1} align="center" />
  );
  const place: ViewStyle = { alignItems: "center", justifyContent: "center", minHeight: 38, paddingHorizontal: 16, paddingVertical: 8 };
  return (
    <Button
      testID={props.button.testID}
      disabled={props.button.disabled}
      busy={props.running}
      accessibilityValue={props.running ? told(props.button.progress ?? null) : undefined}
      onPress={() => props.button.onPress()}
      onPressDown={() => {
        size.down();
        tone.down();
      }}
      onPressUp={() => {
        size.up();
        tone.up();
      }}
      onLayout={({ bounds }) => width.set(bounds.size.width)}
      focusVisibleStyle={focusRing(f.colors().accent, 2)}
      style={[{ borderRadius: 12, overflow: "hidden", backgroundColor: f.tones().track, scale: during(size, 0.95) }, props.button.style]}
    >
      <View style={place}>{label(() => (props.button.disabled ? f.tones().offText : color()))}</View>
      <If when={!props.button.disabled}>
        <View
          accessibilityElementsHidden
          style={{ position: "absolute", left: 0, right: 0, top: 0, bottom: 0, overflow: "hidden", pointerEvents: "none", translate: [back(-1), 0] }}
        >
          <View
            style={[
              place,
              {
                flex: 1,
                translate: [back(1), 0],
                backgroundColor: color(),
                transitionProperty: "background-color",
                transitionDuration: 240,
                transitionTimingFunction: "cubic-bezier(0.2, 0.38, 0.1, 1)",
              },
            ]}
          >
            {label(() => f.tones().onBrand)}
          </View>
        </View>
      </If>
      <Tone hold={tone} round={12} />
    </Button>
  );
}

function SmallProgress(props: Inner) {
  const f = useFlyme();
  const morph = createAnimatedValue(props.running ? 1 : 0);
  // The ring only shows once the button has become one
  const there = signal(props.running);
  // The button keeps its width and its last words while it is a ring
  let words = props.button.text;
  const kept = () => (props.running ? words : (words = props.button.text));
  let shown = props.running;
  effect(() => {
    const now = props.running;
    if (now === shown) return;
    shown = now;
    there.set(false);
    morph.timing(now ? 1 : 0, { duration: 240, easing: Morph }).then(({ finished }) => {
      if (finished && now && shown) there.set(true);
    });
  });
  const turns = () => (props.button.progress ?? null) === null;
  const color = () => (props.button.state === "failed" ? f.tones().error : f.colors().accent);
  const between = (from: number, to: number) => morph.interpolate({ inputRange: [0, 1], outputRange: [from, to] });
  const fill: ViewStyle = { position: "absolute", left: 0, right: 0, top: 0, bottom: 0 };
  return (
    <IconTouch
      testID={props.button.testID}
      disabled={props.button.disabled}
      busy={props.running}
      accessibilityLabel={props.button.text}
      accessibilityValue={props.running ? told(props.button.progress ?? null) : undefined}
      style={[{ borderRadius: 13 }, props.button.style]}
      onPress={() => props.button.onPress()}
    >
      <View style={{ minWidth: 56, minHeight: 26, alignItems: "center", justifyContent: "center", paddingHorizontal: 12, paddingVertical: 4 }}>
        <Canvas
          style={fill}
          draw={(cx, { width, height }) => {
            const least = Math.min(width, height);
            const left = between(0, (width - least) / 2);
            const wide = between(width, least);
            cx.globalAlpha = between(props.button.disabled ? 0.2 : 1, 0);
            cx.fillStyle = color();
            cx.beginPath();
            cx.roundRect(left, 0, wide, height, height / 2);
            cx.fill();
            cx.globalAlpha = between(0, 1);
            cx.strokeStyle = f.tones().mark;
            cx.lineWidth = 3;
            cx.beginPath();
            cx.roundRect(between(1.5, (width - least) / 2 + 1.5), 1.5, between(width - 3, least - 3), height - 3, (height - 3) / 2);
            cx.stroke();
          }}
        />
        <If when={there() && !turns()}>
          <Canvas
            style={fill}
            draw={(cx, { width, height }) => {
              cx.translate((width - height) / 2, 0);
              const end = props.filled.interpolate({ inputRange: [0, 1], outputRange: [-89.9 * Turn, 270 * Turn] });
              arc(cx, height, 3, f.colors().accent, -90 * Turn, end, "round");
            }}
          />
        </If>
        <If when={there() && turns()}>
          <FlymeTurningRing line={3} ground="#00000000" style={fill} />
        </If>
        <View style={{ opacity: between(1, 0) }}>
          <FlymeText
            text={kept()}
            color={props.button.disabled ? f.tones().offText : f.tones().onBrand}
            size={12}
            line={16}
            medium
            lines={1}
          />
        </View>
      </View>
    </IconTouch>
  );
}

