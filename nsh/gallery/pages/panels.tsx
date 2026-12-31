import { signal, View } from "nsh";
import {
  FlymeAction,
  FlymeActionSheet,
  FlymeDate,
  FlymeDateSheet,
  FlymeDialogText,
  FlymeGroup,
  FlymeLoadingSheet,
  FlymeOrderSheet,
  FlymePanelButton,
  FlymePanelInput,
  FlymeSection,
  FlymeSheet,
  FlymeTimeSheet,
} from "flymex";
import { type Component, Note, Page } from "../page";
import { chinese, say } from "../state";

type Props = { one: Component };

function Answers(props: { text: string; destructive?: boolean; disabled?: boolean; onCancel: () => void; onConfirm: () => void }) {
  return (
    <View style={{ flexDirection: "row", gap: 12, paddingHorizontal: 24, paddingTop: 38 }}>
      <FlymePanelButton text={say("取消", "Cancel")} onPress={() => props.onCancel()} style={{ flex: 1 }} />
      <FlymePanelButton
        primary
        text={props.text}
        destructive={props.destructive}
        disabled={props.disabled}
        onPress={() => props.onConfirm()}
        style={{ flex: 1 }}
      />
    </View>
  );
}

export function SheetPage(props: Props) {
  const confirm = signal(false);
  const notice = signal(false);
  const answer = signal<boolean | null>(null);
  const settle = (deleted: boolean) => {
    answer.set(deleted);
    confirm.set(false);
  };
  return (
    <Page one={props.one}>
      <FlymeSection label={say("面板", "Panels")} />
      <FlymeGroup>
        <FlymeAction
          title={say("两个按钮", "Two buttons")}
          summary={
            answer() === null ? say("删除前再问一次", "Asks before deleting") : answer() ? say("选了删除", "Deleted") : say("选了取消", "Cancelled")
          }
          onPress={() => confirm.set(true)}
        />
        <FlymeAction title={say("一个按钮", "One button")} summary={say("只需要知道的事", "Something to know")} onPress={() => notice.set(true)} />
      </FlymeGroup>
      <FlymeSheet show={confirm()} title={say("删除这个主题？", "Delete this theme?")} onDismiss={() => confirm.set(false)}>
        <FlymeDialogText
          text={say("删除后可以重新下载，已应用的设置不受影响。", "You can download it again later. Settings in use stay as they are.")}
          style={{ marginHorizontal: 24 }}
        />
        <Answers destructive text={say("删除", "Delete")} onCancel={() => settle(false)} onConfirm={() => settle(true)} />
      </FlymeSheet>
      <FlymeSheet show={notice()} title={say("更新完成", "Update finished")} gap={22} onDismiss={() => notice.set(false)}>
        <FlymeDialogText text={say("重启手机后生效。", "It takes effect after a restart.")} style={{ marginHorizontal: 24 }} />
        <FlymePanelButton primary text={say("知道了", "Got it")} style={{ marginHorizontal: 24, marginTop: 38 }} onPress={() => notice.set(false)} />
      </FlymeSheet>
    </Page>
  );
}

export function InputPage(props: Props) {
  const name = signal<string | null>(null);
  const open = signal(false);
  const shown = () => name() ?? say("我的手机", "My phone");
  return (
    <Page one={props.one}>
      <FlymeSection label={say("输入", "Input")} />
      <FlymeGroup>
        <FlymeAction title={say("手机名称", "Phone name")} summary={shown()} onPress={() => open.set(true)} />
      </FlymeGroup>
      <FlymeSheet show={open()} title={say("手机名称", "Phone name")} gap={38} onDismiss={() => open.set(false)}>
        <NameInput
          start={shown()}
          onCancel={() => open.set(false)}
          onConfirm={(text) => {
            name.set(text);
            open.set(false);
          }}
        />
      </FlymeSheet>
    </Page>
  );
}

/** Lives as long as the panel, so it starts with the name each time. */
function NameInput(props: { start: string; onCancel: () => void; onConfirm: (text: string) => void }) {
  const text = signal(props.start);
  const empty = () => text().trim() === "";
  return (
    <View>
      <FlymePanelInput
        value={text()}
        onValueChange={text.set}
        placeholder={say("名称", "Name")}
        error={empty() ? say("名称不能为空", "Enter a name") : undefined}
        style={{ marginHorizontal: 24 }}
      />
      <Answers text={say("确定", "OK")} disabled={empty()} onCancel={() => props.onCancel()} onConfirm={() => props.onConfirm(text())} />
    </View>
  );
}

