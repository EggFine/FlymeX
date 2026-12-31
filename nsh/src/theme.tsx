import { type Accessor, colorScheme, context, type JSX, signal, type StyleProp, View, type ViewStyle } from "nsh";

/** The colours of Flyme 12.7 Settings: its primary blue and the matching surfaces. */
export interface FlymeColors {
  readonly isDark: boolean;
  readonly pageBackground: string;
  readonly cardSurface: string;
  readonly elevatedSurface: string;
  readonly primaryText: string;
  readonly secondaryText: string;
  readonly accent: string;
  readonly divider: string;
  /** The accent as the ground of something that is on. */
  readonly activeContainer: string;
}

/** Tones of Flyme 12.7 Settings beside its {@link FlymeColors}. */
export interface FlymeTones {
  readonly track: string;
  readonly mark: string;
  readonly strong: string;
  readonly onBrand: string;
  readonly pressed: string;
  readonly button: string;
  readonly ring: string;
  readonly picker: string;
  readonly pickerDim: string;
  readonly dim: string;
  readonly soft: string;
  readonly hint: string;
  readonly offText: string;
  readonly error: string;
  readonly menu: string;
  readonly spot: string;
}

// Colours are written as #RRGGBBAA, in Kotlin the alpha comes first. scripts/check-colors.mjs compares both.
export const FlymeColors: { readonly Light: FlymeColors; readonly Dark: FlymeColors } = {
  Light: {
    isDark: false,
    pageBackground: "#F5F5F5",
    cardSurface: "#FFFFFF",
    elevatedSurface: "#F1F5F9",
    primaryText: "#000000",
    secondaryText: "#3C3C4399",
    accent: "#206CFF",
    divider: "#0000000D",
    activeContainer: "#206CFF1A",
  },
  Dark: {
    isDark: true,
    pageBackground: "#0B0B0C",
    cardSurface: "#1C1C1E",
    elevatedSurface: "#292C33",
    primaryText: "#EEEEEE",
    secondaryText: "#EBEBF573",
    accent: "#1564ED",
    divider: "#FFFFFF0D",
    activeContainer: "#1564ED1A",
  },
};

export const FlymeTones: { readonly Light: FlymeTones; readonly Dark: FlymeTones } = {
  Light: {
    track: "#8F8F9A1A",
    mark: "#4D4D4D40",
    strong: "#4D4D4D66",
    onBrand: "#FFFFFF",
    pressed: "#7676801A",
    button: "#00000005",
    ring: "#D9D9D9",
    picker: "#FFFFFF",
    pickerDim: "#0000001A",
    dim: "#0000001A",
    soft: "#E1ECFE",
    hint: "#00000033",
    offText: "#0000004D",
    error: "#FF0000",
    menu: "#000000E6",
    spot: "#7676801F",
  },
  Dark: {
    track: "#7474801F",
    mark: "#88888C40",
    strong: "#79797E66",
    onBrand: "#EFF6FF",
    pressed: "#76768024",
    button: "#7474800A",
    ring: "#262626",
    picker: "#17171A",
    pickerDim: "#00000080",
    dim: "#00000080",
    soft: "#172747",
    hint: "#EEEEEE33",
    offText: "#EEEEEE4D",
    error: "#E7000C",
    menu: "#EEEEEE",
    spot: "#76768029",
  },
};

/** What the components say by themselves, in the language of the app. */
export interface FlymeTexts {
  readonly back: string;
  /** The menu behind the three dots. */
  readonly more: string;
  readonly ok: string;
  readonly cancel: string;
  readonly reset: string;
  readonly clear: string;
  readonly search: string;
  readonly loading: string;
  readonly nothingFound: string;
  /** The title of a picker once some things are chosen. */
  readonly selected: (count: number) => string;
  readonly moveUp: string;
  readonly moveDown: string;
  /** Short, as they stand beside the wheels. */
  readonly hour: string;
  readonly minute: string;
  readonly customColor: string;
  readonly hue: string;
  readonly saturation: string;
  readonly brightness: string;
  readonly colorCode: string;
  /** Below a code that is none, with one that is. */
  readonly invalidColorCode: (example: string) => string;
  readonly close: string;
  /** What a dot without a number stands for. */
  readonly unread: string;
  /** Which page of how many is shown, counted from 1. */
  readonly pageOf: (page: number, count: number) => string;
  /** From Monday on, as they stand in narrow marks. */
  readonly weekdays: readonly string[];
  /** From Monday on, as they are read out. */
  readonly weekdayNames: readonly string[];
  readonly rating: string;
  /** How many stars there are, and out of how many. */
  readonly stars: (some: string, all: number) => string;
  readonly delete: string;
  /** Beside the count of what is chosen: takes everything, or nothing once everything is chosen. */
  readonly selectAll: string;
  readonly selectNone: string;
  /** At the end of a text that goes on. */
  readonly unfold: string;
  /** Short, as they stand beside the wheels. */
  readonly year: string;
  readonly month: string;
  readonly day: string;
  /** Year, month and day, as they are read out. */
  readonly dateNames: readonly string[];
}

