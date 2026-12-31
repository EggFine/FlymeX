import { cleanup, Scroll, signal, Text, View } from "nsh";
import {
  FlymeAction,
  FlymeBadge,
  FlymeBottomBar,
  FlymeButton,
  type FlymeButtonLook,
  FlymeCodeInput,
  FlymeCommand,
  FlymeEmpty,
  FlymeFootButton,
  FlymeGroup,
  FlymeLoading,
  FlymeNotice,
  FlymePageDots,
  FlymeProgressBar,
  FlymeProgressButton,
  FlymeProgressRing,
  type FlymeProgressState,
  FlymeSection,
  FlymeSlideTabs,
  FlymeTabs,
  FlymeToggle,
  rememberFlymeToast,
  useFlyme,
} from "flymex";
import { Download, Folder, Person, Photo, Saved } from "../icons";
import { BottomBar, type Component, Page } from "../page";
import { say } from "../state";

type Props = { one: Component };
const upTo = (count: number) => Array.from({ length: count }, (_, i) => i + 1);

export function ScaffoldPage(props: Props) {
  const last = signal<(() => string) | null>(null);
  const share = () => say("分享", "Share");
  const copy = () => say("复制", "Duplicate");
  const remove = () => say("删除", "Delete");
  const save = () => say("保存", "Save");
  const act = (what: () => string) => ({ text: what(), onPress: () => last.set(what) });
  return (
    <Page
      one={props.one}
      actions={[act(share), act(copy), act(remove)]}
      bottomBar={
        <BottomBar>
          <FlymeFootButton text={save()} onPress={() => last.set(save)} />
        </BottomBar>
      }
    >
      <FlymeSection label={say("最近一次操作", "Last action")} />
      <FlymeGroup>
        <FlymeAction title={last()?.() ?? say("还没有", "None yet")} />
      </FlymeGroup>
      <FlymeSection label={say("页面内容", "Content of the page")} />
      <FlymeGroup>
        <Each of={upTo(12)}>{(i) => <FlymeAction title={say(`第 ${i()} 行`, `Row ${i()}`)} />}</Each>
      </FlymeGroup>
    </Page>
  );
}

export function TabsPage(props: Props) {
  const two = signal(0);
  const three = signal(1);
  const calls = signal(true);
  const keys = signal(false);
  return (
    <Page one={props.one}>
      <FlymeTabs names={[say("铃声", "Sound"), say("振动", "Vibration")]} selected={two()} onSelect={two.set} />
      <If
        when={two() === 0}
        else={
          <View>
            <FlymeSection label={say("振动", "Vibration")} />
            <FlymeGroup>
              <FlymeToggle title={say("来电时振动", "Vibrate for calls")} checked={calls()} onCheckedChange={calls.set} />
              <FlymeToggle title={say("触摸时振动", "Vibrate on touch")} checked={keys()} onCheckedChange={keys.set} />
            </FlymeGroup>
          </View>
        }
      >
        <FlymeSection label={say("铃声", "Sound")} />
        <FlymeGroup>
          <FlymeAction title={say("来电", "Calls")} summary={say("默认", "Default")} />
          <FlymeAction title={say("通知", "Notifications")} summary={say("水滴", "Drop")} />
        </FlymeGroup>
      </If>
      <FlymeSection label={say("三个标签", "Three tabs")} />
      <FlymeTabs names={[say("日", "Day"), say("周", "Week"), say("月", "Month")]} selected={three()} onSelect={three.set} />
    </Page>
  );
}

