import { type JSX, signal, Text, View } from "nsh";
import {
  FlymeAction,
  FlymeArrow,
  FlymeBadge,
  FlymeBadgeBox,
  FlymeCheck,
  FlymeChips,
  FlymeChoice,
  FlymeChoiceSheet,
  FlymeCommand,
  FlymeFold,
  FlymeFoldText,
  FlymeGroup,
  FlymeRadio,
  FlymeRadioRow,
  FlymeRating,
  FlymeSection,
  FlymeSeekBar,
  FlymeSelectActions,
  FlymeSelectBar,
  FlymeStepBar,
  FlymeToggle,
  FlymeWeekdays,
  useFlyme,
} from "flymex";
import { Bin, Icon, Mail, Rename, Share } from "../icons";
import { type Component, Page } from "../page";
import { say } from "../state";

type Props = { one: Component };

export function GroupPage(props: Props) {
  return (
    <Page one={props.one}>
      <FlymeSection label={say("显示", "Display")} />
      <FlymeGroup>
        <FlymeAction title={say("亮度", "Brightness")} summary={say("自动", "Automatic")} />
        <FlymeAction title={say("字体大小", "Font size")} summary={say("标准", "Normal")} />
      </FlymeGroup>
      <FlymeSection label={say("声音", "Sound")} />
      <FlymeGroup>
        <FlymeAction title={say("铃声", "Ringtone")} summary={say("默认", "Default")} />
        <FlymeAction title={say("音量", "Volume")} summary="70%" />
      </FlymeGroup>
      <FlymeSection label={say("只有一行", "A single row")} />
      <FlymeGroup>
        <FlymeAction title={say("关于手机", "About phone")} />
      </FlymeGroup>
    </Page>
  );
}

export function TogglePage(props: Props) {
  const wifi = signal(true);
  const bluetooth = signal(false);
  const haptics = signal(true);
  const sleep = signal(false);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("只有标题", "Title only")} />
      <FlymeGroup>
        <FlymeToggle title="Wi-Fi" checked={wifi()} onCheckedChange={wifi.set} />
        <FlymeToggle title={say("蓝牙", "Bluetooth")} checked={bluetooth()} onCheckedChange={bluetooth.set} />
      </FlymeGroup>
      <FlymeSection label={say("带说明", "With a summary")} />
      <FlymeGroup>
        <FlymeToggle
          title={say("触感反馈", "Haptic feedback")}
          summary={say("打字和切换开关时振动", "Vibrate when typing and switching")}
          checked={haptics()}
          onCheckedChange={haptics.set}
        />
        <FlymeToggle
          title={say("睡眠模式", "Sleep mode")}
          summary={say("晚上 11 点到早上 7 点不响铃", "No ringing from 11 pm to 7 am")}
          checked={sleep()}
          onCheckedChange={sleep.set}
        />
      </FlymeGroup>
      <FlymeSection label={say("不可用", "Not available")} />
      <FlymeGroup>
        <FlymeToggle title={say("省电模式", "Power saving")} summary={say("充电时不能打开", "Not while charging")} checked={false} disabled />
        <FlymeToggle title={say("移动数据", "Mobile data")} checked disabled />
      </FlymeGroup>
    </Page>
  );
}

export function RowsPage(props: Props) {
  const f = useFlyme();
  const taps = signal(0);
  const more = () => taps.update((n) => n + 1);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("可以点按", "Can be touched")} />
      <FlymeGroup>
        <FlymeAction title={say("点按次数", "Taps")} summary={`${taps()}`} onPress={more} />
        <FlymeAction
          title={say("右边放自己的内容", "Content of your own")}
          trailing={
            <View style={{ flexDirection: "row", alignItems: "center" }}>
              <Text style={{ color: f.colors().accent, fontSize: 14 }}>{say("已登录", "Signed in")}</Text>
              <FlymeArrow />
            </View>
          }
          onPress={more}
        />
      </FlymeGroup>
      <FlymeSection label={say("只显示", "For reading only")} />
      <FlymeGroup>
        <FlymeAction title={say("型号", "Model")} summary="FlymeX" />
      </FlymeGroup>
      <FlymeSection label={say("直接执行", "Does it right away")} />
      <FlymeGroup>
        <FlymeCommand title={say("次数清零", "Reset the counter")} disabled={taps() === 0} onPress={() => taps.set(0)} />
        <FlymeCommand
          title={say("增加十次", "Add ten")}
          summary={say("可以带一行说明", "It can have a summary")}
          onPress={() => taps.update((n) => n + 10)}
        />
      </FlymeGroup>
      <FlymeSection label={say("不可用", "Not available")} />
      <FlymeGroup>
        <FlymeAction title={say("系统更新", "System update")} summary={say("没有连接网络", "No network")} disabled onPress={() => {}} />
      </FlymeGroup>
    </Page>
  );
}

