import { platform } from "nsh";
import { Haptics } from "nsh/mobile";

const phone = platform.os === "ios" || platform.os === "android";

/** What a finger feels as a value snaps to the next one. A computer has nothing to feel. */
export const tick = () => {
  if (phone) Haptics.selection();
};

/** Heavier, for something that is on or taken up from now on. */
export const thud = () => {
  if (phone) Haptics.impact("light");
};
