import {
  cleanup,
  type Accessor,
  computed,
  context,
  createAnimatedValue,
  type JSX,
  List,
  type ListRef,
  PanResponder,
  type Signal,
  signal,
  untracked,
  View,
  type ViewRef,
  windowSize,
} from "nsh";
import { Input } from "nsh/base";
import { FlymeIcon, FlymeIcons, FlymeText } from "./basics";
import { tick } from "./haptics";
import { footInset, insets } from "./insets";
import { FlymeCheck } from "./marks";
import { letterOf } from "./pinyin";
import { IconTouch, spring, ToneTouch } from "./press";
import { FlymeLoading } from "./progress";
import { fade, useFlyme } from "./theme";
import { FlymeScrim, FlymeWindow } from "./window";

/** Whether the list of a window is at its top, where a pull takes the window along. */
const LocalTop = context<{ atTop: boolean } | null>(null);

export interface FlymePickerWindowProps {
  show: boolean;
  onDismiss: () => void;
  /** What a screen reader announces. */
  label?: string;
  testID?: string;
  children?: JSX.Element;
}

const Shade: [number, number, number, number] = [0.33, 0, 0.67, 1];

/**
 * The LitePopup of Flyme Settings: a control title bar over an indexed list, rounded at the top. A pull at the top of the list or
 * on the title takes the window along.
 */
export function FlymePickerWindow(props: FlymePickerWindowProps) {
  const f = useFlyme();
  const away = createAnimatedValue(1);
  const shade = createAnimatedValue(0);
  const top = { atTop: true };
  const height = () => Math.max(windowSize().height - insets().top - 16, 1);
  let panel: ViewRef | undefined;
  let edge = 0;
  const drag = PanResponder.create({
    onMoveShouldSetPanResponderCapture: (_, g) =>
      g.dy > 5 && g.dy > Math.abs(g.dx) && (top.atTop || g.y0 < insets().top + 16 + 64 || edge > 0),
    onPanResponderTerminationRequest: () => false,
    onPanResponderGrant: () => {
      edge = 1;
    },
    onPanResponderMove: (_, g) => away.set(Math.max(g.dy, 0) / untracked(height)),
    onPanResponderRelease: (_, g) => {
      edge = 0;
      // A flick decides by its direction alone, a slow release by the way it has gone
      if (Math.abs(g.vy) > 50 ? g.vy > 0 : g.dy > 60) props.onDismiss();
      else away.spring(0, spring(0.98, 300));
    },
    onPanResponderTerminate: () => {
      edge = 0;
      away.spring(0, spring(0.98, 300));
    },
  });
  return (
    <FlymeWindow
      show={props.show}
      onDismiss={() => props.onDismiss()}
      label={props.label}
      testID={props.testID}
      enter={() => {
        top.atTop = true;
        shade.timing(1, { duration: 100, easing: Shade });
        away.spring(0, spring(0.88, 340));
      }}
      leave={() => {
        shade.timing(0, { duration: 300, easing: Shade });
        return away.spring(1, { ...spring(0.93, 400) });
      }}
    >
      <FlymeScrim color={f.tones().pickerDim} amount={shade} onDismiss={() => props.onDismiss()} />
      <View style={{ flex: 1, alignItems: "center", paddingTop: insets().top + 16, pointerEvents: "box-none" }}>
        <View
          ref={(node) => (panel = node)}
          {...drag.panHandlers}
          style={{
            flex: 1,
            width: "100%",
            maxWidth: 580,
            paddingLeft: insets().left,
            paddingRight: insets().right,
            paddingBottom: footInset(),
            borderTopLeftRadius: 24,
            borderTopRightRadius: 24,
            overflow: "hidden",
            backgroundColor: f.tones().picker,
            translate: [0, away.interpolate({ inputRange: [0, 1], outputRange: [0, height()] })],
          }}
        >
          <LocalTop.Provider value={top}>{props.children}</LocalTop.Provider>
        </View>
      </View>
    </FlymeWindow>
  );
}

/** The control title bar of a LitePopup. */
export function FlymePickerBar(props: {
  title: string;
  onCancel: () => void;
  onConfirm: () => void;
  /** The answer at its end cannot be given yet. */
  disabled?: boolean;
  /** In place of OK. */
  ok?: string;
}) {
  const f = useFlyme();
  const word = (text: () => string, off: () => boolean, press: () => void) => (
    <IconTouch disabled={off()} style={{ paddingHorizontal: 12, paddingVertical: 14 }} onPress={press}>
      <FlymeText text={text()} color={off() ? f.tones().hint : f.colors().accent} size={17} line={22} medium />
    </IconTouch>
  );
  return (
    <View style={{ flexDirection: "row", alignItems: "center", minHeight: 64, paddingHorizontal: 6 }}>
      {word(() => f.texts().cancel, () => false, () => props.onCancel())}
      <FlymeText
        role="header"
        text={props.title}
        color={f.colors().primaryText}
        size={20}
        line={26}
        medium
        lines={2}
        align="center"
        style={{ flex: 1, marginHorizontal: 6 }}
      />
      {word(() => props.ok ?? f.texts().ok, () => !!props.disabled, () => props.onConfirm())}
    </View>
  );
}