export function ChoicePage(props: Props) {
  const speed = signal(1);
  const rest = signal(2);
  const open = signal(false);
  const speeds = () => [say("慢", "Slow"), say("标准", "Normal"), say("快", "Fast")];
  const times = () =>
    [15, 30, 60, 120, 300, 600].map((it) =>
      it < 60 ? say(`${it} 秒`, `${it} seconds`) : say(`${it / 60} 分钟`, it === 60 ? "1 minute" : `${it / 60} minutes`),
    );
  return (
    <Page one={props.one}>
      <FlymeSection label={say("列表行自带面板", "A row with its panel")} />
      <FlymeGroup>
        <FlymeChoice title={say("动画速度", "Animation speed")} options={speeds()} selectedIndex={speed()} onSelectedIndexChange={speed.set} />
        <FlymeChoice title={say("自动息屏", "Screen timeout")} options={times()} selectedIndex={rest()} onSelectedIndexChange={rest.set} />
        <FlymeChoice title={say("屏幕刷新率", "Refresh rate")} options={["60 Hz", "120 Hz"]} selectedIndex={0} disabled />
      </FlymeGroup>
      <FlymeSection label={say("单独打开面板", "The panel alone")} />
      <FlymeGroup>
        <FlymeAction title={say("选择息屏时间", "Choose a timeout")} summary={times()[rest()]} onPress={() => open.set(true)} />
      </FlymeGroup>
      <FlymeChoiceSheet
        show={open()}
        title={say("自动息屏", "Screen timeout")}
        options={times()}
        selected={rest()}
        onDismiss={() => open.set(false)}
        onSelect={rest.set}
      />
    </Page>
  );
}

export function SeekBarPage(props: Props) {
  const size = signal(100);
  const volume = signal(70);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("带重置", "With a reset")} />
      <FlymeGroup>
        <FlymeSeekBar
          title={say("图标大小", "Icon size")}
          value={size()}
          min={50}
          max={150}
          label={`${Math.round(size())}%`}
          onValueChange={size.set}
          onReset={() => size.set(100)}
        />
      </FlymeGroup>
      <FlymeSection label={say("媒体音量", "Media volume")} />
      <FlymeGroup>
        <FlymeSeekBar title={say("音量", "Volume")} value={volume()} max={100} label={`${Math.round(volume())}%`} onValueChange={volume.set} />
        <FlymeSeekBar title={say("不可用", "Not available")} value={40} max={100} label="40%" disabled onValueChange={() => {}} />
      </FlymeGroup>
    </Page>
  );
}

export function StepBarPage(props: Props) {
  const font = signal(1);
  const memory = signal(2);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("带重置", "With a reset")} />
      <FlymeGroup>
        <FlymeStepBar title={say("字体大小", "Font size")} selected={font()} stops={7} onReset={() => font.set(1)} onSelect={font.set} />
      </FlymeGroup>
      <FlymeSection label={say("带文字", "With labels")} />
      <FlymeGroup>
        <FlymeStepBar
          title={say("内存扩展", "Extra memory")}
          selected={memory()}
          stops={4}
          labels={[say("关闭", "Off"), "4 GB", "8 GB", "16 GB"]}
          onSelect={memory.set}
        />
      </FlymeGroup>
      <FlymeSection label={say("不可用", "Not available")} />
      <FlymeGroup>
        <FlymeStepBar
          title={say("显示大小", "Display size")}
          selected={1}
          stops={3}
          labels={[say("小", "Small"), say("标准", "Normal"), say("大", "Large")]}
          disabled
          onSelect={() => {}}
        />
      </FlymeGroup>
    </Page>
  );
}

const toggled = (set: ReadonlySet<number>, one: number) => {
  const next = new Set(set);
  if (!next.delete(one)) next.add(one);
  return next;
};

