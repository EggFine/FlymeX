import { createAnimatedValue, signal, View } from "nsh";
import {
  FlymeAction,
  FlymeColorBar,
  FlymeColorItem,
  FlymeColorWindow,
  FlymeDialogText,
  FlymeGroup,
  FlymeHues,
  FlymeIconShape,
  FlymePanelButton,
  FlymePicker,
  FlymePickerWindow,
  FlymeScrim,
  FlymeSection,
  FlymeTip,
  FlymeWindow,
  useFlyme,
} from "flymex";
import { Download, Icon, Mail } from "../icons";
import { type Component, Page } from "../page";
import { chinese, say } from "../state";

type Props = { one: Component };

/** Known by the English name, which is also the order of the pinyin. */
const Cities: readonly (readonly [string, string])[] = [
  ["北京", "Beijing"],
  ["Berlin", "Berlin"],
  ["沧州", "Cangzhou"],
  ["成都", "Chengdu"],
  ["大连", "Dalian"],
  ["福州", "Fuzhou"],
  ["广州", "Guangzhou"],
  ["杭州", "Hangzhou"],
  ["合肥", "Hefei"],
  ["济南", "Jinan"],
  ["昆明", "Kunming"],
  ["兰州", "Lanzhou"],
  ["南京", "Nanjing"],
  ["Paris", "Paris"],
  ["青岛", "Qingdao"],
  ["上海", "Shanghai"],
  ["深圳", "Shenzhen"],
  ["天津", "Tianjin"],
  ["Tokyo", "Tokyo"],
  ["武汉", "Wuhan"],
  ["西安", "Xi'an"],
  ["厦门", "Xiamen"],
  ["银川", "Yinchuan"],
  ["郑州", "Zhengzhou"],
  ["珠海", "Zhuhai"],
];

export function PickerPage(props: Props) {
  const items = () => Cities.map(([zh, en]) => ({ key: en, label: chinese() ? zh : en }));
  const name = (key: string) => items().find((it) => it.key === key)?.label ?? key;
  const one = signal(false);
  const several = signal(false);
  const home = signal<readonly string[]>(["Zhuhai"]);
  const visited = signal<readonly string[]>([]);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("选择窗口", "Pickers")} />
      <FlymeGroup>
        <FlymeAction title={say("选一个", "Choose one")} summary={home().map(name).join(", ")} onPress={() => one.set(true)} />
        <FlymeAction
          title={say("选多个", "Choose several")}
          summary={visited().map(name).join(say("、", ", ")) || say("还没有选", "None yet")}
          onPress={() => several.set(true)}
        />
      </FlymeGroup>
      <FlymePickerWindow show={one()} label={say("所在城市", "Your city")} onDismiss={() => one.set(false)}>
        <FlymePicker
          title={say("所在城市", "Your city")}
          items={items()}
          initial={home()}
          onCancel={() => one.set(false)}
          onConfirm={(chosen) => {
            home.set(chosen);
            one.set(false);
          }}
        />
      </FlymePickerWindow>
      <FlymePickerWindow show={several()} label={say("去过的城市", "Cities visited")} onDismiss={() => several.set(false)}>
        <FlymePicker
          multiple
          title={say("去过的城市", "Cities visited")}
          items={items()}
          initial={visited()}
          onCancel={() => several.set(false)}
          onConfirm={(chosen) => {
            visited.set(chosen);
            several.set(false);
          }}
        />
      </FlymePickerWindow>
    </Page>
  );
}

export function WindowPage(props: Props) {
  const f = useFlyme();
  const open = signal(false);
  const shown = createAnimatedValue(0);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("窗口", "Windows")} />
      <FlymeGroup>
        <FlymeAction title={say("在中间打开", "Open in the middle")} onPress={() => open.set(true)} />
      </FlymeGroup>
      <FlymeWindow
        show={open()}
        onDismiss={() => open.set(false)}
        label={say("窗口", "Window")}
        enter={() => shown.timing(1, { duration: 250, easing: [0.4, 0, 0.2, 1] })}
        leave={() => shown.timing(0, { duration: 180, easing: [0.4, 0, 0.2, 1] })}
      >
        <FlymeScrim color={f.tones().dim} amount={shown} onDismiss={() => open.set(false)} />
        <View style={{ flex: 1, alignItems: "center", justifyContent: "center", paddingHorizontal: 48, pointerEvents: "box-none" }}>
          <View
            style={{
              maxWidth: 320,
              padding: 24,
              gap: 20,
              borderRadius: 20,
              backgroundColor: f.tones().picker,
              opacity: shown,
              scale: shown.interpolate({ inputRange: [0, 1], outputRange: [0.9, 1] }),
            }}
          >
            <FlymeDialogText
              text={say(
                "圆角、动画和内容写在示例里，组件库只提供窗口和遮罩。",
                "The corners, the motion and the content come from this example. The library brings the window and the shade.",
              )}
            />
            <FlymePanelButton primary text={say("关闭", "Close")} onPress={() => open.set(false)} />
          </View>
        </View>
      </FlymeWindow>
    </Page>
  );
}

