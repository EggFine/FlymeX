import { type Accessor, type Edges, type JSX, Scroll, signal, type StyleProp, View, type ViewStyle } from "nsh";
import { FlymeIcon, FlymeIcons, FlymeText } from "./basics";
import { footInset, insets } from "./insets";
import { FlymeMenu, type FlymeMenuItem } from "./menu";
import { IconTouch } from "./press";
import { fade, useFlyme } from "./theme";
import { FlymeToastHost, LocalToasts, type Toasts } from "./toast";

export interface FlymeScaffoldProps {
  title: string;
  /** The way back. Without one the bar shows no arrow, for the first page of an app. */
  onBack?: () => void;
  /** In the menu behind the three dots. */
  actions?: readonly FlymeMenuItem[];
  /** Stays above the keyboard and the navigation bar. */
  bottomBar?: JSX.Element;
  /** Stands in place of the title, the way back and the menu for a while, as FlymeSelectBar does. */
  titleBar?: JSX.Element;
  style?: StyleProp<ViewStyle>;
  testID?: string;
  /**
   * The page below the title. It scrolls by itself. A function gets all of the room instead, also behind `bottomBar` and the
   * navigation bar, with the padding that keeps it clear of both.
   */
  children?: JSX.Element | ((padding: Accessor<Edges>) => JSX.Element);
}

/** A page with its title bar. */
export function FlymeScaffold(props: FlymeScaffoldProps) {
  const f = useFlyme();
  const toasts: Toasts = signal<{ text: string; done: boolean } | null>(null);
  const barHeight = signal(0);
  const menu = signal(false);
  const hasBar = () => props.bottomBar !== undefined && props.bottomBar !== null;
  const padding = () => ({ left: insets().left, right: insets().right, top: 0, bottom: hasBar() ? barHeight() : insets().bottom });
  const content = () => {
    const own = props.children;
    if (typeof own === "function") return (own as (padding: Accessor<Edges>) => JSX.Element)(padding);
    return (
      <Scroll
        style={{ flex: 1 }}
        contentStyle={{ paddingLeft: padding().left, paddingRight: padding().right, paddingBottom: padding().bottom + 16 }}
      >
        {own}
      </Scroll>
    );
  };
  return (
    <View testID={props.testID} style={[{ flex: 1, backgroundColor: f.colors().pageBackground }, props.style]}>
      <LocalToasts.Provider value={toasts}>
        <View style={{ paddingTop: insets().top, paddingLeft: insets().left, paddingRight: insets().right }}>
          <If
            when={props.titleBar}
            else={
              <View style={{ flexDirection: "row", alignItems: "center", minHeight: 64, paddingHorizontal: 8 }}>
                <If when={props.onBack} else={<View style={{ width: 14 }} />}>
                  <BarIcon label={f.texts().back} onPress={() => props.onBack?.()}>
                    <FlymeIcon icon={FlymeIcons.Back} tint={f.colors().primaryText} />
                  </BarIcon>
                </If>
                <View style={{ flex: 1, paddingStart: 2, paddingEnd: 12, paddingVertical: 8 }}>
                  <FlymeText role="header" text={props.title} color={f.colors().primaryText} size={20} line={26} medium lines={2} />
                </View>
                <If when={props.actions?.length}>
                  <FlymeMenu
                    title={f.texts().more}
                    items={props.actions!}
                    inset={14}
                    onOpenChange={menu.set}
                    trigger={
                      <BarIcon label={f.texts().more} expanded={menu()}>
                        <FlymeIcon icon={FlymeIcons.More} tint={menu() ? fade(f.colors().primaryText, 0.2) : f.colors().primaryText} />
                      </BarIcon>
                    }
                  />
                </If>
              </View>
            }
          >
            {props.titleBar}
          </If>
        </View>
        <View style={{ flex: 1 }}>
          {content()}
          <If when={hasBar()}>
            <View
              style={{ position: "absolute", left: 0, right: 0, bottom: 0, paddingBottom: footInset() }}
              onLayout={({ bounds }) => barHeight.set(bounds.size.height)}
            >
              {props.bottomBar}
            </View>
          </If>
        </View>
      </LocalToasts.Provider>
      <FlymeToastHost toasts={toasts} bar={hasBar() ? barHeight() - footInset() : 0} />
    </View>
  );
}

/** 48 points to touch around an icon that starts 20 points from the edge. */
function BarIcon(props: { label: string; expanded?: boolean; onPress?: () => void; children?: JSX.Element }) {
  return (
    <IconTouch
      accessibilityLabel={props.label}
      hasPopup={props.expanded !== undefined}
      expanded={props.expanded}
      style={{ width: 48, height: 48 }}
      onPress={() => props.onPress?.()}
    >
      {props.children}
    </IconTouch>
  );
}
