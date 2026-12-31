import { createAnimatedValue, effect, type JSX, untracked, View } from "nsh";
import { Menu, MenuItem } from "nsh/base";
import { FlymeText } from "./basics";
import { focusRing, SineInOut } from "./press";
import { useFlyme } from "./theme";

/** A line of a menu or of a FlymeActionSheet. The sheet warns with the colour of one that is `destructive`. */
export interface FlymeMenuItem {
  text: string;
  destructive?: boolean;
  onPress: () => void;
}

export interface FlymeMenuProps {
  /** What the menu is called. NSH cannot name a menu for a screen reader yet, so for now it only hears the lines. */
  title: string;
  items: readonly FlymeMenuItem[];
  /** What opens the menu. Without one it hangs from the view it is put in, and `show` opens it. */
  trigger?: JSX.Element;
  /** How far its outer edge stays inside that of the `trigger`. */
  inset?: number;
  show?: boolean;
  onDismiss?: () => void;
  /** It has opened or closed, for a trigger that shows it. */
  onOpenChange?: (open: boolean) => void;
}

// FlymeSpringInterpolator of the firmware swings a little past the end: 2^(-10 t) of a wave 1.04 times as long as its 430 ms
const Swing = { stiffness: 457, damping: 32.2, mass: 1 };

/** The overflow menu of the title bar. It grows out of its upper outer corner. */
export function FlymeMenu(props: FlymeMenuProps) {
  const f = useFlyme();
  const own = props.trigger;
  const grow = createAnimatedValue(0.8);
  const swing = (open: boolean) => {
    if (!open) return void grow.timing(0.6, { duration: 200, easing: SineInOut });
    grow.set(0.8);
    grow.spring(1, Swing);
  };
  let before = false;
  effect(() => {
    const now = !!props.show;
    if (own !== undefined || now === before) return;
    before = now;
    untracked(() => swing(now));
  });
  const change = (open: boolean) => {
    if (own !== undefined) swing(open);
    props.onOpenChange?.(open);
    if (!open) props.onDismiss?.();
  };
  return (
    <Menu
      open={own === undefined ? !!props.show : undefined}
      presentation="popover"
      placement="bottom"
      align="end"
      offset={16}
      margin={8}
      style={own === undefined ? { position: "absolute", start: 0, end: 14, top: 0, bottom: 0, pointerEvents: "none" } : undefined}
      onOpenChange={({ open }) => change(open)}
      trigger={own ?? <View focusable={false} accessibilityElementsHidden style={{ width: "100%", height: "100%" }} />}
      popupStartingStyle={{ opacity: 0 }}
      popupEndingStyle={{ opacity: 0 }}
      popupStyle={{
        minWidth: 168,
        maxWidth: 280,
        paddingVertical: 8,
        borderRadius: 16,
        borderWidth: 0.5,
        borderColor: f.colors().divider,
        backgroundColor: f.colors().cardSurface,
        boxShadow: "0 20px 60px #00000029, 0 0 24px #0000000F",
        scale: grow,
        translate: [(own === undefined ? 0 : (props.inset ?? 0)) * (f.rtl() ? 1 : -1), 0],
        transformOrigin: f.rtl() ? "top left" : "top right",
        transitionProperty: "opacity",
        transitionDuration: 200,
        transitionTimingFunction: "cubic-bezier(0.65, 0, 0.35, 1)",
      }}
    >
      <Each of={props.items}>
        {(item) => (
          <MenuItem
            class="group"
            style={{ paddingHorizontal: 18, paddingVertical: 12 }}
            focusVisibleStyle={focusRing(f.colors().accent)}
            onSelect={() => item().onPress()}
          >
            <View
              class="absolute inset-0 opacity-0 transition-opacity duration-200 group-active:opacity-100"
              style={{ pointerEvents: "none", backgroundColor: f.tones().pressed }}
            />
            <FlymeText text={item().text} color={f.tones().menu} size={15} line={20} medium />
          </MenuItem>
        )}
      </Each>
    </Menu>
  );
}
