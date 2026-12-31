import { createAnimatedValue, type JSX, type ScrollRef, Scroll, signal, type StyleProp, type TextStyle, untracked, View, type ViewStyle, windowSize } from "nsh";
import { Button, Input, type InputProps } from "nsh/base";
import { bothHolds } from "./button";
import { FlymeIcon, FlymeIcons, FlymeLine, FlymeText } from "./basics";
import { footInset, insets } from "./insets";
import type { FlymeMenuItem } from "./menu";
import { focusRing, Tone, ToneTouch } from "./press";
import { fade, paler, useFlyme } from "./theme";
import { FlymeScrim, FlymeWindow } from "./window";

export interface FlymePanelButtonProps {
  text: string;
  onPress: () => void;
  /** The main one. */
  primary?: boolean;
  destructive?: boolean;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
  testID?: string;
}

/** Dialog buttons carry their weight in the text. The fill stays a faint tone, also for the main one, which is `primary`. */
export function FlymePanelButton(props: FlymePanelButtonProps) {
  const f = useFlyme();
  const hold = bothHolds();
  // Stays as bright in the dark, unlike the error tone
  const ink = () => (props.destructive ? "#FF0000" : f.colors().accent);
  return (
    <Button
      testID={props.testID}
      disabled={props.disabled}
      onPress={() => props.onPress()}
      onPressDown={hold.down}
      onPressUp={hold.up}
      focusVisibleStyle={focusRing(f.colors().accent)}
      style={[
        {
          minHeight: 48,
          alignItems: "center",
          justifyContent: "center",
          paddingHorizontal: 18,
          paddingVertical: 8,
          borderRadius: 8,
          backgroundColor: props.destructive ? "#FF000008" : props.primary ? fade(f.colors().accent, 0.05) : f.tones().button,
          scale: hold.scale,
        },
        props.style,
      ]}
    >
      <Tone hold={hold.tone} round={8} />
      <FlymeText text={props.text} color={props.disabled ? paler(ink(), 0.25) : ink()} size={17} line={22} medium align="center" />
    </Button>
  );
}

/** The two answers at the foot of a panel. */
export function FlymeAnswers(props: { top: number; disabled?: boolean; onCancel: () => void; onConfirm: () => void }) {
  const f = useFlyme();
  return (
    <View style={{ flexDirection: "row", gap: 12, paddingHorizontal: 24, paddingTop: props.top }}>
      <FlymePanelButton text={f.texts().cancel} onPress={() => props.onCancel()} style={{ flex: 1 }} />
      <FlymePanelButton text={f.texts().ok} onPress={() => props.onConfirm()} disabled={props.disabled} style={{ flex: 1 }} primary />
    </View>
  );
}

export interface FlymePanelInputProps extends Pick<InputProps, "keyboardType" | "returnKeyType" | "autoCapitalize" | "autoCorrect" | "autoFocus" | "maxLength" | "masked" | "ref"> {
  value: string;
  onValueChange: (value: string) => void;
  placeholder?: string;
  /** Shows below the field. */
  error?: string;
  /** One that may take several lines grows with its text. */
  multiline?: boolean;
  /** What a screen reader says, the placeholder if it is left out. */
  label?: string;
  style?: StyleProp<ViewStyle>;
  testID?: string;
  onSubmit?: () => void;
}

/** MzEditInputView: a filled field that looks the same with and without the cursor. */
export function FlymePanelInput(props: FlymePanelInputProps) {
  const f = useFlyme();
  // Stays while it fades away
  let last = "";
  const error = () => (props.error === undefined ? last : (last = props.error));
  return (
    <View style={props.style}>
      <Input
        ref={props.ref as never}
        testID={props.testID}
        value={props.value}
        onChange={({ value }) => props.onValueChange(value)}
        onSubmit={() => props.onSubmit?.()}
        placeholder={props.placeholder}
        multiline={props.multiline}
        keyboardType={props.keyboardType}
        returnKeyType={props.returnKeyType}
        autoCapitalize={props.autoCapitalize}
        autoCorrect={props.autoCorrect}
        autoFocus={props.autoFocus}
        maxLength={props.maxLength}
        masked={props.masked}
        accessibilityLabel={props.label ?? props.placeholder}
        accessibilityState={{ invalid: props.error !== undefined }}
        style={{
          minHeight: 52,
          paddingHorizontal: 12,
          paddingVertical: 15,
          borderRadius: 8,
          borderWidth: 1,
          borderColor: props.error === undefined ? "#00000000" : f.tones().error,
          backgroundColor: f.tones().track,
          color: f.colors().primaryText,
          fontSize: 15,
          lineHeight: 21,
          fontWeight: "500",
          placeholderColor: f.tones().hint,
          caretColor: f.colors().accent,
          selectionColor: fade(f.colors().accent, 0.4),
        }}
      />
      <If when={props.error !== undefined}>
        <View accessibilityLiveRegion="polite" style={{ paddingStart: 12, paddingTop: 3 }}>
          <FlymeText text={error()} color="#FF0000" size={12} line={17} />
        </View>
      </If>
    </View>
  );
}