export function SlideTabsPage(props: Props) {
  const few = signal(0);
  const many = signal(5);
  const kinds = () => [say("闹钟", "Alarm"), say("时钟", "Clock"), say("计时", "Timer")];
  const topics = () => [
    say("推荐", "For you"),
    say("热点", "Top stories"),
    say("科技", "Technology"),
    say("数码", "Gadgets"),
    say("体育", "Sports"),
    say("财经", "Finance"),
    say("汽车", "Cars"),
    say("旅行", "Travel"),
    say("美食", "Food"),
    say("音乐", "Music"),
  ];
  return (
    <Page one={props.one}>
      <FlymeSection label={say("放得下", "All of them fit")} />
      <FlymeSlideTabs names={kinds()} selected={few()} onSelect={few.set} />
      <FlymeGroup style={{ marginTop: 8 }}>
        <FlymeAction title={kinds()[few()]!} />
      </FlymeGroup>
      <FlymeSection label={say("可以滚动", "They scroll")} />
      <FlymeSlideTabs names={topics()} selected={many()} onSelect={many.set} />
      <FlymeGroup style={{ marginTop: 8 }}>
        <Each of={upTo(3)}>{(i) => <FlymeAction title={`${topics()[many()]} ${i()}`} />}</Each>
      </FlymeGroup>
    </Page>
  );
}

export function BottomBarPage(props: Props) {
  const section = signal(0);
  const sections = () => [
    { text: say("文件", "Files"), icon: Folder },
    { text: say("相册", "Photos"), icon: Photo, badge: () => <FlymeBadge count={3} /> },
    { text: say("收藏", "Saved"), icon: Saved },
    { text: say("我的", "Me"), icon: Person, badge: () => <FlymeBadge /> },
  ];
  const name = () => sections()[section()]!.text;
  return (
    <Page one={props.one} bottomBar={<FlymeBottomBar items={sections()} selected={section()} onSelect={section.set} />}>
      <FlymeSection label={name()} />
      <FlymeGroup>
        <Each of={upTo(12)}>{(i) => <FlymeAction title={`${name()} ${i()}`} />}</Each>
      </FlymeGroup>
    </Page>
  );
}

export function FootButtonPage(props: Props) {
  const taps = signal(0);
  const enabled = signal(true);
  const more = () => taps.update((n) => n + 1);
  return (
    <Page
      one={props.one}
      bottomBar={
        <BottomBar>
          <FlymeFootButton text={say("开始", "Start")} disabled={!enabled()} onPress={more} />
        </BottomBar>
      }
    >
      <FlymeSection label={say("状态", "State")} />
      <FlymeGroup>
        <FlymeToggle title={say("可以点按", "Enabled")} checked={enabled()} onCheckedChange={enabled.set} />
        <FlymeAction title={say("点按次数", "Taps")} summary={`${taps()}`} />
      </FlymeGroup>
      <FlymeSection label={say("放在页面里", "Within the page")} />
      <View style={{ paddingHorizontal: 24, gap: 12 }}>
        <FlymeFootButton text={say("继续", "Continue")} onPress={more} />
        <FlymeFootButton text={say("不可用", "Not available")} disabled onPress={() => {}} />
      </View>
    </Page>
  );
}

export function ButtonPage(props: Props) {
  const taps = signal(0);
  const looks = (): [string, FlymeButtonLook][] => [
    [say("主要", "Filled"), "filled"],
    [say("次要", "Light"), "light"],
    [say("描边", "Outline"), "outline"],
    [say("删除", "Delete"), "delete"],
  ];
  const large = (disabled: boolean, from: number) => (
    <View style={{ flexDirection: "row", gap: 20 }}>
      <Each of={looks().slice(from, from + 2)}>
        {(look) => <FlymeButton text={look()[0]} look={look()[1]} disabled={disabled} style={{ flex: 1 }} onPress={() => taps.update((n) => n + 1)} />}
      </Each>
    </View>
  );
  const all = (disabled: boolean) => (
    <View style={{ paddingHorizontal: 16, paddingVertical: 8, gap: 16 }}>
      {large(disabled, 0)}
      {large(disabled, 2)}
    </View>
  );
  const small = (disabled: boolean) => (
    <View style={{ flexDirection: "row", flexWrap: "wrap", justifyContent: "center", gap: 12, paddingHorizontal: 16, paddingVertical: 8 }}>
      <Each of={looks()}>
        {(look) => <FlymeButton small text={look()[0]} look={look()[1]} disabled={disabled} onPress={() => taps.update((n) => n + 1)} />}
      </Each>
    </View>
  );
  return (
    <Page one={props.one}>
      <FlymeSection label={say("大按钮", "Large")} />
      {all(false)}
      <FlymeSection label={say("小按钮", "Small")} />
      {small(false)}
      <FlymeSection label={say("不可用", "Not available")} />
      {all(true)}
      {small(true)}
      <FlymeSection label={say("结果", "Result")} />
      <FlymeGroup>
        <FlymeAction title={say("点按次数", "Taps")} summary={`${taps()}`} />
      </FlymeGroup>
    </Page>
  );
}

