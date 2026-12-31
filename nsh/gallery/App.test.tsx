import { open, test } from "nsh/test";

test("look", async () => {
  const app = await open("./App.tsx", { colorScheme: "light" });
  await app.wait(300);
  await app.screenshot("shots/try.png");
  await app.press("label:More options");
  await app.wait(700);
  await app.screenshot("shots/try-menu.png");
  await app.back();
  await app.wait(400);
  await app.press("Choice");
  await app.wait(700);
  await app.screenshot("shots/try-choice.png");
});
