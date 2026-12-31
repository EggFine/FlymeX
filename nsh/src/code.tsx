import { Canvas, createAnimatedValue, Easing, effect, type KeyEvent, platform, type StyleProp, View, type ViewRef, type ViewStyle } from "nsh";
import { Button, Input } from "nsh/base";
import { area, FlymeText, line, path } from "./basics";
import { tick } from "./haptics";
import { during, focusRing, springHold, Tone, toneHold } from "./press";
import { useFlyme } from "./theme";

export interface FlymeCodeInputProps {
  title: string;
  value: string;
  length?: number;
  /** Takes the place of the title and shakes. It should be left out again before it can shake once more. */
  error?: string;
  /** Without its own pad a touch opens the keyboard of the system. */
  pad?: boolean;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
  onValueChange: (value: string) => void;
  /** Every digit is there. */
  onFull?: (value: string) => void;
}

const Swing = Easing.inOut(Easing.sin);
const KeyGround = area(3, 0, 12, 10.5, 0, 34, 0, 34, 24, 10.5, 24);
const KeyCross = line(2, 16.5, 7.5, 25.5, 16.5) + line(2, 16.5, 16.5, 25.5, 7.5);

/** SystemLockView: a short code of digits, shown as discs that fill up. */
export function FlymeCodeInput(props: FlymeCodeInputProps) {
  const f = useFlyme();
  const length = () => props.length ?? 6;
  const shake = createAnimatedValue(0);
  let wrong = false;
  effect(() => {
    const now = props.error !== undefined;
    // To one side and back, less far each time
    if (now && !wrong)
      shake.keyframes(
        [
          { offset: 0, value: 0, easing: Swing },
          { offset: 126 / 417, value: 7.6, easing: Swing },
          { offset: 197 / 417, value: -4.4, easing: Swing },
          { offset: 265 / 417, value: 2.8, easing: Swing },
          { offset: 1, value: 0 },
        ],
        { duration: 417 },
      );
    wrong = now;
  });
  const enter = (text: string) => {
    const next = text.replace(/[^0-9]/g, "").slice(0, length());
    if (props.disabled || next === props.value) return;
    props.onValueChange(next);
    if (next.length === length()) props.onFull?.(next);
  };
  // A keyboard with keys still writes into it, the one on the screen stays away
  const keys = (e: KeyEvent) => {
    if (e.modifiers.control || e.modifiers.alt || e.modifiers.platform) return;
    if (/^[0-9]$/.test(e.key)) enter(props.value + e.key);
    else if (e.key === "Backspace") enter(props.value.slice(0, -1));
  };
  const discs = () => (
    <View style={{ flexDirection: "row", direction: "ltr", opacity: props.disabled ? 0.4 : 1, pointerEvents: "none" }}>
      <Each of={Array.from({ length: length() }, (_, i) => i)}>
        {(i) => (
          <View
            style={{
              width: 10,
              height: 10,
              margin: 5,
              borderRadius: 5,
              backgroundColor: i() < props.value.length ? f.colors().secondaryText : f.tones().mark,
            }}
          />
        )}
      </Each>
    </View>
  );
  const count = () => `${props.value.length} / ${length()}`;
  let field: ViewRef | undefined;
  const pad = props.pad ?? true;
  return (
    <View style={[{ alignItems: "center" }, props.style]} onKeyDown={pad ? keys : undefined}>
      <View accessibilityLiveRegion={props.error ? "polite" : undefined} style={{ paddingHorizontal: 24, translate: [shake, 0] }}>
        <FlymeText text={props.error ?? props.title} color={f.colors().primaryText} size={20} line={26} medium align="center" />
      </View>
      {pad ? (
        <View
          ref={(node) => {
            field = node;
            // The keys write at once, a phone has none
            if (platform.desktop) queueMicrotask(() => field?.focus());
          }}
          focusable={!props.disabled}
          role="image"
          accessibilityLabel={`${props.title}, ${count()}`}
          style={{ paddingVertical: 14, paddingHorizontal: 12, borderRadius: 8 }}
          focusVisibleStyle={focusRing(f.colors().accent)}
        >
          {discs()}
        </View>
      ) : (
        <View style={{ paddingVertical: 14 }}>
          {discs()}
          <Input
            value={props.value}
            onChange={({ value }) => enter(value)}
            keyboardType="number-pad"
            maxLength={length()}
            masked
            autoCorrect={false}
            disabled={props.disabled}
            accessibilityLabel={props.title}
            style={{
              position: "absolute",
              left: -12,
              right: -12,
              top: 0,
              bottom: 0,
              color: "#00000000",
              caretColor: "#00000000",
              selectionColor: "#00000000",
              fontSize: 15,
              borderRadius: 8,
            }}
            focusVisibleStyle={focusRing(f.colors().accent)}
          />
        </View>
      )}
      <If when={pad}>
        <Pad
          disabled={!!props.disabled}
          filled={props.value.length > 0}
          onDigit={(digit) => enter(props.value + digit)}
          onDelete={() => enter(props.value.slice(0, -1))}
          onClear={() => enter("")}
        />
      </If>
    </View>
  );
}

