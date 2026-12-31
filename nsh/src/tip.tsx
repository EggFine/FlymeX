import { Canvas, createAnimatedValue, effect, Overlay, signal, untracked, View, type ViewRef } from "nsh";
import { FlymeText } from "./basics";
import { IconTouch } from "./press";
import { FlymeCross } from "./status";
import { useFlyme } from "./theme";

/** The bubble keeps this away from the edge of the window. */
const Side = 11 / 3;
const Round = 8;
const Arrow = 16 / 3;

export interface FlymeTipProps {
  show: boolean;
  text: string;
  onDismiss: () => void;
  /** Answers a touch on the words. */
  onPress?: () => void;
}

/** GuidePopupWindow: a bubble that points at the view it is put in and explains it. Its cross and a touch anywhere else close it. */
export function FlymeTip(props: FlymeTipProps) {
  const f = useFlyme();
  const open = signal(false);
  const anchor = signal<ViewRef | null>(null);
  const fade = createAnimatedValue(0);
  const grow = createAnimatedValue(0.965);
  const below = signal(false);
  const arrow = signal(0);
  effect(() => {
    const show = props.show;
    untracked(() => {
      if (show) {
        open.set(true);
        fade.timing(1, { duration: 100, easing: [0.33, 0, 0.67, 1] });
        grow.timing(1, { duration: 150, easing: [0.24, 0, 0.26, 1] });
      } else if (open()) {
        grow.timing(0.98, { duration: 120, easing: [0.34, 0, 0.45, 1] });
        fade.timing(0, { duration: 120, easing: [0.33, 0, 0.67, 1] }).then(() => {
          if (!untracked(() => props.show)) open.set(false);
        });
      }
    });
  });
  const words = () => <FlymeText text={props.text} color="#FFFFFF" size={14} line={20} medium style={{ maxWidth: 256 }} />;
  return (
    <View
      ref={(node) => anchor.set(node)}
      accessibilityElementsHidden={!open()}
      style={{ position: "absolute", left: 0, right: 0, top: 0, bottom: 0, pointerEvents: "none" }}
    >
      <If when={open() && anchor()}>
        <Overlay
          anchor={anchor()}
          placement="top"
          align="center"
          closing={!props.show}
          onPressOutside={() => props.show && props.onDismiss()}
          onCancel={() => props.onDismiss()}
          onPosition={async ({ placement, bounds }) => {
            below.set(placement === "bottom");
            const at = await anchor()?.measure();
            if (!at) return;
            const width = bounds.size.width;
            const corner = Side + Round + Arrow;
            const middle = at.pagePosition.x + at.bounds.size.width / 2 - bounds.origin.x;
            arrow.set(Math.min(Math.max(middle, Math.min(corner, width / 2)), Math.max(width - corner, width / 2)));
          }}
        >
          <View
            testID="flyme-tip"
            accessibilityLiveRegion="polite"
            style={{
              flexDirection: "row",
              alignItems: "center",
              minHeight: 33,
              paddingHorizontal: Side,
              paddingVertical: Arrow,
              opacity: fade,
              scale: grow,
              transformOrigin: `${arrow()}px ${below() ? "0%" : "100%"}`,
            }}
          >
            <Canvas
              style={{ position: "absolute", left: 0, right: 0, top: 0, bottom: 0, pointerEvents: "none" }}
              draw={(cx, { width, height }) => {
                cx.fillStyle = f.colors().accent;
                cx.beginPath();
                cx.roundRect(Side, Arrow, width - 2 * Side, height - 2 * Arrow, Round);
                cx.fill();
                const foot = below() ? Arrow + 1 : height - Arrow - 1;
                cx.beginPath();
                cx.moveTo(arrow() - Arrow, foot);
                cx.lineTo(arrow(), below() ? 0 : height);
                cx.lineTo(arrow() + Arrow, foot);
                cx.closePath();
                cx.fill();
              }}
            />
            <If when={props.onPress} else={<View style={{ flexShrink: 1, padding: 10 }}>{words()}</View>}>
              <IconTouch style={{ flexShrink: 1, padding: 10 }} onPress={() => props.onPress?.()}>
                {words()}
              </IconTouch>
            </If>
            <View style={{ width: 0.7, height: 17, backgroundColor: "#FFFFFF30" }} />
            <FlymeCross tint="#FFFFFF" onPress={() => props.onDismiss()} />
          </View>
        </Overlay>
      </If>
    </View>
  );
}
