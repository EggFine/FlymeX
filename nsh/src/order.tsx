import { Canvas, createAnimatedValue, type JSX, PanResponder, Scroll, signal, untracked, View } from "nsh";
import { FlymeText } from "./basics";
import { tick } from "./haptics";
import { FlymeAnswers, FlymeSheet } from "./panel";
import { focusRing } from "./press";
import { useFlyme } from "./theme";

const RowHeight = 60;

export interface FlymeOrderSheetProps {
  show: boolean;
  title: string;
  /** What is put in order, in the order in which it appears. */
  keys: readonly string[];
  label: (key: string) => string;
  /** Stands in front of the name. */
  icon?: (key: string) => JSX.Element;
  onDismiss: () => void;
  onConfirm: (keys: readonly string[]) => void;
}

/** Things in the order in which they appear, known by their `keys`. A line follows the finger on its handle. */
export function FlymeOrderSheet(props: FlymeOrderSheetProps) {
  return (
    <FlymeSheet show={props.show} title={props.title} onDismiss={() => props.onDismiss()} gap={22}>
      <Order sheet={props} />
    </FlymeSheet>
  );
}

function Order(props: { sheet: FlymeOrderSheetProps }) {
  const f = useFlyme();
  const sheet = props.sheet;
  const order = signal<readonly string[]>(untracked(() => [...sheet.keys]));
  const held = signal<string | null>(null);
  const move = (key: string, by: number) => {
    const from = order().indexOf(key);
    const to = from + by;
    if (from < 0 || to < 0 || to >= order().length) return false;
    const next = [...order()];
    next.splice(from, 1);
    next.splice(to, 0, key);
    order.set(next);
    return true;
  };
  return [
    <Scroll style={{ flexShrink: 1 }} scrollable={held() === null}>
      <Each of={order()} key={(key) => key}>
        {(key) => {
          const mine = key();
          const shift = createAnimatedValue(0);
          // How far the row has gone by itself, one place after the other
          let gone = 0;
          const end = () => {
            held.set(null);
            shift.set(0);
          };
          const drag = PanResponder.create({
            onStartShouldSetPanResponder: () => true,
            onPanResponderTerminationRequest: () => false,
            onPanResponderGrant: () => {
              gone = 0;
              shift.set(0);
              held.set(mine);
            },
            onPanResponderMove: (_, g) => {
              const steps = Math.round((g.dy - gone) / RowHeight);
              if (steps && move(mine, steps)) {
                gone += steps * RowHeight;
                tick();
              }
              shift.set(g.dy - gone);
            },
            onPanResponderRelease: end,
            onPanResponderTerminate: end,
          });
          const mineHeld = () => held() === mine;
          return (
            <View
              focusable
              testID={`flyme-order-${mine}`}
              accessibilityLabel={sheet.label(mine)}
              accessibilityActions={[
                { name: "up", label: f.texts().moveUp },
                { name: "down", label: f.texts().moveDown },
              ]}
              onAccessibilityAction={({ actionName }) => move(mine, actionName === "up" ? -1 : 1)}
              onKeyDown={({ key: name, modifiers }) => {
                // The arrows alone lead through the rows, with Alt they take the row along
                if (modifiers.alt && (name === "ArrowUp" || name === "ArrowDown")) move(mine, name === "ArrowUp" ? -1 : 1);
              }}
              focusVisibleStyle={focusRing(f.colors().accent)}
              style={{
                flexDirection: "row",
                alignItems: "center",
                height: RowHeight,
                paddingLeft: 21,
                paddingRight: 9,
                zIndex: mineHeld() ? 1 : 0,
                translate: [0, shift],
                backgroundColor: mineHeld() ? f.colors().elevatedSurface : f.colors().cardSurface,
              }}
            >
              {sheet.icon?.(mine)}
              <FlymeText text={sheet.label(mine)} color={f.colors().primaryText} size={17} line={22} lines={1} style={{ flex: 1, marginHorizontal: 16 }} />
              <View testID={`flyme-handle-${mine}`} {...drag.panHandlers} style={{ width: 48, height: 48 }}>
                <Canvas
                  accessibilityElementsHidden
                  style={{ width: 48, height: 48, pointerEvents: "none" }}
                  draw={(cx) => {
                    cx.fillStyle = f.tones().strong;
                    for (const i of [-1, 0, 1]) {
                      cx.beginPath();
                      cx.roundRect(24 - 8.9, 24 + i * 5 - 0.9, 17.8, 1.8, 0.5);
                      cx.fill();
                    }
                  }}
                />
              </View>
            </View>
          );
        }}
      </Each>
    </Scroll>,
    <FlymeAnswers top={38} onCancel={() => sheet.onDismiss()} onConfirm={() => sheet.onConfirm(order())} />,
  ];
}