export function ToastPage(props: Props) {
  return (
    <Page one={props.one}>
      <ToastRows />
    </Page>
  );
}

/** Below the scaffold, which shows the messages. */
function ToastRows() {
  const toast = rememberFlymeToast();
  return (
    <View>
      <FlymeSection label={say("在底部", "At the bottom")} />
      <FlymeGroup>
        <FlymeAction title={say("一句话", "A few words")} onPress={() => toast(say("已复制到剪贴板", "Copied"))} />
        <FlymeAction
          title={say("较长的说明", "A longer text")}
          onPress={() =>
            toast(
              say(
                "没有连接网络，稍后会自动重试。你也可以在设置里手动刷新。",
                "No network connection. It will retry automatically, or you can refresh in Settings.",
              ),
            )
          }
        />
      </FlymeGroup>
      <FlymeSection label={say("在中间", "In the middle")} />
      <FlymeGroup>
        <FlymeAction title={say("完成", "Done")} onPress={() => toast(say("已保存", "Saved"), true)} />
      </FlymeGroup>
    </View>
  );
}

export function LoadingPage(props: Props) {
  const ready = signal(true);
  return (
    <Page one={props.one}>
      <FlymeLoading style={{ paddingVertical: 48 }} />
      <FlymeSection label={say("用在列表里", "In a list")} />
      <FlymeGroup>
        <If when={ready()} else={<FlymeLoading style={{ paddingVertical: 48 }} />}>
          <FlymeAction title={say("客厅", "Living room")} summary={say("已连接", "Connected")} />
          <FlymeAction title={say("卧室", "Bedroom")} summary={say("未连接", "Not connected")} />
          <FlymeCommand
            title={say("重新搜索", "Search again")}
            onPress={() => {
              ready.set(false);
              setTimeout(() => ready.set(true), 2500);
            }}
          />
        </If>
      </FlymeGroup>
    </Page>
  );
}

/** Something that takes a while: null until it is started, and then up to 1. */
function work(start: number | null) {
  const done = signal(start);
  let timer: ReturnType<typeof setInterval> | undefined;
  const stop = () => clearInterval(timer);
  cleanup(stop);
  return {
    done,
    begin(from: number | null) {
      stop();
      done.set(from);
      if (from === null) return;
      timer = setInterval(() => {
        done.set(Math.min((done() ?? 1) + 0.08, 1));
        if (done() === 1) stop();
      }, 400);
    },
  };
}

const percent = (part: number) => `${Math.round(part * 100)}%`;

export function ProgressBarPage(props: Props) {
  const { done, begin } = work(0.6);
  const part = () => done() ?? 0;
  const inside = { marginHorizontal: 16, marginBottom: 16 };
  return (
    <Page one={props.one}>
      <FlymeSection label={say("知道进度", "Progress is known")} />
      <FlymeGroup>
        <FlymeAction
          title={say("系统更新", "System update")}
          summary={part() < 1 ? say(`已下载 ${percent(part())}`, `${percent(part())} downloaded`) : say("下载完成", "Downloaded")}
        />
        <FlymeProgressBar progress={part()} label={say("系统更新", "System update")} style={inside} />
        <FlymeCommand title={say("重新下载", "Download again")} onPress={() => begin(0)} />
      </FlymeGroup>
      <FlymeSection label={say("不知道进度", "Progress is not known")} />
      <FlymeGroup>
        <FlymeAction title={say("正在连接", "Connecting")} />
        <FlymeProgressBar progress={null} label={say("正在连接", "Connecting")} style={inside} />
      </FlymeGroup>
    </Page>
  );
}

