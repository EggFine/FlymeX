import { cleanup, effect, signal, untracked, View, type ViewStyle, windowSize } from "nsh";
import { FlymeAnswers, FlymeSheet } from "./panel";
import { useFlyme } from "./theme";
import { Wheel, wheel } from "./wheel";

/** The same way round in every language. On a low screen the wheels give way, not the buttons. */
const WheelRow: ViewStyle = { flexDirection: "row", alignSelf: "center", flexShrink: 1, overflow: "hidden", direction: "ltr" };

export interface FlymeTimeSheetProps {
  show: boolean;
  title: string;
  hour: number;
  minute: number;
  onDismiss: () => void;
  /** Follows each step of a wheel, for an app that wants a sound there. */
  onTick?: () => void;
  onConfirm: (hour: number, minute: number) => void;
}

/** TimePicker2 of Flyme in a panel: two wheels that go round, always with 24 hours. */
export function FlymeTimeSheet(props: FlymeTimeSheetProps) {
  return (
    <FlymeSheet show={props.show} title={props.title} onDismiss={() => props.onDismiss()} gap={14} toasts>
      <TimeWheels sheet={props} />
    </FlymeSheet>
  );
}

function TimeWheels(props: { sheet: FlymeTimeSheetProps }) {
  const f = useFlyme();
  const sheet = props.sheet;
  const hours = wheel(0, 23, sheet.hour);
  const minutes = wheel(0, 59, sheet.minute);
  return [
    <View style={WheelRow}>
      <Wheel testID="flyme-hour" wheel={hours} unit={f.texts().hour} onTick={() => sheet.onTick?.()} />
      <Wheel testID="flyme-minute" wheel={minutes} unit={f.texts().minute} onTick={() => sheet.onTick?.()} />
    </View>,
    <FlymeAnswers top={20} onCancel={() => sheet.onDismiss()} onConfirm={() => sheet.onConfirm(hours.value(), minutes.value())} />,
  ];
}

/** A day of the calendar. The month and the day count from 1. */
export interface FlymeDate {
  readonly year: number;
  readonly month: number;
  readonly day: number;
}

const daysIn = (year: number, month: number) => {
  if (month === 2) return year % 4 === 0 && (year % 100 !== 0 || year % 400 === 0) ? 29 : 28;
  return [4, 6, 9, 11].includes(month) ? 30 : 31;
};

/** A day that is there. Any other one is an error. */
export function FlymeDate(year: number, month: number, day: number): FlymeDate {
  if (month < 1 || month > 12 || day < 1 || day > daysIn(year, month)) throw new RangeError(`There is no ${year}-${month}-${day}`);
  return { year, month, day };
}

const within = (value: number, [least, most]: readonly [number, number]) => Math.min(Math.max(value, least), most);

/** What can be chosen from `min` to `max`. */
export function dateLimits(min: FlymeDate, max: FlymeDate) {
  const months = (year: number) => [year === min.year ? min.month : 1, year === max.year ? max.month : 12] as const;
  const days = (year: number, month: number) =>
    [
      year === min.year && month === min.month ? min.day : 1,
      year === max.year && month === max.month ? max.day : daysIn(year, month),
    ] as const;
  return {
    months,
    days,
    /** The nearest one: first the year has to fit, then the month and then the day. */
    fit(year: number, month: number, day: number): FlymeDate {
      const y = within(year, [min.year, max.year]);
      const m = within(month, months(y));
      return { year: y, month: m, day: within(day, days(y, m)) };
    },
  };
}

export interface FlymeDateSheetProps {
  show: boolean;
  title: string;
  date: FlymeDate;
  /** Only what lies from `min` to `max` can be chosen. 1900 to 2099 if they are left out. */
  min?: FlymeDate;
  max?: FlymeDate;
  /** Writes the date into the title as the wheels come to rest, instead of `title`. */
  shown?: (date: FlymeDate) => string;
  onDismiss: () => void;
  /** Follows each step of a wheel, for an app that wants a sound there. */
  onTick?: () => void;
  onConfirm: (date: FlymeDate) => void;
}