export interface FlymeDialogTextProps {
  text: string;
  color?: string;
  size?: number;
  line?: number;
  medium?: boolean;
  heading?: boolean;
  style?: StyleProp<ViewStyle>;
  textStyle?: StyleProp<TextStyle>;
}

/** Dialog text stands in the middle while it fits on one line and starts at the edge otherwise. */
export function FlymeDialogText(props: FlymeDialogTextProps) {
  const f = useFlyme();
  const single = signal(true);
  return (
    <View style={props.style}>
      <FlymeText
        text={props.text}
        role={props.heading ? "header" : undefined}
        color={props.color ?? f.colors().secondaryText}
        size={props.size ?? 15}
        line={props.line ?? 23}
        medium={props.medium}
        align={single() ? "center" : "left"}
        style={props.textStyle}
        onTextLayout={({ lines }) => single.set(lines.length <= 1)}
      />
    </View>
  );
}

const SheetIn: [number, number, number, number] = [0.25, 0.24, 0.19, 0.99];
const SheetOut: [number, number, number, number] = [0.33, 0, 0.67, 1];

export interface FlymePanelProps {
  show: boolean;
  onDismiss: () => void;
  /** The room below the content. */
  foot?: number;
  /** Messages of the page show above it. */
  toasts?: boolean;
  label?: string;
  testID?: string;
  children?: JSX.Element;
}

/** The panel alone, for a title of another kind. */
export function FlymePanel(props: FlymePanelProps) {
  const f = useFlyme();
  const away = createAnimatedValue(1);
  const height = signal(0);
  const size = windowSize;
  let waiting = false;
  const time = (shortest: number) => {
    const part = height() / size().height;
    return shortest + (part < 0.33 ? 0 : part < 0.65 ? 50 : 100);
  };
  const arrive = () => {
    waiting = false;
    away.timing(0, { duration: untracked(() => time(250)), easing: SheetIn });
  };
  const way = () => (height() || size().height) + 18 + insets().bottom;
  return (
    <FlymeWindow
      show={props.show}
      onDismiss={() => props.onDismiss()}
      label={props.label}
      testID={props.testID}
      toasts={props.toasts}
      enter={() => {
        waiting = true;
        if (height()) arrive();
      }}
      leave={async () => {
        await away.timing(1.5, { duration: untracked(() => time(200)), easing: SheetOut });
        if (props.show) return;
        away.set(1);
        height.set(0);
      }}
    >
      <FlymeScrim color={f.tones().dim} amount={away.interpolate({ inputRange: [0, 1], outputRange: [1, 0], extrapolate: "clamp" })} onDismiss={() => props.onDismiss()} />
      <View
        style={{pointerEvents: "box-none", flex: 1, alignItems: "center", justifyContent: "flex-end", paddingTop: insets().top, paddingBottom: footInset() + 18 }}
      >
        <View
          onLayout={({ bounds }) => {
            height.set(bounds.size.height);
            if (waiting && bounds.size.height > 0) arrive();
          }}
          style={{
            width: Math.min(size().width - insets().left - insets().right, 520) - 36,
            maxHeight: (size().height - insets().top - footInset()) * 0.92 - 18,
            translate: [0, away.interpolate({ inputRange: [0, 1.5], outputRange: [0, way() * 1.5] })],
            borderRadius: 16,
            overflow: "hidden",
            paddingBottom: props.foot ?? 24,
            backgroundColor: f.colors().cardSurface,
          }}
        >
          {props.children}
        </View>
      </View>
    </FlymeWindow>
  );
}

export interface FlymeSheetProps extends FlymePanelProps {
  title: string;
  /** The room between the title and the content. */
  gap?: number;
}

/**
 * The alert of Flyme: a floating panel at the foot of the screen. Tall panels take a little longer to arrive.
 * What may outgrow a low screen should be a `Scroll` with `flexShrink: 1`, so that the buttons below it stay.
 */