export function ProgressRingPage(props: Props) {
  const { done, begin } = work(0.6);
  const part = () => done() ?? 0;
  return (
    <Page one={props.one}>
      <FlymeSection label={say("放在行尾", "At the end of a row")} />
      <FlymeGroup>
        <FlymeAction
          title={say("音乐", "Music")}
          summary={say(`正在下载 ${percent(part())}`, `Downloading, ${percent(part())}`)}
          trailing={<FlymeProgressRing progress={part()} />}
        />
        <FlymeAction title={say("照片", "Photos")} summary={say("正在等待", "Waiting")} trailing={<FlymeProgressRing progress={null} />} />
        <FlymeCommand title={say("重新下载", "Download again")} onPress={() => begin(0)} />
      </FlymeGroup>
      <FlymeSection label={say("中间有内容", "With something in the middle")} />
      <FlymeGroup>
        <View style={{ flexDirection: "row", justifyContent: "space-evenly", alignItems: "center", padding: 16 }}>
          <FlymeProgressRing progress={part()} text={percent(part())} />
          <FlymeProgressRing progress={part()} icon={Download} label={say("下载", "Download")} />
          <FlymeProgressRing progress={part()} text={percent(part())} line={5} style={{ width: 80, height: 80 }} />
        </View>
      </FlymeGroup>
    </Page>
  );
}

export function ProgressButtonPage(props: Props) {
  const get = () => say("下载", "Get");
  const stop = () => say("停止", "Stop");
  const tryOut = (start: number | null, wide: boolean) => {
    const { done, begin } = work(start);
    const state = (): FlymeProgressState => (done() === null ? "ready" : done()! < 1 ? "running" : "done");
    const text = () => ({ ready: get(), running: wide ? percent(done() ?? 0) : stop(), done: say("打开", "Open"), failed: "" })[state()];
    return (
      <FlymeProgressButton
        wide={wide}
        text={text()}
        state={state()}
        progress={done()}
        style={wide ? { margin: 16 } : undefined}
        onPress={() => begin(state() === "ready" ? 0 : null)}
      />
    );
  };
  return (
    <Page one={props.one}>
      <FlymeSection label={say("宽按钮", "Wide")} />
      <FlymeGroup>
        {tryOut(null, true)}
        {tryOut(0.48, true)}
      </FlymeGroup>
      <FlymeSection label={say("小按钮", "Small")} />
      <FlymeGroup>
        <FlymeAction title={say("时钟", "Clock")} summary={say("还没有下载", "Not downloaded")} trailing={tryOut(null, false)} />
        <FlymeAction title={say("日历", "Calendar")} summary={say("正在下载", "Downloading")} trailing={tryOut(0.6, false)} />
        <FlymeAction title={say("天气", "Weather")} summary={say("已经安装", "Installed")} trailing={tryOut(1, false)} />
        <FlymeAction
          title={say("地图", "Maps")}
          summary={say("不知道进度", "Progress not known")}
          trailing={<FlymeProgressButton text={stop()} state="running" onPress={() => {}} />}
        />
        <FlymeAction
          title={say("音乐", "Music")}
          summary={say("下载失败", "Download failed")}
          trailing={<FlymeProgressButton text={say("重试", "Retry")} state="failed" onPress={() => {}} />}
        />
        <FlymeAction
          title={say("相机", "Camera")}
          summary={say("不可用", "Not available")}
          trailing={<FlymeProgressButton text={get()} state="ready" disabled onPress={() => {}} />}
        />
      </FlymeGroup>
    </Page>
  );
}