const English: FlymeTexts = {
  back: "Back",
  more: "More options",
  ok: "OK",
  cancel: "Cancel",
  reset: "Reset",
  clear: "Clear",
  search: "Search",
  loading: "Loading…",
  nothingFound: "Nothing found",
  selected: (count) => `${count} selected`,
  moveUp: "Move up",
  moveDown: "Move down",
  hour: "h",
  minute: "min",
  customColor: "Custom",
  hue: "Hue",
  saturation: "Saturation",
  brightness: "Brightness",
  colorCode: "Color code",
  invalidColorCode: (example) => `Enter 6 or 8 digits, for example ${example}`,
  close: "Close",
  unread: "New",
  pageOf: (page, count) => `Page ${page} of ${count}`,
  weekdays: ["Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"],
  weekdayNames: ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"],
  rating: "Rating",
  stars: (some, all) => `${some} of ${all} stars`,
  delete: "Delete",
  selectAll: "All",
  selectNone: "None",
  unfold: "More",
  year: "y",
  month: "m",
  day: "d",
  dateNames: ["Year", "Month", "Day"],
};

/** The English texts, with those of the app in their place. */
export function FlymeTexts(own: Partial<FlymeTexts> = {}): FlymeTexts {
  return { ...English, ...own };
}

/** What a component below a {@link FlymeTheme} draws with. Read them where they are used, so that a change is followed. */
export interface Flyme {
  colors: Accessor<FlymeColors>;
  tones: Accessor<FlymeTones>;
  texts: Accessor<FlymeTexts>;
  rowStyle: (title: string) => StyleProp<ViewStyle>;
  /** Whether rows run from the right, where the {@link FlymeTheme} stands. */
  rtl: Accessor<boolean>;
}

const LocalFlyme = context<Flyme>({
  colors: () => (colorScheme() === "dark" ? FlymeColors.Dark : FlymeColors.Light),
  tones: () => (colorScheme() === "dark" ? FlymeTones.Dark : FlymeTones.Light),
  texts: () => English,
  rowStyle: () => undefined,
  rtl: () => false,
});

/** The colours, tones and texts of the nearest {@link FlymeTheme}. */
export const useFlyme = (): Flyme => LocalFlyme();

export interface FlymeThemeProps {
  /** Dark or light. Left out, it follows the system. */
  isDark?: boolean;
  /** The texts of the components. Those left out stay as they are around this theme. */
  texts?: Partial<FlymeTexts>;
  /** Lets the app mark a row by its title, for example the one that a search has led to. */
  rowStyle?: (title: string) => StyleProp<ViewStyle>;
  children?: JSX.Element;
}

/**
 * Everything below it looks like Flyme. It also finds out which way rows run there, so a view with a `direction` of its own
 * goes around it.
 */
export function FlymeTheme(props: FlymeThemeProps) {
  const outer = useFlyme();
  const dark = () => props.isDark ?? colorScheme() === "dark";
  const rtl = signal(false);
  const flyme: Flyme = {
    colors: () => (dark() ? FlymeColors.Dark : FlymeColors.Light),
    tones: () => (dark() ? FlymeTones.Dark : FlymeTones.Light),
    texts: () => (props.texts ? { ...outer.texts(), ...props.texts } : outer.texts()),
    rowStyle: (title) => (props.rowStyle ? props.rowStyle(title) : outer.rowStyle(title)),
    rtl,
  };
  return (
    <LocalFlyme.Provider value={flyme}>
      <View accessibilityElementsHidden style={{ position: "absolute", flexDirection: "row", width: 2, height: 1, opacity: 0, pointerEvents: "none" }}>
        <View style={{ width: 1, height: 1 }} onLayout={({ bounds }) => rtl.set(bounds.origin.x > 0.5)} />
      </View>
      {props.children}
    </LocalFlyme.Provider>
  );
}

const two = (value: number) => Math.round(Math.min(Math.max(value, 0), 255)).toString(16).padStart(2, "0").toUpperCase();

/** Red, green, blue and alpha, from 0 to 255. */
export function channels(color: string): [number, number, number, number] {
  const part = (at: number) => Number.parseInt(color.slice(at, at + 2), 16);
  return [part(1), part(3), part(5), color.length > 7 ? part(7) : 255];
}

/** The colour with another alpha, from 0 to 1. */
export const fade = (color: string, alpha: number) => color.slice(0, 7) + two(alpha * 255);

/** The colour with a part of the alpha it has. */
export const paler = (color: string, part: number) => fade(color, (channels(color)[3] / 255) * part);
