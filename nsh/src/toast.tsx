import { Canvas, context, createAnimatedValue, Easing, type JSX, type Signal, signal, View } from "nsh";
import { FlymeIcons, FlymeText, path } from "./basics";
import { footInset } from "./insets";
import { useFlyme } from "./theme";

interface Note {
  text: string;
  done: boolean;
}

/** The one message that a FlymeScaffold shows at a time. */
export type Toasts = Signal<Note | null>;

export const LocalToasts = context<Toasts | null>(null);

/**
 * Shows short messages on the page. One that is `done` appears with a tick in the middle of the screen.
 * It has to be called below a FlymeScaffold or a {@link FlymeToasts}, anywhere else it shows nothing.
 */
export function rememberFlymeToast(): (text: string, done?: boolean) => void {
  const toasts = LocalToasts();
  return (text, done = false) => toasts?.set({ text, done });
}

/** Shows the messages of what is in it, for a page without a FlymeScaffold. */
export function FlymeToasts(props: { children?: JSX.Element }) {
  const toasts: Toasts = signal<Note | null>(null);
  return (
    <View style={{ flex: 1 }}>
      <LocalToasts.Provider value={toasts}>{props.children}</LocalToasts.Provider>
      <FlymeToastHost toasts={toasts} />
    </View>
  );
}

const Fade: [number, number, number, number] = [0.65, 0, 0.35, 1];
/** The two halves of the motion of CompleteToast, toast_enter and toast_exit. */
const Rise = Easing.out(Easing.quad);
const Fall = Easing.quad;
const wait = (time: number) => new Promise<void>((done) => setTimeout(done, time));

/** `bar` is the height of what stays at the bottom of the page. A message shows above it. */
export function FlymeToastHost(props: { toasts: Toasts; bar?: number }) {
  return (
    <Each of={props.toasts() ? [props.toasts()!] : []} key={(note) => note}>
      {(note) => <Toast note={note()} bar={props.bar ?? 0} over={(mine) => props.toasts() === mine && props.toasts.set(null)} />}
    </Each>
  );
}

function Toast(props: { note: Note; bar: number; over: (note: Note) => void }) {
  const f = useFlyme();
  const note = props.note;
  const fade = createAnimatedValue(0);
  const grow = createAnimatedValue(note.done ? 1 : 0.8);
  const single = signal(true);
  const fading = note.done ? 500 : 150;
  (async () => {
    if (!note.done) grow.timing(1, { duration: 200, easing: [0.3, 1.15, 0.3, 1] });
    await fade.timing(1, { duration: fading, easing: note.done ? Rise : Fade });
    await wait(note.text.length > 24 ? 3500 : 2000);
    await fade.timing(0, { duration: fading, easing: note.done ? Fall : Fade });
    props.over(note);
  })();
  const panel = {
    opacity: fade,
    scale: grow,
  };
  if (note.done)
    return (
      <View style={{pointerEvents: "none", position: "absolute", left: 0, right: 0, top: 0, bottom: 0, alignItems: "center", justifyContent: "center" }}>
        <View
          testID="flyme-toast"
          accessibilityLiveRegion="polite"
          style={{
            ...panel,
            minWidth: 144,
            alignItems: "center",
            gap: 12,
            paddingHorizontal: 16,
            paddingVertical: 24,
            borderRadius: 16,
            backgroundColor: f.colors().cardSurface,
            boxShadow: "0 16px 48px #00000029, 0 0 24px #0000000F",
          }}
        >
          <Canvas
            style={{ width: 30, height: 30 }}
            draw={(cx) => {
              cx.fillStyle = f.colors().accent;
              cx.beginPath();
              cx.arc(15, 15, 15, 0, Math.PI * 2);
              cx.fill();
              cx.scale(30 / 24, 30 / 24);
              cx.fillStyle = f.tones().onBrand;
              cx.fill(path(FlymeIcons.Tick.path));
            }}
          />
          <FlymeText text={note.text} color={f.colors().primaryText} size={14} line={19} medium lines={2} align="center" style={{ maxWidth: 142 }} />
        </View>
      </View>
    );
  return (
    <View
      style={{pointerEvents: "none", position: "absolute", left: 0, right: 0, bottom: footInset() + Math.max(70, props.bar + 12), alignItems: "center" }}
    >
      <View
        testID="flyme-toast"
        accessibilityLiveRegion="polite"
        style={{
          ...panel,
          minWidth: 128,
          alignItems: "center",
          paddingHorizontal: 18,
          paddingVertical: 12,
          borderRadius: 8,
          borderWidth: 0.5,
          borderColor: f.colors().divider,
          backgroundColor: f.colors().cardSurface,
          boxShadow: "0 8px 24px #0000001A, 0 0 8px #0000000A",
        }}
      >
        <FlymeText
          text={note.text}
          color={f.colors().isDark ? "#FFFFFF" : "#000000"}
          size={14}
          line={20}
          medium
          lines={2}
          align={single() ? "center" : "left"}
          style={{ maxWidth: 284 }}
          onTextLayout={({ lines }) => single.set(lines.length <= 1)}
        />
      </View>
    </View>
  );
}
