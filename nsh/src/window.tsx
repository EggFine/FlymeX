import { type AnimatedNode, effect, type JSX, signal, untracked, View } from "nsh";
import { Dialog } from "nsh/base";
import { FlymeToastHost, LocalToasts } from "./toast";

export interface FlymeWindowProps {
  show: boolean;
  /** Escape or the way back. */
  onDismiss: () => void;
  /** Starts the motion in. */
  enter?: () => unknown;
  /** Starts the motion out. The window stays until it is over. */
  leave?: () => unknown;
  /** Shows the messages of the page itself, for a window that covers it. */
  toasts?: boolean;
  /** What a screen reader announces. */
  label?: string;
  testID?: string;
  children?: JSX.Element;
}

/** Lies above the page and brings no dim or motion of its own. */
export function FlymeWindow(props: FlymeWindowProps) {
  const open = signal(false);
  const toasts = LocalToasts();
  effect(() => {
    const show = props.show;
    untracked(() => {
      if (show) {
        open.set(true);
        props.enter?.();
      } else if (open()) {
        Promise.resolve(props.leave?.()).then(() => {
          if (!untracked(() => props.show)) open.set(false);
        });
      }
    });
  });
  return (
    <Dialog
      open={open()}
      testID={props.testID}
      animation="none"
      closeOnEscape={false}
      closeOnBackdropPress={false}
      closeOnSwipe={false}
      onCancel={() => props.show && props.onDismiss()}
      accessibilityLabel={props.label}
      android={{ statusBarTranslucent: true }}
      style={{ flex: 1, width: "100%", height: "100%" }}
    >
      {props.children}
      <If when={props.toasts ? toasts : null}>{(host) => <FlymeToastHost toasts={host()} />}</If>
    </Dialog>
  );
}

/** Shades the page behind a {@link FlymeWindow} and closes it on a touch. */
export function FlymeScrim(props: { color: string; amount: number | AnimatedNode; onDismiss?: () => void; testID?: string }) {
  return (
    <View
      testID={props.testID ?? "flyme-scrim"}
      focusable={false}
      accessibilityElementsHidden
      style={{ position: "absolute", left: 0, right: 0, top: 0, bottom: 0, backgroundColor: props.color, opacity: props.amount }}
      onPress={() => props.onDismiss?.()}
    />
  );
}