export function TipPage(props: Props) {
  const open = signal(-1);
  const texts = () => [
    say("从这里下载，完成后会通知你。", "Download it here. You will be told when it is done."),
    say("这里", "Here"),
    say("气泡会留在屏幕里", "The bubble stays on the screen"),
  ];
  const spot = (i: number) => (
    <View>
      <Icon icon={i === 0 ? Download : Mail} />
      <FlymeTip show={open() === i} text={texts()[i]!} onDismiss={() => open() === i && open.set(-1)} />
    </View>
  );
  return (
    <Page one={props.one}>
      <FlymeSection label={say("提示", "Tips")} />
      <FlymeGroup>
        <FlymeAction title={say("指着图标", "Point at the icon")} trailing={spot(0)} onPress={() => open.set(0)} />
        <FlymeAction title={say("较短的文字", "A short one")} trailing={spot(1)} onPress={() => open.set(1)} />
        <FlymeAction title={say("指着左边", "Point to the other side")} trailing={<View />} onPress={() => open.set(2)} />
        <View style={{ flexDirection: "row", paddingLeft: 16, paddingBottom: 16 }}>{spot(2)}</View>
      </FlymeGroup>
    </Page>
  );
}

export function ColorPage(props: Props) {
  const color = signal("#26CBFF");
  const open = signal(false);
  const hue = signal(0.55);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("常用颜色", "Common colors")} />
      <FlymeGroup>
        <FlymeColorItem title={say("强调色", "Accent color")} value={color()} onConfirm={color.set} />
      </FlymeGroup>
      <FlymeSection label={say("色轮", "Color wheel")} />
      <FlymeGroup>
        <FlymeAction
          title={say("直接打开色轮", "Open the wheel")}
          summary={code(color())}
          trailing={<View style={{ width: 24, height: 24, borderRadius: 12, backgroundColor: color() }} />}
          onPress={() => open.set(true)}
        />
      </FlymeGroup>
      <FlymeSection label={say("颜色条", "Color bar")} />
      <FlymeGroup>
        <FlymeColorBar name={say("色相", "Hue")} value={hue()} colors={FlymeHues} style={{ margin: 16 }} onValueChange={hue.set} />
      </FlymeGroup>
      <FlymeColorWindow show={open()} title={say("强调色", "Accent color")} start={color()} onDismiss={() => open.set(false)} onConfirm={color.set} />
    </Page>
  );
}

/** As the color window writes it: the alpha in front, and only where there is one. */
const code = (color: string) => (color.length > 7 ? `#${color.slice(7)}${color.slice(1, 7)}` : color);

function Tone(props: { name: string; color: string }) {
  const f = useFlyme();
  return (
    <FlymeAction
      title={props.name}
      summary={code(props.color)}
      trailing={
        <View style={{ width: 32, height: 32, borderRadius: 16, borderWidth: 1, borderColor: f.colors().divider, backgroundColor: props.color }} />
      }
    />
  );
}

export function ThemePage(props: Props) {
  const f = useFlyme();
  return (
    <Page one={props.one}>
      <FlymeSection label="FlymeColors" />
      <FlymeGroup>
        <Each of={["accent", "pageBackground", "cardSurface", "elevatedSurface", "primaryText", "secondaryText", "divider"] as const}>
          {(name) => <Tone name={name()} color={f.colors()[name()]} />}
        </Each>
      </FlymeGroup>
      <FlymeSection label="FlymeTones" />
      <FlymeGroup>
        <Each of={["track", "strong", "soft", "hint", "error"] as const}>{(name) => <Tone name={name()} color={f.tones()[name()]} />}</Each>
      </FlymeGroup>
    </Page>
  );
}

export function ShapePage(props: Props) {
  const f = useFlyme();
  const icons = () => [
    [Download, f.colors().accent],
    [Mail, "#FF833E"],
    [Download, "#59E742"],
  ] as const;
  return (
    <Page one={props.one}>
      <FlymeSection label={say("图标", "Icons")} />
      <FlymeGroup>
        <View style={{ flexDirection: "row", justifyContent: "space-evenly", padding: 16 }}>
          <Each of={icons()} key={(_, i) => i}>
            {(it) => (
              <View
                style={{ width: 64, height: 64, alignItems: "center", justifyContent: "center", clipPath: FlymeIconShape, borderRadius: 14, backgroundColor: it()[1] }}
              >
                <Icon icon={it()[0]} size={32} color="#FFFFFF" />
              </View>
            )}
          </Each>
        </View>
      </FlymeGroup>
    </Page>
  );
}
