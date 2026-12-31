import { mount, openUrl } from "nsh";
import { NavPage, NavStack } from "nsh/base";
import { Window } from "nsh/desktop";
import { FlymeAction, FlymeChoice, FlymeGroup, FlymeScaffold, FlymeSection, FlymeTheme, FlymeToggle } from "flymex";
import { Kinds } from "./components";
import { nav, Note } from "./page";
import { chinese, dark, isDark, say, texts } from "./state";

const Source = "github.com/EggFine/FlymeX";

/** A list of all components. Each leads to a page on which it can be tried. */
function Catalog() {
  return (
    <FlymeScaffold
      title="FlymeX"
      actions={[
        { text: say("切换深色模式", "Switch dark mode"), onPress: () => dark.set(!isDark()) },
        { text: say("English", "简体中文"), onPress: () => chinese.set(!chinese()) },
      ]}
    >
      <FlymeSection label={say("外观", "Appearance")} />
      <FlymeGroup>
        <FlymeToggle title={say("深色模式", "Dark mode")} checked={isDark()} onCheckedChange={dark.set} />
        <FlymeChoice
          title={say("语言", "Language")}
          options={["简体中文", "English"]}
          selectedIndex={chinese() ? 0 : 1}
          onSelectedIndexChange={(index) => chinese.set(index === 0)}
        />
      </FlymeGroup>
      <Each of={Kinds}>
        {(kind) => [
          <FlymeSection label={say(kind().zh, kind().en)} />,
          <FlymeGroup>
            <Each of={kind().components}>
              {(one) => <FlymeAction title={say(one().zh, one().en)} summary={one().api} onPress={() => nav.push(one())} />}
            </Each>
          </FlymeGroup>,
        ]}
      </Each>
      <FlymeSection label={say("关于", "About")} />
      <FlymeGroup>
        <FlymeAction title={say("源代码", "Source code")} summary={Source} onPress={() => void openUrl(`https://${Source}`)} />
      </FlymeGroup>
      <Note
        text={say(
          "FlymeX 是非官方项目，与魅族没有关联。Flyme 是魅族的商标。",
          "FlymeX is unofficial and not affiliated with Meizu. Flyme is a trademark of Meizu.",
        )}
      />
    </FlymeScaffold>
  );
}

mount(() => (
  <Window id="main" title="FlymeX">
    <FlymeTheme isDark={isDark()} texts={texts()}>
      <NavStack state={nav} style={{ flex: 1 }}>
        {(one) => (
          <NavPage headerVisible={false} title={one ? say(one.zh, one.en) : "FlymeX"} statusBar={{ foreground: isDark() ? "light" : "dark" }}>
            {one ? <one.page one={one} /> : <Catalog />}
          </NavPage>
        )}
      </NavStack>
    </FlymeTheme>
  </Window>
));