/** mc_search_layout: a 38 point field in a 64 point strip. */
export function FlymeSearchField(props: { query: string; onQueryChange: (query: string) => void; onSearch?: () => void }) {
  const f = useFlyme();
  return (
    <View style={{ minHeight: 64, justifyContent: "center", paddingHorizontal: 20 }}>
      <View style={{ flexDirection: "row", alignItems: "center", minHeight: 38, paddingStart: 8, borderRadius: 8, backgroundColor: f.tones().track }}>
        <FlymeIcon icon={FlymeIcons.Search} tint={f.tones().strong} size={16} style={{ marginEnd: 7 }} />
        <Input
          testID="flyme-search"
          value={props.query}
          onChange={({ value }) => props.onQueryChange(value)}
          onSubmit={() => props.onSearch?.()}
          placeholder={f.texts().search}
          accessibilityLabel={f.texts().search}
          returnKeyType="search"
          autoCorrect={false}
          style={{
            flex: 1,
            paddingVertical: 8,
            fontSize: 15,
            lineHeight: 21,
            fontWeight: "500",
            color: f.colors().primaryText,
            placeholderColor: f.tones().strong,
            caretColor: f.colors().accent,
            selectionColor: fade(f.colors().accent, 0.4),
          }}
        />
        <If when={props.query} else={<View style={{ width: 31 }} />}>
          <IconTouch half accessibilityLabel={f.texts().clear} style={{ width: 34, height: 38 }} onPress={() => props.onQueryChange("")}>
            <View style={{ width: 14.7, height: 14.7, borderRadius: 7.35, padding: 2.2, backgroundColor: "#4D4D4D59" }}>
              <FlymeIcon icon={FlymeIcons.Clear} tint="#FFFFFF" size={10.3} />
            </View>
          </IconTouch>
        </If>
      </View>
    </View>
  );
}

/** Something to pick, known by its `key`, which a search finds as well. */
export interface FlymePickerItem {
  key: string;
  label: string;
  /** The key stands below the name also when nothing asks for it. */
  showsKey?: boolean;
}

interface Group {
  name: string;
  items: FlymePickerItem[];
}

const order = (name: string) => (name === "★" ? 0 : name === "#" ? 99 : name.charCodeAt(0));

function group(items: readonly FlymePickerItem[], first: readonly string[]): Group[] {
  const pinned = new Set(first);
  const groups = new Map<string, FlymePickerItem[]>();
  for (const item of items) {
    const name = pinned.has(item.key) ? "★" : letterOf(item.label);
    const known = groups.get(name);
    if (known) known.push(item);
    else groups.set(name, [item]);
  }
  return [...groups].map(([name, those]) => ({ name, items: those })).sort((a, b) => order(a.name) - order(b.name));
}

export interface FlymePickerProps {
  title: string;
  items: readonly FlymePickerItem[];
  /** What is chosen at first. It comes first in the list. */
  initial: readonly string[];
  loading?: boolean;
  multiple?: boolean;
  onCancel: () => void;
  onConfirm: (chosen: readonly string[]) => void;
  /** Stands in front of the name. */
  icon?: (key: string) => JSX.Element;
  /** Follows after the last one and gets what is chosen by then. */
  foot?: (chosen: Accessor<readonly string[]>) => JSX.Element;
}

type Row = { key: string; letter: string } | { key: string; item: FlymePickerItem } | { key: "foot"; foot: true };

/**
 * What belongs into a {@link FlymePickerWindow}: a searchable list by letters, in which the `initial` choice comes first.
 * Chinese names stand at the first letter of their pinyin.
 */