export function ActionsPage(props: Props) {
  const open = signal(false);
  const last = signal<string | null>(null);
  const names = () => [
    say("设为桌面", "Use on the home screen"),
    say("设为锁屏", "Use on the lock screen"),
    say("分享", "Share"),
    say("删除", "Delete"),
  ];
  return (
    <Page one={props.one}>
      <FlymeSection label={say("操作", "Actions")} />
      <FlymeGroup>
        <FlymeAction title={say("壁纸", "Wallpaper")} summary={last() ?? say("还没有选过", "Nothing chosen yet")} onPress={() => open.set(true)} />
      </FlymeGroup>
      <FlymeActionSheet
        show={open()}
        title={say("壁纸", "Wallpaper")}
        actions={names().map((text, i) => ({ text, destructive: i === 3, onPress: () => last.set(text) }))}
        onDismiss={() => open.set(false)}
      />
    </Page>
  );
}

export function OrderPage(props: Props) {
  const open = signal(false);
  const order = signal<readonly string[]>(["wifi", "bluetooth", "torch", "flight"]);
  const name = (key: string) =>
    ({
      wifi: "Wi-Fi",
      bluetooth: say("蓝牙", "Bluetooth"),
      torch: say("手电筒", "Flashlight"),
      flight: say("飞行模式", "Airplane mode"),
    })[key] ?? key;
  return (
    <Page one={props.one}>
      <FlymeSection label={say("顺序", "Order")} />
      <FlymeGroup>
        <FlymeAction
          title={say("快捷开关顺序", "Order of the switches")}
          summary={order().map(name).join(say("、", ", "))}
          onPress={() => open.set(true)}
        />
      </FlymeGroup>
      <FlymeOrderSheet
        show={open()}
        title={say("快捷开关顺序", "Order of the switches")}
        keys={order()}
        label={name}
        onDismiss={() => open.set(false)}
        onConfirm={(keys) => {
          order.set(keys);
          open.set(false);
        }}
      />
    </Page>
  );
}

const two = (value: number) => `${value}`.padStart(2, "0");

export function TimePage(props: Props) {
  const open = signal(false);
  const time = signal<readonly [number, number]>([7, 30]);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("闹钟", "Alarm")} />
      <FlymeGroup>
        <FlymeAction title={say("时间", "Time")} summary={time().map(two).join(":")} onPress={() => open.set(true)} />
      </FlymeGroup>
      <FlymeTimeSheet
        show={open()}
        title={say("闹钟", "Alarm")}
        hour={time()[0]}
        minute={time()[1]}
        onDismiss={() => open.set(false)}
        onConfirm={(hour, minute) => {
          time.set([hour, minute]);
          open.set(false);
        }}
      />
    </Page>
  );
}

const Months = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];

export function DatePage(props: Props) {
  const birthday = signal(FlymeDate(1996, 2, 29));
  const pickup = signal(FlymeDate(2026, 3, 11));
  const asks = signal(0);
  const write = ({ year, month, day }: FlymeDate) => (chinese() ? `${year}年${month}月${day}日` : `${Months[month - 1]} ${day}, ${year}`);
  return (
    <Page one={props.one}>
      <FlymeSection label={say("日期在标题里", "With the date in the title")} />
      <FlymeGroup>
        <FlymeAction title={say("生日", "Birthday")} summary={write(birthday())} onPress={() => asks.set(1)} />
      </FlymeGroup>
      <FlymeSection label={say("限定范围", "Within limits")} />
      <FlymeGroup>
        <FlymeAction title={say("取件日期", "Pickup date")} summary={write(pickup())} onPress={() => asks.set(2)} />
      </FlymeGroup>
      <Note text={say("可选 2026年3月10日 到 2027年2月20日。", "From Mar 10, 2026 to Feb 20, 2027.")} />
      <FlymeDateSheet
        show={asks() === 1}
        title={say("生日", "Birthday")}
        date={birthday()}
        shown={write}
        onDismiss={() => asks.set(0)}
        onConfirm={(date) => {
          birthday.set(date);
          asks.set(0);
        }}
      />
      <FlymeDateSheet
        show={asks() === 2}
        title={say("取件日期", "Pickup date")}
        date={pickup()}
        min={FlymeDate(2026, 3, 10)}
        max={FlymeDate(2027, 2, 20)}
        onDismiss={() => asks.set(0)}
        onConfirm={(date) => {
          pickup.set(date);
          asks.set(0);
        }}
      />
    </Page>
  );
}

export function LoadingSheetPage(props: Props) {
  const busy = signal(false);
  // Keeps its words while it goes
  const words = signal("");
  const start = (text: string) => {
    words.set(text);
    busy.set(true);
    setTimeout(() => busy.set(false), 3000);
  };
  return (
    <Page one={props.one}>
      <FlymeSection label={say("三秒后自动关闭", "Closes after three seconds")} />
      <FlymeGroup>
        <FlymeAction title={say("同步", "Sync")} onPress={() => start(say("正在同步…", "Syncing…"))} />
        <FlymeAction title={say("不带文字", "Without words")} onPress={() => start("")} />
      </FlymeGroup>
      <FlymeLoadingSheet show={busy()} text={words()} onDismiss={() => busy.set(false)} />
    </Page>
  );
}
