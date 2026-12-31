import { type JSX, Text, View } from "nsh";
import { createNavStack } from "nsh/base";
import { FlymeScaffold, type FlymeMenuItem, useFlyme } from "flymex";
import { say } from "./state";

/** One line of the list. `api` names what it shows, as in the code, and `page` is where it can be tried. */
export interface Component {
  zh: string;
  en: string;
  api: string;
  aboutZh: string;
  aboutEn: string;
  page: (props: { one: Component }) => JSX.Element;
}

/** The list at the bottom, and the page of a component on it. */
export const nav = createNavStack<Component | null>([null]);

/** The page of one component: what it is for, and then the thing itself. */
export function Page(props: {
  one: Component;
  actions?: readonly FlymeMenuItem[];
  bottomBar?: JSX.Element;
  titleBar?: JSX.Element;
  children?: JSX.Element;
}) {
  return (
    <FlymeScaffold
      title={say(props.one.zh, props.one.en)}
      onBack={() => nav.pop()}
      actions={props.actions}
      bottomBar={props.bottomBar}
      titleBar={props.titleBar}
    >
      <Note text={say(props.one.aboutZh, props.one.aboutEn)} />
      {props.children}
    </FlymeScaffold>
  );
}

export function Note(props: { text: string }) {
  const f = useFlyme();
  return (
    <Text style={{ marginHorizontal: 32, marginVertical: 8, color: f.colors().secondaryText, fontSize: 14, lineHeight: 20 }}>{props.text}</Text>
  );
}

/** The page runs on behind the bar. Its ground reaches below the navigation bar, to the edge of the screen. */
export function BottomBar(props: { children?: JSX.Element }) {
  const f = useFlyme();
  return (
    <View style={{ paddingHorizontal: 52, paddingVertical: 12 }}>
      <View style={{ position: "absolute", left: 0, right: 0, top: 0, height: 400, backgroundColor: f.colors().pageBackground }} />
      {props.children}
    </View>
  );
}