export function FlymePicker(props: FlymePickerProps) {
  const f = useFlyme();
  const top = LocalTop();
  const initial = untracked(() => [...props.initial]);
  const chosen = signal<readonly string[]>(initial);
  const query = signal("");
  const first = signal(0);
  // Which letter the finger has asked for. A group near the end of the list may never reach the top.
  const asked = signal(-1);
  let list: ListRef | undefined;
  const grouped = computed(() => (props.loading ? [] : group(props.items, initial)));
  const filtered = computed((): Group[] => {
    const key = query().trim().toLowerCase();
    if (!key) return grouped();
    return grouped().flatMap(({ name, items }) => {
      const hits = items.filter((it) => it.label.toLowerCase().includes(key) || it.key.toLowerCase().includes(key));
      return hits.length ? [{ name, items: hits }] : [];
    });
  });
  const twice = computed(() => {
    const seen = new Set<string>();
    const those = new Set<string>();
    for (const { label } of props.items) (seen.has(label) ? those : seen).add(label);
    return those;
  });
  const rows = computed((): Row[] => {
    const all = filtered().flatMap(({ name, items }): Row[] => [
      { key: `letter:${name}`, letter: name },
      ...items.map((item): Row => ({ key: `item:${item.key}`, item })),
    ]);
    if (props.foot && !props.loading) all.push({ key: "foot", foot: true });
    return all;
  });
  /** Where each group starts in the list. */
  const starts = computed(() => {
    let at = 0;
    return filtered().map(({ items }) => {
      const mine = at;
      at += items.length + 1;
      return mine;
    });
  });
  const active = () => {
    if (asked() >= 0 && asked() < starts().length) return asked();
    let at = 0;
    starts().forEach((start, i) => {
      if (start <= first()) at = i;
    });
    return at;
  };
  let jumping: ReturnType<typeof setTimeout> | undefined;
  cleanup(() => clearTimeout(jumping));
  const search = (text: string) => {
    query.set(text);
    asked.set(-1);
    list?.scrollToIndex({ index: 0, animated: false });
  };
  const choose = (key: string) => {
    const now = chosen();
    if (now.includes(key)) chosen.set(now.filter((it) => it !== key));
    else chosen.set(props.multiple ? [...now, key] : [key]);
  };
  return (
    <View style={{ flex: 1 }}>
      <FlymePickerBar
        title={props.multiple && chosen().length ? f.texts().selected(chosen().length) : props.title}
        disabled={!(props.multiple || chosen().length || initial.length)}
        onCancel={() => props.onCancel()}
        onConfirm={() => props.onConfirm(chosen())}
      />
      <FlymeSearchField query={query()} onQueryChange={search} />
      <View style={{ flex: 1 }}>
        <List
          ref={(node) => (list = node)}
          each={rows()}
          keyExtractor={(row) => row.key}
          estimatedItemSize={74}
          scrollbar={false}
          keyboardShouldPersistTaps="handled"
          keyboardDismissMode="on-drag"
          style={{ flex: 1 }}
          contentStyle={{ paddingBottom: 64 }}
          onScroll={({ offset }) => {
            if (top) top.atTop = offset.y <= 0.5;
            // The letter that was asked for only counts until the list is moved in another way, as by a mouse wheel
            if (!jumping) asked.set(-1);
          }}
          onScrollDragStart={() => asked.set(-1)}
          onViewableItemsChange={({ viewableItems }) => {
            const index = viewableItems[0]?.index;
            if (typeof index === "number") first.set(index);
          }}
        >
          {(row) => (
            <View>
              <If when={"letter" in row() ? (row() as { letter: string }).letter : undefined}>
                {(letter) => (
                  <View
                    style={{
                      width: 18,
                      height: 18,
                      marginStart: 16,
                      marginVertical: 16,
                      borderRadius: 9,
                      alignItems: "center",
                      justifyContent: "center",
                      backgroundColor: f.tones().mark,
                    }}
                  >
                    <FlymeText text={letter()} color="#FFFFFF" size={11} line={13} />
                  </View>
                )}
              </If>
              <If when={"item" in row() ? (row() as { item: FlymePickerItem }).item : undefined}>
                {(item) => {
                  const on = () => chosen().includes(item().key);
                  return (
                    <ToneTouch
                      role={props.multiple ? "checkbox" : "radio"}
                      accessibilityState={{ checked: on() }}
                      style={{ flexDirection: "row", alignItems: "center", minHeight: 74, paddingStart: 16, paddingEnd: 28, paddingVertical: 16 }}
                      onPress={() => choose(item().key)}
                    >
                      <Each of={props.icon ? [item().key] : []}>{(key) => props.icon!(key())}</Each>
                      <View style={{ flex: 1, paddingHorizontal: 16 }}>
                        <FlymeText text={item().label} color={f.colors().primaryText} size={16} line={21} medium lines={1} />
                        <If when={item().showsKey || twice().has(item().label) || query().trim()}>
                          <FlymeText text={item().key} color={f.colors().secondaryText} size={12} line={24} lines={1} />
                        </If>
                      </View>
                      <If
                        when={props.multiple}
                        else={
                          <View style={{ width: 24, height: 24 }}>
                            <If when={on()}>
                              <FlymeIcon icon={FlymeIcons.Chosen} tint={f.colors().accent} />
                            </If>
                          </View>
                        }
                      >
                        <FlymeCheck checked={on()} />
                      </If>
                    </ToneTouch>
                  );
                }}
              </If>
              <If when={"foot" in row() ? props.foot : undefined}>{(foot) => foot()(chosen)}</If>
            </View>
          )}
        </List>
        <If when={props.loading}>
          <View style={{ position: "absolute", left: 0, right: 0, top: 0, bottom: 0, alignItems: "center", justifyContent: "center", pointerEvents: "none" }}>
            <FlymeLoading />
          </View>
        </If>
        <If when={!props.loading && filtered().length === 0}>
          <View accessibilityLiveRegion="polite" style={{ position: "absolute", left: 0, right: 0, top: "48%", alignItems: "center", pointerEvents: "none" }}>
            <FlymeText text={f.texts().nothingFound} color={f.colors().primaryText} size={16} line={21} medium align="center" style={{ maxWidth: 256 }} />
          </View>
        </If>
        <If when={!query().trim() && filtered().length > 1}>
          <AlphabetRail
            names={filtered().map((it) => it.name)}
            active={active()}
            onJump={(index) => {
              clearTimeout(jumping);
              jumping = setTimeout(() => (jumping = undefined), 150);
              asked.set(index);
              list?.scrollToIndex({ index: starts()[index] ?? 0, animated: false });
            }}
          />
        </If>
      </View>
    </View>
  );
}