export function EmptyPage(props: Props) {
  const found = signal(false);
  return (
    <Page one={props.one}>
      <If
        when={found()}
        else={
          <FlymeEmpty
            title={say("还没有录音", "No recordings yet")}
            summary={say("录好的声音会显示在这里。", "What you record will show up here.")}
            action={say("添加示例", "Add a sample")}
            onAction={() => found.set(true)}
            style={{ height: 560, flexGrow: 0, flexShrink: 0, flexBasis: "auto" }}
          />
        }
      >
        <FlymeSection label={say("录音", "Recordings")} />
        <FlymeGroup>
          <FlymeAction title={say("录音 1", "Recording 1")} summary="00:42" />
          <FlymeCommand title={say("全部删除", "Delete all")} onPress={() => found.set(false)} />
        </FlymeGroup>
      </If>
    </Page>
  );
}

export function PageDotsPage(props: Props) {
  const f = useFlyme();
  const page = signal(1);
  const width = signal(0);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("左右滑动", "Swipe sideways")} />
      <Scroll
        horizontal
        pagingEnabled
        scrollbar={false}
        contentOffset={{ x: width() }}
        onLayout={({ bounds }) => width.set(bounds.size.width)}
        onScroll={({ offset }) => width() && page.set(Math.min(Math.max(Math.round(offset.x / width()), 0), 3))}
      >
        <View style={{ flexDirection: "row" }}>
          <Each of={upTo(4)}>
            {(i) => (
              <View style={{ width: width(), paddingHorizontal: 16 }}>
                <View style={{ height: 200, alignItems: "center", justifyContent: "center", borderRadius: 10, backgroundColor: f.colors().cardSurface }}>
                  <Text style={{ color: f.colors().secondaryText, fontSize: 17 }}>{say(`第 ${i()} 页`, `Page ${i()}`)}</Text>
                </View>
              </View>
            )}
          </Each>
        </View>
      </Scroll>
      <FlymePageDots count={4} page={page()} style={{ alignSelf: "center", margin: 16 }} />
    </Page>
  );
}

export function NoticePage(props: Props) {
  const on = signal(false);
  const opened = signal(0);
  const closed = signal(false);
  return (
    <Page one={props.one}>
      <If when={!on()}>
        <FlymeNotice text={say("通知权限已关闭", "Notifications are off")} action={say("开启", "Turn on")} onAction={() => on.set(true)} />
      </If>
      <FlymeNotice text={say("有新版本可以下载", "A new version is ready to download")} onAction={() => opened.update((n) => n + 1)} />
      <If when={!closed()}>
        <FlymeNotice
          warning
          text={say("存储空间不足，部分功能可能无法使用。", "Storage is almost full. Some features may stop working.")}
          onClose={() => closed.set(true)}
        />
      </If>
      <FlymeSection label={say("状态", "State")} />
      <FlymeGroup>
        <FlymeAction title={say("打开次数", "Opened")} summary={`${opened()}`} />
        <FlymeCommand
          title={say("全部显示", "Show all")}
          disabled={!on() && !closed()}
          onPress={() => {
            on.set(false);
            closed.set(false);
          }}
        />
      </FlymeGroup>
    </Page>
  );
}

export function CodePage(props: Props) {
  const right = "123456";
  const code = signal("");
  const wrong = signal(false);
  const done = signal(false);
  const pin = signal("20");
  return (
    <Page one={props.one}>
      <FlymeCodeInput
        title={done() ? say("密码正确", "That is the code") : say(`输入 ${right}`, `Enter ${right}`)}
        value={code()}
        error={wrong() ? say("密码错误，请重试", "Wrong code, try again") : undefined}
        style={{ marginTop: 20 }}
        onFull={(it) => {
          if (it === right) done.set(true);
          else {
            wrong.set(true);
            code.set("");
          }
        }}
        onValueChange={(it) => {
          code.set(it);
          wrong.set(false);
          done.set(false);
        }}
      />
      <FlymeSection label={say("用系统键盘", "With the keyboard of the system")} />
      <FlymeCodeInput title={say("四位数字", "Four digits")} value={pin()} length={4} pad={false} onValueChange={pin.set} />
      <FlymeSection label={say("不可用", "Not available")} />
      <FlymeCodeInput title={say("请稍后再试", "Try again later")} value="12" length={4} pad={false} disabled onValueChange={() => {}} />
    </Page>
  );
}
