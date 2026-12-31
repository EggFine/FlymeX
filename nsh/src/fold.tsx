import { computed, createAnimatedValue, effect, type JSX, signal, type StyleProp, Text, type TextLayoutLine, untracked, View, type ViewRef, type ViewStyle } from "nsh";
import { type FlymeGlyph, FlymeIcon, line } from "./basics";
import { FlymeRow, type FlymeRowProps } from "./group";
import { useFlyme } from "./theme";

/** Points down until the row is open. */
const Unfold: FlymeGlyph = { path: line(1.6, 6, 9.2, 12, 14.8, 18, 9.2) };

export interface FlymeFoldProps extends Omit<FlymeRowProps, "disabled"> {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  children?: JSX.Element;
}

type Bezier = [number, number, number, number];
const way = (open: boolean): { duration: number; bezier: Bezier } =>
  open ? { duration: 400, bezier: [0.2, 0, 0.2, 1] } : { duration: 350, bezier: [0.4, 0, 0.4, 1] };

/** ExpandLayout below a row of a list: a touch lets the content out from under it and back again, and the arrow turns with it. */
export function FlymeFold(props: FlymeFoldProps) {
  const f = useFlyme();
  const turn = createAnimatedValue(props.open ? 180 : 0);
  // The content is gone once it is folded away
  const there = signal(props.open);
  const shown = signal(props.open);
  let box: ViewRef | undefined;
  let before = props.open;
  effect(() => {
    const open = props.open;
    if (open === before) return;
    before = open;
    untracked(() => {
      const { duration, bezier } = way(open);
      turn.timing(open ? 180 : 0, { duration, easing: bezier }).then(({ finished }) => {
        if (finished && !before) there.set(false);
      });
      if (open) there.set(true);
      queueMicrotask(() => {
        box?.animateLayout({ type: "bezier", duration, bezier });
        shown.set(open);
      });
    });
  });
  return (
    <View style={props.style}>
      <FlymeRow
        title={props.title}
        summary={props.summary}
        testID={props.testID}
        state={{ expanded: props.open }}
        onPress={() => props.onOpenChange(!props.open)}
        trailing={<FlymeIcon icon={Unfold} tint={f.tones().strong} style={{ rotate: turn }} />}
      />
      <View ref={(node) => (box = node)} style={{ overflow: "hidden", height: shown() ? undefined : 0 }}>
        <If when={there()}>
          <View>{props.children}</View>
        </If>
      </View>
    </View>
  );
}

export interface FlymeFoldTextProps {
  text: string;
  /** How many lines show while it is folded. */
  lines?: number;
  color?: string;
  size?: number;
  line?: number;
  medium?: boolean;
  style?: StyleProp<ViewStyle>;
}

/** FoldableTextView: a text of more than so many `lines` ends early, with a word that says so. A touch opens it, another one closes it. */
export function FlymeFoldText(props: FlymeFoldTextProps) {
  const f = useFlyme();
  const open = signal(false);
  const count = () => props.lines ?? 5;
  const width = signal(0);
  const all = signal<readonly TextLayoutLine[]>([]);
  const end = signal(0);
  let box: ViewRef | undefined;
  const look = () => ({
    color: props.color ?? f.colors().primaryText,
    fontSize: props.size ?? 17,
    lineHeight: props.line ?? 26,
    fontWeight: (props.medium ?? true) ? ("500" as const) : ("400" as const),
  });
  /** As much of the text as fits together with the word at its end, or null where all of it does. */
  const short = computed(() => {
    const lines = all();
    if (lines.length <= count() || !width() || !end()) return null;
    // The lines come without the breaks between them
    let at = 0;
    const next = (line: TextLayoutLine) => {
      const from = props.text.indexOf(line.text, at);
      return from < 0 ? at : from;
    };
    for (const line of lines.slice(0, count() - 1)) {
      at = next(line) + line.text.length;
      if (!line.text.endsWith("\n") && props.text[at] === "\n") at++;
    }
    const last = lines[count() - 1]!;
    const before = next(last);
    const letters = [...last.text.trimEnd()];
    // Every letter counts by its share of the line, wide ones of Chinese as two narrow ones
    const wide = (letter: string) => (letter.codePointAt(0)! > 0x2e7f ? 2 : 1);
    const unit = last.bounds.size.width / Math.max(letters.reduce((sum, it) => sum + wide(it), 0), 1);
    let room = width() - end() - 4;
    let kept = "";
    for (const letter of letters) {
      room -= wide(letter) * unit;
      if (room < 0) break;
      kept += letter;
    }
    return props.text.slice(0, before) + kept.trimEnd();
  });
  const toggle = () => {
    box?.animateLayout({ type: "bezier", duration: 250, bezier: [0.37, 0, 0.63, 1] });
    open.set(!open());
  };
  return (
    <View style={props.style}>
      <View style={{ position: "absolute", left: 0, right: 0, top: 0, height: 0, overflow: "hidden", opacity: 0, pointerEvents: "none" }} accessibilityElementsHidden>
        <Text style={look()} onLayout={({ bounds }) => width.set(bounds.size.width)} onTextLayout={({ lines }) => all.set(lines)}>
          {props.text}
        </Text>
        <View style={{ flexDirection: "row" }}>
          <Text style={look()} onLayout={({ bounds }) => end.set(bounds.size.width)}>
            … {f.texts().unfold}
          </Text>
        </View>
      </View>
      <If when={short() !== null} else={<Text style={look()}>{props.text}</Text>}>
        <View
          ref={(node) => (box = node)}
          role="button"
          accessibilityState={{ expanded: open() }}
          style={{ overflow: "hidden" }}
          onPress={toggle}
        >
          <If
            when={open()}
            else={
              <Text style={look()}>
                {short()}… <Text style={{ color: f.colors().accent, fontWeight: "500" }}>{f.texts().unfold}</Text>
              </Text>
            }
          >
            <Text style={look()}>{props.text}</Text>
          </If>
        </View>
      </If>
    </View>
  );
}