export function FlymeSheet(props: FlymeSheetProps) {
  const f = useFlyme();
  return (
    <FlymePanel show={props.show} onDismiss={() => props.onDismiss()} foot={props.foot} toasts={props.toasts} label={props.title} testID={props.testID}>
      <FlymeDialogText
        heading
        text={props.title}
        color={f.colors().primaryText}
        size={19}
        line={25}
        medium
        style={{ paddingHorizontal: 24, paddingTop: 38, paddingBottom: props.gap ?? 24 }}
      />
      {props.children}
    </FlymePanel>
  );
}

export interface FlymeChoiceSheetProps {
  show: boolean;
  title: string;
  options: readonly string[];
  selected: number;
  /** A touch on the line that is chosen already counts as well. */
  again?: boolean;
  onDismiss: () => void;
  onSelect: (index: number) => void;
}

/** MzListPreferenceDialogFragmentCompat: a touch on a line settles the choice, the foot of the panel leaves it as it was. */
export function FlymeChoiceSheet(props: FlymeChoiceSheetProps) {
  const f = useFlyme();
  let list: ScrollRef | undefined;
  return (
    <FlymeSheet show={props.show} title={props.title} onDismiss={() => props.onDismiss()} gap={22} foot={0}>
      <Scroll
        ref={(node) => (list = node)}
        style={{ flexShrink: 1 }}
        contentStyle={{ paddingHorizontal: 12, gap: 4 }}
        onLayout={() => list?.scrollTo({ y: Math.max(untracked(() => props.selected) - 3, 0) * 64, animated: false })}
      >
        <Each of={props.options}>
          {(option, index) => {
            const on = () => index() === props.selected;
            const ink = () => (on() ? f.colors().accent : f.colors().primaryText);
            return (
              <ToneTouch
                role="radio"
                accessibilityState={{ checked: on() }}
                round={6}
                style={{
                  flexDirection: "row",
                  alignItems: "center",
                  minHeight: 60,
                  paddingHorizontal: 21,
                  backgroundColor: on() ? "#1368FB0D" : "#00000000",
                }}
                onPress={() => {
                  if (!on() || props.again) props.onSelect(index());
                  props.onDismiss();
                }}
              >
                <FlymeText text={option()} color={ink()} size={17} line={23} style={{ flex: 1 }} />
                <View style={{ width: 24, height: 24 }}>
                  <If when={on()}>
                    <FlymeIcon icon={FlymeIcons.Chosen} tint={ink()} />
                  </If>
                </View>
              </ToneTouch>
            );
          }}
        </Each>
      </Scroll>
      <View style={{ height: 12 }} />
      <FlymeLine inset={24} />
      <FlymeFootAction text={f.texts().cancel} onPress={() => props.onDismiss()} />
    </FlymeSheet>
  );
}

export interface FlymeActionSheetProps {
  show: boolean;
  title: string;
  actions: readonly FlymeMenuItem[];
  onDismiss: () => void;
}

/** ShowAtBottomAlertDialog: lines that act at a touch, all in the middle below a small title, with the same foot as a choice. */
export function FlymeActionSheet(props: FlymeActionSheetProps) {
  const f = useFlyme();
  return (
    <FlymePanel show={props.show} onDismiss={() => props.onDismiss()} foot={0} label={props.title}>
      <FlymeDialogText heading text={props.title} style={{ paddingHorizontal: 24, paddingTop: 24, paddingBottom: 12 }} />
      <Scroll style={{ flexShrink: 1 }}>
        <Each of={props.actions}>
          {(action) => (
            <ToneTouch
              style={{ minHeight: 60, alignItems: "center", justifyContent: "center", paddingHorizontal: 24 }}
              onPress={() => {
                const { onPress } = action();
                props.onDismiss();
                onPress();
              }}
            >
              <FlymeText
                text={action().text}
                color={action().destructive ? f.tones().error : f.colors().accent}
                size={17}
                line={23}
                medium
                align="center"
              />
            </ToneTouch>
          )}
        </Each>
      </Scroll>
      <If when={props.actions.length > 1}>
        <View style={{ height: 12 }} />
      </If>
      <FlymeLine inset={24} />
      <FlymeFootAction text={f.texts().cancel} onPress={() => props.onDismiss()} />
    </FlymePanel>
  );
}

/** Below a list the button spans the whole foot of the panel. */
export function FlymeFootAction(props: { text: string; onPress: () => void; testID?: string }) {
  const f = useFlyme();
  return (
    <ToneTouch
      testID={props.testID}
      style={{ minHeight: 60, alignItems: "center", justifyContent: "center", paddingHorizontal: 18 }}
      onPress={() => props.onPress()}
    >
      <FlymeText text={props.text} color={f.colors().accent} size={17} line={22} medium align="center" />
    </ToneTouch>
  );
}
