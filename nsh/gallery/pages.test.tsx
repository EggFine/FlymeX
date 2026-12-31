import { open, test } from "nsh/test";
import { Kinds } from "./components";

// Every page and everything that opens on one. A target that draws also takes their pictures, to be looked at:
// mkdir -p shots && nsh test --target gpui --headless pages.test.tsx
type App = Awaited<ReturnType<typeof open>>;

/** Headless there is nothing to take a picture of. */
async function draw(app: App, name: string) {
  try {
    await app.screenshot(`shots/${name}.png`);
  } catch (error) {
    if (!`${error}`.includes("needs a real platform")) throw error;
  }
}

/** What opens on a page after some presses. */
const Opened: Record<string, (app: App) => Promise<void>> = {
  menu: async (app) => {
    await app.press("text:FlymeScaffold, FlymeMenu");
    await app.wait(600);
    await app.press("label:更多选项");
  },
  toast: async (app) => {
    await app.press("text:rememberFlymeToast");
    await app.wait(600);
    await app.press("text:完成");
  },
  choice: async (app) => {
    await app.press("text:语言");
  },
};

const page = (api: string, press: string) => async (app: App) => {
  await app.press(`text:${api}`);
  await app.wait(600);
  await app.press(`text:${press}`);
};
Opened.sheet = page("FlymeSheet, FlymeDialogText, FlymePanelButton, FlymeFootAction", "两个按钮");
Opened.input = page("FlymePanelInput", "手机名称");
Opened.actions = page("FlymeActionSheet", "壁纸");
Opened.order = page("FlymeOrderSheet", "快捷开关顺序");
Opened.time = page("FlymeTimeSheet", "时间");
Opened.date = page("FlymeDateSheet", "生日");
Opened.loading = page("FlymeLoadingSheet", "同步");
Opened.picker = page("FlymePickerWindow, FlymePicker, FlymePickerBar, FlymeSearchField", "选多个");
Opened.window = page("FlymeWindow, FlymeScrim", "在中间打开");
Opened.tip = page("FlymeTip", "指着图标");
Opened.color = page("FlymeColorItem, FlymeColorWindow, FlymeColorBar", "直接打开色轮");
Opened.select = page("FlymeSelectBar, FlymeSelectActions", "选择文件");

const all = Kinds.flatMap((kind) => kind.components);
for (const colorScheme of ["light", "dark"] as const) {
  test(`list ${colorScheme}`, async () => {
    const app = await open("./App.tsx", { colorScheme, locale: "zh-CN", clock: {} });
    await app.wait(300);
    await draw(app, `00-list-${colorScheme}`);
  });
  all.forEach((one, i) => {
    test(`${one.api} ${colorScheme}`, async () => {
      const app = await open("./App.tsx", { colorScheme, locale: "zh-CN", clock: {} });
      await app.press(`text:${one.api}`);
      await app.wait(900);
      await draw(app, `${`${i + 1}`.padStart(2, "0")}-${one.api.split(",")[0]}-${colorScheme}`);
    });
  });
  for (const [name, show] of Object.entries(Opened)) {
    test(`open ${name} ${colorScheme}`, async () => {
      const app = await open("./App.tsx", { colorScheme, locale: "zh-CN", clock: {} });
      await show(app);
      await app.wait(800);
      await draw(app, `open-${name}-${colorScheme}`);
    });
  }
}
