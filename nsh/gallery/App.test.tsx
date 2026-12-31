import { expect, open, test } from "nsh/test";

type App = Awaited<ReturnType<typeof open>>;

/** Opens the gallery in English, on the page of a component. */
async function at(api: string, options: { locale?: string; platform?: "ios" | "macos" } = {}) {
  const app = await open("./App.tsx", { locale: "en", colorScheme: "light", clock: {}, ...options });
  await app.press(`text:${api}`);
  await app.wait(600);
  return app;
}

type Node = NonNullable<ReturnType<App["accessibility"]>>;

function find(app: App, name: string): Node | undefined {
  const search = (node: Node | null): Node | undefined => {
    if (!node || (node.name.startsWith(name) && node.role)) return node ?? undefined;
    for (const child of node.children) {
      const hit = search(child);
      if (hit) return hit;
    }
  };
  return search(app.accessibility());
}

test("a toggle flips", async () => {
  const app = await at("FlymeToggle");
  expect(find(app, "Bluetooth")?.checked).toBe("false");
  await app.press("text:Bluetooth");
  await app.wait(400);
  expect(find(app, "Bluetooth")?.checked).toBe("true");
});

test("a disabled toggle stays as it is", async () => {
  const app = await at("FlymeToggle");
  expect(find(app, "Power saving")?.checked).toBe("false");
  expect(app.enabled("text:Power saving")).toBe(false);
  await app.press("text:Power saving").catch(() => {});
  await app.wait(400);
  expect(find(app, "Power saving")?.checked).toBe("false");
});

test("a slider reports its value to the arrow keys", async () => {
  const app = await at("FlymeSeekBar", { platform: "macos" });
  expect(app.shows("text:70%")).toBe(true);
  // The keys go to whichever slider has the focus: Tab until the volume moves.
  for (let i = 0; i < 12 && app.shows("text:70%"); i++) {
    await app.keyboard.press("tab");
    await app.keyboard.press("right");
    await app.wait(50);
  }
  expect(find(app, "Volume, ")?.value).toBe("71");
  expect(app.shows("text:71%")).toBe(true);
  await app.keyboard.press("left");
  await app.wait(50);
  expect(app.shows("text:70%")).toBe(true);
});

test("a slider follows the finger", async () => {
  const app = await at("FlymeSeekBar");
  await app.drag("label:Volume, 70%", { x: -60, y: 0 });
  await app.wait(300);
  const value = Number(find(app, "Volume, ")?.value);
  expect(value).toBeLessThan(70);
  expect(app.shows(`text:${Math.round(value)}%`)).toBe(true);
});

test("a sheet closes by its scrim", async () => {
  const app = await at("FlymeSheet, FlymeDialogText, FlymePanelButton, FlymeFootAction");
  await app.press("text:Two buttons");
  await app.wait(600);
  expect(app.shows("text:Delete this theme?")).toBe(true);
  await app.press("id:flyme-scrim");
  await app.wait(600);
  expect(app.shows("text:Delete this theme?")).toBe(false);
  expect(app.shows("text:Asks before deleting")).toBe(true);
});

test("a sheet closes by back, and the page stays", async () => {
  const app = await at("FlymeSheet, FlymeDialogText, FlymePanelButton, FlymeFootAction");
  await app.press("text:Two buttons");
  await app.wait(600);
  await app.back();
  await app.wait(600);
  expect(app.shows("text:Delete this theme?")).toBe(false);
  expect(app.shows("text:Two buttons")).toBe(true);
});

test("a sheet closes by Escape", async () => {
  const app = await at("FlymeSheet, FlymeDialogText, FlymePanelButton, FlymeFootAction");
  await app.press("text:Two buttons");
  await app.wait(600);
  await app.keyboard.press("escape");
  await app.wait(600);
  expect(app.shows("text:Delete this theme?")).toBe(false);
});

