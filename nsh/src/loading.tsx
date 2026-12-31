import { createAnimatedValue, View } from "nsh";
import { FlymeText } from "./basics";
import { footInset, insets } from "./insets";
import { SwimmingDots } from "./status";
import { useFlyme } from "./theme";
import { FlymeScrim, FlymeWindow } from "./window";

export interface FlymeLoadingSheetProps {
  show: boolean;
  /** The text for loading if it is left out. An empty one leaves only the dots. */
  text?: string;
  /** Going back leads here. Without it the panel stays until `show` is false. */
  onDismiss?: () => void;
}

/** LoadingDialog: a small panel in the middle of the screen while the app is busy. A touch beside it does nothing. */
export function FlymeLoadingSheet(props: FlymeLoadingSheetProps) {
  const f = useFlyme();
  const fade = createAnimatedValue(0);
  const words = () => props.text ?? f.texts().loading;
  const easing: [number, number, number, number] = [0.33, 0, 0.66, 1];
  return (
    <FlymeWindow
      show={props.show}
      onDismiss={() => props.onDismiss?.()}
      label={words()}
      enter={() => fade.timing(1, { duration: 188, easing })}
      leave={() => fade.timing(0, { duration: 248, easing })}
    >
      <FlymeScrim color="#00000033" amount={fade} />
      <View style={{ flex: 1, alignItems: "center", justifyContent: "center", paddingTop: insets().top, paddingBottom: footInset(), pointerEvents: "none" }}>
        <View
          accessibilityLiveRegion="polite"
          style={{
            opacity: fade,
            minWidth: 144,
            alignItems: "center",
            gap: 24,
            paddingHorizontal: 16,
            paddingVertical: 28,
            borderRadius: 16,
            backgroundColor: f.colors().cardSurface,
          }}
        >
          <SwimmingDots />
          <If when={words()}>
            <FlymeText text={words()} color={f.colors().primaryText} size={14} line={19} medium lines={2} align="center" style={{ maxWidth: 142 }} />
          </If>
        </View>
      </View>
    </FlymeWindow>
  );
}
