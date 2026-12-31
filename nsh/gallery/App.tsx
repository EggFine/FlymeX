import { mount, signal } from "nsh";
import { Window } from "nsh/desktop";
import { FlymeAction, FlymeButton, FlymeChoice, FlymeGroup, FlymeScaffold, FlymeSection, FlymeSeekBar, FlymeSlideTabs, FlymeStepBar, FlymeTabs, FlymeTheme, FlymeToggle, FlymeCheck, FlymeRadioRow, FlymeWeekdays, FlymeChips } from "flymex";

function Try() {
  const on = signal(true);
  const tab = signal(0);
  const v = signal(0.4);
  const s = signal(1);
  const days = signal<ReadonlySet<number>>(new Set([0, 1]));
  return (
    <FlymeScaffold title="Try" onBack={() => {}} actions={[{ text: "Reset", onPress: () => on.set(false) }, { text: "Something longer", onPress: () => {} }]}>
      <FlymeTabs names={["One", "Two", "Three"]} selected={tab()} onSelect={tab.set} />
      <FlymeSlideTabs names={["One", "Two", "Three"]} selected={tab()} onSelect={tab.set} />
      <FlymeSection label="Section" />
      <FlymeGroup>
        <FlymeToggle title="Switch" summary="Below" checked={on()} onCheckedChange={on.set} />
        <FlymeToggle title="Off" checked={true} disabled />
        <FlymeAction title="Action" summary="Leads on" onPress={() => {}} />
        <FlymeChoice title="Choice" options={["A", "B", "C"]} selectedIndex={s()} onSelectedIndexChange={s.set} />
        <FlymeRadioRow title="Radio" selected={on()} onSelect={() => on.set(!on())} />
        <FlymeAction title="Check" trailing={<FlymeCheck checked={on()} />} onPress={() => on.set(!on())} />
      </FlymeGroup>
      <FlymeSeekBar title="Seek" value={v()} label={`${Math.round(v() * 100)} %`} onValueChange={v.set} onReset={() => v.set(0)} />
      <FlymeStepBar title="Step" stops={5} selected={s()} labels={["a", "b", "c", "d", "e"]} onSelect={s.set} />
      <FlymeWeekdays chosen={days()} onChange={days.set} />
      <FlymeChips names={["One", "Two", "Three"]} selected={tab()} onSelect={tab.set} />
      <FlymeButton text="Button" onPress={() => {}} />
    </FlymeScaffold>
  );
}

mount(() => (
  <Window id="main" title="FlymeX">
    <FlymeTheme>
      <Try />
    </FlymeTheme>
  </Window>
));