export function CheckPage(props: Props) {
  const days = () => [
    say("星期一", "Monday"),
    say("星期二", "Tuesday"),
    say("星期三", "Wednesday"),
    say("星期四", "Thursday"),
    say("星期五", "Friday"),
    say("星期六", "Saturday"),
    say("星期日", "Sunday"),
  ];
  const chosen = signal<ReadonlySet<number>>(new Set([0, 1, 2, 3, 4]));
  return (
    <Page one={props.one}>
      <FlymeSection label={say("重复", "Repeat")} />
      <FlymeGroup>
        <Each of={days()} key={(_, i) => i}>
          {(day, i) => (
            <FlymeAction
              title={day()}
              trailing={<FlymeCheck checked={chosen().has(i())} style={{ marginRight: 4 }} />}
              onPress={() => chosen.set(toggled(chosen(), i()))}
            />
          )}
        </Each>
      </FlymeGroup>
    </Page>
  );
}

export function RadioPage(props: Props) {
  const time = signal(1);
  const sound = signal(0);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("标记在前面", "The mark in front")} />
      <FlymeGroup>
        <FlymeRadioRow title={say("从不", "Never")} selected={time() === 0} onSelect={() => time.set(0)} />
        <FlymeRadioRow
          title={say("充电时", "While charging")}
          summary={say("拔掉电源后恢复", "Ends when you unplug the phone")}
          selected={time() === 1}
          onSelect={() => time.set(1)}
        />
        <FlymeRadioRow title={say("一直", "Always")} summary={say("更费电", "Uses more battery")} selected={time() === 2} onSelect={() => time.set(2)} />
      </FlymeGroup>
      <FlymeSection label={say("标记在行尾", "The mark at the end")} />
      <FlymeGroup>
        <Each of={[say("清晨", "Morning"), say("水滴", "Drops"), say("静音", "Silent")]} key={(_, i) => i}>
          {(name, i) => <FlymeAction title={name()} trailing={<FlymeRadio selected={i() === sound()} />} onPress={() => sound.set(i())} />}
        </Each>
      </FlymeGroup>
      <FlymeSection label={say("不可用", "Not available")} />
      <FlymeGroup>
        <FlymeRadioRow title={say("已选中", "Chosen")} selected disabled onSelect={() => {}} />
        <FlymeRadioRow title={say("未选中", "Not chosen")} selected={false} disabled onSelect={() => {}} />
      </FlymeGroup>
    </Page>
  );
}

export function BadgePage(props: Props) {
  const count = signal(5);
  const row = (title: () => string, badge: () => JSX.Element) => (
    <FlymeAction
      title={title()}
      onPress={() => {}}
      trailing={
        <View style={{ flexDirection: "row", alignItems: "center", gap: 8 }}>
          {badge()}
          <FlymeArrow />
        </View>
      }
    />
  );
  return (
    <Page one={props.one}>
      <FlymeSection label={say("放在行尾", "At the end of a row")} />
      <FlymeGroup>
        {row(() => say("系统更新", "System update"), () => <FlymeBadge />)}
        {row(() => say("短信", "Messages"), () => <FlymeBadge count={count()} />)}
        {row(() => say("邮件", "Mail"), () => <FlymeBadge count={128} />)}
        {row(() => say("主题", "Themes"), () => <FlymeBadge text={say("新", "New")} />)}
      </FlymeGroup>
      <FlymeSection label={say("放在图标上", "On an icon")} />
      <FlymeGroup>
        <View style={{ flexDirection: "row", justifyContent: "space-evenly", padding: 16 }}>
          <FlymeBadgeBox badge={<FlymeBadge />}>
            <Icon icon={Mail} size={32} />
          </FlymeBadgeBox>
          <FlymeBadgeBox badge={<FlymeBadge count={count()} />}>
            <Icon icon={Mail} size={32} />
          </FlymeBadgeBox>
          <FlymeBadgeBox badge={<FlymeBadge count={128} />}>
            <Icon icon={Mail} size={32} />
          </FlymeBadgeBox>
          <FlymeBadgeBox badge={<FlymeBadge count={0} />}>
            <Icon icon={Mail} size={32} />
          </FlymeBadgeBox>
        </View>
        <FlymeCommand title={say("再来一条", "One more")} onPress={() => count.update((n) => n + 1)} />
        <FlymeCommand
          title={say("全部看过", "All read")}
          summary={say("数字为 0 时不显示", "Zero shows no badge")}
          disabled={count() === 0}
          onPress={() => count.set(0)}
        />
      </FlymeGroup>
    </Page>
  );
}