/** DatePicker2 of Flyme in a panel: wheels for year, month and day, in this order in every language. The days follow the month and the year. */
export function FlymeDateSheet(props: FlymeDateSheetProps) {
  const limits = () => dateLimits(props.min ?? FlymeDate(1900, 1, 1), props.max ?? FlymeDate(2099, 12, 31));
  const live = signal<FlymeDate | null>(null);
  const start = () => limits().fit(props.date.year, props.date.month, props.date.day);
  return (
    <FlymeSheet show={props.show} title={props.shown?.(live() ?? start()) ?? props.title} onDismiss={() => props.onDismiss()} gap={24} toasts>
      <DateWheels sheet={props} limits={limits()} start={untracked(start)} onLive={(date) => live.set(date)} />
    </FlymeSheet>
  );
}

function DateWheels(props: { sheet: FlymeDateSheetProps; limits: ReturnType<typeof dateLimits>; start: FlymeDate; onLive: (date: FlymeDate | null) => void }) {
  const f = useFlyme();
  const sheet = props.sheet;
  const limits = props.limits;
  const years = [sheet.min?.year ?? 1900, sheet.max?.year ?? 2099] as const;
  let at = props.start;
  // The next time the panel opens, its title starts with the date it was given
  cleanup(() => props.onLive(null));
  const year = wheel(years[0], years[1], at.year, years[1] - years[0] >= 4);
  const monthWheel = (y: number, start: number) => {
    const [first, last] = limits.months(y);
    return wheel(first, last, start, last - first === 11);
  };
  const dayWheel = (y: number, m: number, start: number) => {
    const [first, last] = limits.days(y, m);
    return wheel(first, last, start, last - first === daysIn(y, m) - 1);
  };
  const month = signal(monthWheel(at.year, at.month));
  const day = signal(dayWheel(at.year, at.month, at.day));
  const now = () => limits.fit(year.value(), month().value(), day().value());
  // Nothing follows before all of them stand still. What only passes by takes no day away.
  effect(() => {
    if (year.turning() || month().turning() || day().turning()) return;
    const next = now();
    untracked(() => {
      if (next.year === at.year && next.month === at.month && next.day === at.day) return;
      at = next;
      props.onLive(next);
      // A wheel with other values is a new one
      const months = limits.months(next.year);
      if (months[0] !== month().first || months[1] !== month().last) month.set(monthWheel(next.year, next.month));
      const days = limits.days(next.year, next.month);
      if (days[0] !== day().first || days[1] !== day().last) day.set(dayWheel(next.year, next.month, next.day));
    });
  });
  // 300 points in all, a little less on a very narrow screen
  const part = () => Math.min((windowSize().width - 36) / 300, 1);
  const name = (i: number, unit: string) => f.texts().dateNames[i] ?? unit;
  const ticks = () => sheet.onTick?.();
  return [
    <View style={WheelRow}>
      <Wheel testID="flyme-year" wheel={year} unit={f.texts().year} width={120 * part()} apart={36} name={name(0, f.texts().year)} onTick={ticks} />
      <Each of={[month()]} key={(it) => it}>
        {(it) => <Wheel testID="flyme-month" wheel={it()} unit={f.texts().month} width={90 * part()} name={name(1, f.texts().month)} onTick={ticks} />}
      </Each>
      <Each of={[day()]} key={(it) => it}>
        {(it) => <Wheel testID="flyme-day" wheel={it()} unit={f.texts().day} width={90 * part()} name={name(2, f.texts().day)} onTick={ticks} />}
      </Each>
    </View>,
    // One of them may still be turning
    <FlymeAnswers
      top={20}
      onCancel={() => sheet.onDismiss()}
      onConfirm={() => {
        const date = now();
        sheet.onConfirm(FlymeDate(date.year, date.month, date.day));
      }}
    />,
  ];
}