test("a picker filters, and hands over what was chosen", async () => {
  const app = await at("FlymePickerWindow, FlymePicker, FlymePickerBar, FlymeSearchField");
  await app.press("text:Choose one");
  await app.wait(600);
  expect(app.shows("text:Beijing")).toBe(true);
  await app.type("id:flyme-search", "shan");
  await app.wait(300);
  expect(app.shows("text:Shanghai")).toBe(true);
  expect(app.shows("text:Beijing")).toBe(false);
  await app.clear("id:flyme-search");
  await app.type("id:flyme-search", "zzz");
  await app.wait(300);
  expect(app.shows("text:Nothing found")).toBe(true);
  await app.clear("id:flyme-search");
  await app.type("id:flyme-search", "shan");
  await app.wait(300);
  await app.press("text:Shanghai");
  await app.press("text:OK");
  await app.wait(600);
  expect(app.shows("text:Choose several")).toBe(true);
  expect(app.shows("text:Shanghai")).toBe(true);
});

test("the words come from FlymeTexts", async () => {
  const english = await at("FlymeSeekBar");
  expect(english.shows("text:Reset")).toBe(true);
  expect(english.shows("label:Back")).toBe(true);
  const chinese = await at("FlymeSeekBar", { locale: "zh-CN" });
  expect(chinese.shows("text:重置")).toBe(true);
  expect(chinese.shows("label:返回")).toBe(true);
  expect(chinese.shows("text:Reset")).toBe(false);
});

test("the theme follows the system until it is set", async () => {
  const app = await open("./App.tsx", { locale: "en", colorScheme: "dark", clock: {} });
  expect(find(app, "Dark mode")?.checked).toBe("true");
  await app.press("text:Dark mode");
  await app.wait(400);
  expect(find(app, "Dark mode")?.checked).toBe("false");
});

test("a choice row changes the language", async () => {
  const app = await open("./App.tsx", { locale: "en", clock: {} });
  await app.press("text:Language");
  await app.wait(600);
  await app.press("text:简体中文");
  await app.wait(600);
  expect(app.shows("text:深色模式")).toBe(true);
});

test("a wheel turns by the keys and by a press on a row, and the panel hands over the time", async () => {
  const app = await at("FlymeTimeSheet", { platform: "macos" });
  expect(app.shows("text:07:30")).toBe(true);
  await app.press("text:Time");
  await app.wait(600);
  await app.press("text:08");
  await app.wait(800);
  expect(find(app, "h")?.value).toBe("8");
  await app.keyboard.press("tab");
  for (let i = 0; i < 8 && find(app, "h")?.value === "8"; i++) {
    await app.keyboard.press("down");
    await app.wait(800);
    if (find(app, "h")?.value === "8") await app.keyboard.press("tab");
  }
  expect(find(app, "h")?.value).toBe("9");
  await app.press("text:OK");
  await app.wait(600);
  expect(app.texts().some((it) => it.startsWith("09:"))).toBe(true);
});

test("the days follow the month", async () => {
  const app = await at("FlymeDateSheet");
  await app.press("text:Birthday");
  await app.wait(600);
  // From a leap year to the one after it: February 29 becomes the 28th.
  await app.press("text:1997");
  await app.wait(1000);
  expect(app.shows("text:OK")).toBe(true);
  await app.press("text:OK");
  await app.wait(600);
  expect(app.shows("text:Feb 28, 1997")).toBe(true);
});

test("a row is dragged to another place", async () => {
  const app = await at("FlymeOrderSheet");
  const before = app.texts().find((it) => it.startsWith("Wi-Fi, "));
  expect(before).toBe("Wi-Fi, Bluetooth, Flashlight, Airplane mode");
  await app.press(`text:${before}`);
  await app.wait(600);
  await app.drag("id:flyme-handle-wifi", { x: 0, y: 62 });
  await app.wait(600);
  await app.press("text:OK");
  await app.wait(600);
  expect(app.shows("text:Bluetooth, Wi-Fi, Flashlight, Airplane mode")).toBe(true);
});

test("a toast comes and goes by itself", async () => {
  const app = await at("rememberFlymeToast");
  await app.press("text:Done");
  await app.wait(400);
  expect(app.shows("id:flyme-toast")).toBe(true);
  await app.wait(5000);
  expect(app.shows("id:flyme-toast")).toBe(false);
});

test("an empty name can not be confirmed", async () => {
  const app = await at("FlymePanelInput");
  await app.press("text:Phone name");
  await app.wait(600);
  await app.clear("My phone");
  await app.wait(100);
  expect(app.shows("text:Enter a name")).toBe(true);
  expect(app.enabled("text:OK")).toBe(false);
});