export function RatingPage(props: Props) {
  const stars = signal(3);
  const middle = { alignItems: "center" as const, paddingVertical: 20 };
  return (
    <Page one={props.one}>
      <FlymeSection label={say("打分", "Give stars")} />
      <FlymeGroup>
        <View style={middle}>
          <FlymeRating testID="stars" rating={stars()} onChange={stars.set} />
        </View>
        <FlymeAction title={say("你的评分", "Your rating")} summary={`${stars()} / 5`} />
      </FlymeGroup>
      <FlymeSection label={say("只显示", "For reading only")} />
      <FlymeGroup>
        <FlymeAction title={say("天气", "Weather")} trailing={<FlymeRating rating={4.5} small />} />
        <FlymeAction title={say("日历", "Calendar")} trailing={<FlymeRating rating={5} small />} />
        <FlymeAction title={say("录音机", "Recorder")} trailing={<FlymeRating rating={0} small />} />
      </FlymeGroup>
      <FlymeSection label={say("不可用", "Not available")} />
      <FlymeGroup>
        <View style={middle}>
          <FlymeRating rating={4} disabled onChange={() => {}} />
        </View>
      </FlymeGroup>
    </Page>
  );
}

export function WeekdaysPage(props: Props) {
  const days = signal<ReadonlySet<number>>(new Set([0, 1, 2, 3, 4]));
  const sunday = signal(false);
  const inside = { marginHorizontal: 8, marginVertical: 16 };
  return (
    <Page one={props.one}>
      <FlymeSection label={say("闹钟重复", "Repeat the alarm")} />
      <FlymeGroup>
        <FlymeWeekdays chosen={days()} first={sunday() ? 6 : 0} style={inside} onChange={days.set} />
        <FlymeToggle title={say("从星期日开始", "Start with Sunday")} checked={sunday()} onCheckedChange={sunday.set} />
      </FlymeGroup>
      <FlymeSection label={say("不可用", "Not available")} />
      <FlymeGroup>
        <FlymeWeekdays chosen={new Set([5, 6])} disabled style={inside} onChange={() => {}} />
      </FlymeGroup>
    </Page>
  );
}

export function ChipsPage(props: Props) {
  const sort = signal(0);
  const topics = signal<ReadonlySet<number>>(new Set([1, 4]));
  const names = () => [
    say("音乐", "Music"),
    say("旅行", "Travel"),
    say("摄影", "Photography"),
    say("美食", "Food"),
    say("读书", "Books"),
    say("户外运动", "Outdoors"),
    say("电影", "Films"),
    say("科技", "Technology"),
  ];
  return (
    <Page one={props.one}>
      <FlymeSection label={say("选一个", "Choose one")} />
      <FlymeChips
        names={[say("全部", "All"), say("图片", "Pictures"), say("视频", "Videos"), say("文档", "Documents")]}
        selected={sort()}
        onSelect={sort.set}
      />
      <FlymeSection label={say("选多个", "Choose several")} />
      <FlymeChips names={names()} chosen={topics()} onChange={topics.set} />
      <FlymeSection label={say("不可用", "Not available")} />
      <FlymeChips names={names().slice(0, 3)} selected={1} disabled onSelect={() => {}} />
    </Page>
  );
}

