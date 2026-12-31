import { type StyleProp, View, type ViewStyle } from "nsh";
import { Button } from "nsh/base";
import { FlymeText } from "./basics";
import { during, focusRing, springHold, Tone, toneHold } from "./press";
import { paler, useFlyme } from "./theme";

/**
 * How much a {@link FlymeButton} stands out: `filled` with the accent for the main action, `light` on a pale ground of the accent for
 * a second one beside it, `outline` with only a line around it, `delete` red on grey for what removes something.
 */
export type FlymeButtonLook = "filled" | "light" | "outline" | "delete";

export interface FlymeButtonProps {
  text: string;
  look?: FlymeButtonLook;
  /** Fits into a row. */
  small?: boolean;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
  testID?: string;
  onPress: () => void;
}

/** Holds a tone as well as the spring that makes a button smaller. */
export function bothHolds() {
  const tone = toneHold();
  const size = springHold();
  return {
    tone,
    scale: during(size, 0.95),
    down() {
      tone.down();
      size.down();
    },
    up() {
      tone.up();
      size.up();
    },
  };
}

/** MzButton: as wide as its text, and a little smaller while it is held. */
export function FlymeButton(props: FlymeButtonProps) {
  const f = useFlyme();
  const hold = bothHolds();
  const round = () => (props.small ? 20 : 12);
  const outline = () => props.look === "outline";
  const ground = () => {
    if (outline()) return "#00000000";
    if (props.disabled || props.look === "delete") return f.tones().track;
    return props.look === "light" ? f.tones().soft : f.colors().accent;
  };
  const ink = () => {
    if (props.look === "delete") return props.disabled ? paler(f.tones().error, 0.2) : f.tones().error;
    if (props.disabled) return f.tones().offText;
    return (props.look ?? "filled") === "filled" ? f.tones().onBrand : f.colors().accent;
  };
  return (
    <Button
      testID={props.testID}
      disabled={props.disabled}
      onPress={() => props.onPress()}
      onPressDown={hold.down}
      onPressUp={hold.up}
      focusVisibleStyle={focusRing(f.colors().accent, 2)}
      style={[
        {
          minWidth: 56,
          minHeight: props.small ? 26 : 48,
          alignItems: "center",
          justifyContent: "center",
          paddingHorizontal: props.small ? 15 : 10,
          paddingVertical: props.small ? 4 : 12,
          borderRadius: round(),
          backgroundColor: ground(),
          scale: hold.scale,
        },
        props.style,
      ]}
    >
      <If when={outline()}>
        <View
          style={{pointerEvents: "none", position: "absolute",
            left: 0,
            right: 0,
            top: 0,
            bottom: 0,
            borderRadius: round(),
            borderWidth: 1.33,
            borderColor: props.disabled ? f.tones().track : f.colors().accent,
          }}
        />
      </If>
      <Tone hold={hold.tone} round={round()} />
      <FlymeText
        text={props.text}
        color={ink()}
        size={props.small ? 13 : 17}
        line={props.small ? 18 : 23}
        medium
        align="center"
        lines={props.small ? 1 : undefined}
      />
    </Button>
  );
}

/** The one main action of a page: a {@link FlymeButton} as wide as the page. */
export function FlymeFootButton(props: Omit<FlymeButtonProps, "look" | "small">) {
  return (
    <FlymeButton
      text={props.text}
      disabled={props.disabled}
      testID={props.testID}
      onPress={() => props.onPress()}
      style={[{ width: "100%", maxWidth: 420, alignSelf: "center" }, props.style]}
    />
  );
}