/** LockDigitView with the key that takes back a digit. A long touch on that one takes back all of them. */
function Pad(props: { disabled: boolean; filled: boolean; onDigit: (digit: string) => void; onDelete: () => void; onClear: () => void }) {
  const f = useFlyme();
  const digit = (key: string) => {
    const hold = toneHold();
    return (
      <Button
        disabled={props.disabled}
        style={{ width: 72, height: 72, borderRadius: 36, alignItems: "center", justifyContent: "center", backgroundColor: f.tones().track }}
        focusVisibleStyle={focusRing(f.colors().accent)}
        onPressDown={hold.down}
        onPressUp={hold.up}
        onPress={() => {
          tick();
          props.onDigit(key);
        }}
      >
        <Tone hold={hold} round={36} />
        <FlymeText text={key} color={props.disabled ? f.tones().hint : f.colors().primaryText} size={26} line={34} />
      </Button>
    );
  };
  return (
    <View style={{ width: "100%", maxWidth: 324, marginTop: 21, direction: "ltr" }}>
      <Each of={["123", "456", "789", " 0<"]}>
        {(row) => (
          <View style={{ flexDirection: "row", alignItems: "center", height: 115 }}>
            <Each of={row().split("")}>
              {(key) => (
                <View style={{ flex: 1, alignItems: "center" }}>
                  <If when={key() === "<"}>
                    <DeleteKey {...props} />
                  </If>
                  <If when={key() !== "<" && key() !== " "}>{digit(key())}</If>
                </View>
              )}
            </Each>
          </View>
        )}
      </Each>
    </View>
  );
}

function DeleteKey(props: { disabled: boolean; filled: boolean; onDelete: () => void; onClear: () => void }) {
  const f = useFlyme();
  const hold = springHold();
  const off = () => props.disabled || !props.filled;
  return (
    <View
      role="button"
      focusable={!off()}
      disabled={off()}
      accessibilityLabel={f.texts().delete}
      focusVisibleStyle={focusRing(f.colors().accent)}
      style={{ borderRadius: 8 }}
      onPressDown={hold.down}
      onPressUp={hold.up}
      onPress={() => props.onDelete()}
      onLongPress={() => props.onClear()}
    >
      <Canvas
        style={{ width: 74, height: 56, opacity: during(hold, 0.6), scale: during(hold, 0.95), pointerEvents: "none" }}
        draw={(cx) => {
          cx.translate(20, 16);
          cx.fillStyle = f.tones().track;
          cx.fill(path(KeyGround));
          cx.fillStyle = props.disabled ? f.tones().hint : f.colors().secondaryText;
          cx.fill(path(KeyCross));
        }}
      />
    </View>
  );
}