export function SelectPage(props: Props) {
  const names = () => [
    say("旅行照片", "Travel photos"),
    say("会议记录", "Meeting notes"),
    say("合同", "Contract"),
    say("录音", "Recording"),
    say("歌单", "Playlist"),
  ];
  const files = signal<readonly number[]>([0, 1, 2, 3, 4]);
  const chosen = signal<ReadonlySet<number> | null>(null);
  const last = signal<string | undefined>(undefined);
  const now = () => chosen() ?? new Set<number>();
  const done = (what: string) => {
    last.set(`${what}: ${now().size}`);
    chosen.set(null);
  };
  const actions = () => [
    { text: say("分享", "Share"), icon: Share, disabled: now().size === 0, onPress: () => done(say("分享", "Share")) },
    { text: say("重命名", "Rename"), icon: Rename, disabled: now().size !== 1, onPress: () => done(say("重命名", "Rename")) },
    {
      text: say("删除", "Delete"),
      icon: Bin,
      disabled: now().size === 0,
      onPress: () => {
        const gone = now();
        files.set(files().filter((it) => !gone.has(it)));
        done(say("删除", "Delete"));
      },
    },
  ];
  const choosing = () => chosen() !== null;
  return (
    <Page
      one={props.one}
      titleBar={
        choosing() ? (
          <FlymeSelectBar
            title={say("选择文件", "Select files")}
            count={now().size}
            total={files().length}
            onCancel={() => chosen.set(null)}
            onSelectAll={(all) => chosen.set(new Set(all ? files() : []))}
          />
        ) : undefined
      }
      bottomBar={choosing() ? <FlymeSelectActions actions={actions()} /> : undefined}
    >
      <FlymeSection label={say("文件", "Files")} />
      <FlymeGroup>
        <Each of={files()}>
          {(file) => (
            <If when={choosing()} else={<FlymeAction title={names()[file()]!} />}>
              <FlymeAction
                title={names()[file()]!}
                trailing={<FlymeCheck checked={now().has(file())} style={{ marginRight: 4 }} />}
                onPress={() => chosen.set(toggled(now(), file()))}
              />
            </If>
          )}
        </Each>
      </FlymeGroup>
      <If when={!choosing()}>
        <FlymeGroup>
          <If
            when={files().length}
            else={<FlymeCommand title={say("恢复文件", "Bring the files back")} summary={last()} onPress={() => files.set([0, 1, 2, 3, 4])} />}
          >
            <FlymeCommand title={say("选择文件", "Select files")} summary={last()} onPress={() => chosen.set(new Set())} />
          </If>
        </FlymeGroup>
      </If>
    </Page>
  );
}

export function FoldPage(props: Props) {
  const phone = signal(true);
  const office = signal(false);
  const birthdays = signal(true);
  const holidays = signal(false);
  const meetings = signal(true);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("列表行", "Rows")} />
      <FlymeGroup>
        <FlymeFold
          title={say("本机日历", "Calendars on this phone")}
          summary={say("生日、节假日", "Birthdays, holidays")}
          open={phone()}
          onOpenChange={phone.set}
        >
          <FlymeToggle title={say("生日", "Birthdays")} checked={birthdays()} onCheckedChange={birthdays.set} />
          <FlymeToggle title={say("节假日", "Holidays")} checked={holidays()} onCheckedChange={holidays.set} />
        </FlymeFold>
        <FlymeFold title={say("工作日历", "Work calendars")} open={office()} onOpenChange={office.set}>
          <FlymeToggle title={say("会议", "Meetings")} checked={meetings()} onCheckedChange={meetings.set} />
        </FlymeFold>
      </FlymeGroup>
      <FlymeSection label={say("长文字", "A long text")} />
      <FlymeGroup>
        <FlymeFoldText
          lines={3}
          style={{ marginHorizontal: 16, marginVertical: 8 }}
          text={say(
            "周六上午九点在公园南门集合，沿着湖边走到观景台，大约三公里，路面平整，带小朋友也没有问题。中午在草地上野餐，请自己准备食物和水。如果下雨，活动改到下周六，前一天晚上会在群里通知。下午两点左右结束，之后可以自由活动。",
            "We meet at the south gate of the park at nine on Saturday morning and walk along the lake to the lookout. That is about three kilometers on even ground, so children can come along. At noon there is a picnic on the grass. Please bring your own food and water. If it rains, we move to the next Saturday.",
          )}
        />
      </FlymeGroup>
      <FlymeSection label={say("分成几行的文字", "A text of several lines")} />
      <FlymeGroup>
        <FlymeFoldText
          lines={3}
          style={{ marginHorizontal: 16, marginVertical: 8 }}
          text={say(
            "九点集合\n公园南门\n路线：沿着湖边走到观景台，大约三公里，再从东边的小路回来\n十二点野餐\n两点结束",
            "Meet at nine\nSouth gate\nRoute: along the lake to the lookout, about three kilometers, and back on the path in the east\nPicnic at noon\nEnd at two",
          )}
        />
      </FlymeGroup>
    </Page>
  );
}