/** Letters at the edge. While they are touched the letter under the finger shows large beside them. */
function AlphabetRail(props: { names: readonly string[]; active: number; onJump: (index: number) => void }) {
  const f = useFlyme();
  const room = signal(0);
  const height = () => Math.min(16 * props.names.length, room() || 16 * props.names.length);
  const held = signal(false);
  const bubble: Signal<boolean> = signal(false);
  const finger = signal(0);
  let rail: ViewRef | undefined;
  let origin = 0;
  let last = -1;
  const jump = (page: number) => {
    const y = Math.min(Math.max(page - origin, 0), height());
    finger.set(y);
    const index = Math.min(Math.floor((y * props.names.length) / height()), props.names.length - 1);
    if (index === last) return;
    last = index;
    tick();
    props.onJump(index);
  };
  const leave = () => {
    held.set(false);
    setTimeout(() => {
      if (!held()) bubble.set(false);
    }, 50);
  };
  const touch = PanResponder.create({
    onStartShouldSetPanResponder: () => true,
    onPanResponderTerminationRequest: () => false,
    onPanResponderGrant: (_, g) => {
      last = -1;
      held.set(true);
      bubble.set(true);
      const from = g.y0;
      rail?.measure().then((m) => {
        if (!m) return;
        origin = m.pagePosition.y;
        jump(from);
      });
    },
    onPanResponderMove: (_, g) => {
      if (last >= 0) jump(g.moveY);
    },
    onPanResponderRelease: leave,
    onPanResponderTerminate: leave,
  });
  return (
    <View
      onLayout={({ bounds }) => room.set(bounds.size.height)}
      style={{ position: "absolute", left: 0, right: 0, top: 0, bottom: 0, justifyContent: "center", alignItems: "flex-end", pointerEvents: "box-none" }}
    >
      <View
        ref={(node) => (rail = node)}
        testID="flyme-letters"
        accessibilityElementsHidden
        {...touch.panHandlers}
        style={{ width: 25, height: height() }}
      >
        <Each of={props.names}>
          {(name, index) => (
            <View style={{ flex: 1, alignItems: "center", justifyContent: "center" }}>
              <If when={index() === props.active}>
                <View testID="flyme-letter-on" style={{ position: "absolute", top: "50%", left: 5.5, width: 14, height: 14, marginTop: -7, borderRadius: 7, backgroundColor: f.tones().strong }} />
              </If>
              <FlymeText
                text={name()}
                color={index() === props.active ? "#FFFFFF" : held() ? f.colors().primaryText : f.tones().strong}
                size={12}
                line={14}
              />
            </View>
          )}
        </Each>
      </View>
      <If when={bubble()}>
        <View
          style={{
            position: "absolute",
            end: 69,
            top: (room() - height()) / 2 + Math.min(Math.max(finger() - 29.5, 0), Math.max(height() - 59, 0)),
            width: 59,
            height: 59,
            borderRadius: 29.5,
            alignItems: "center",
            justifyContent: "center",
            backgroundColor: "#CCCCCC",
          }}
        >
          <FlymeText text={props.names[props.active] ?? ""} color="#FFFFFF" size={32.5} line={38} />
        </View>
      </If>
    </View>
  );
}
