import { keyboardFrame, safeAreaInsets } from "nsh";

const safe = safeAreaInsets();

/** What the system bars take from each side. */
export const insets = safe;

/** What the navigation bar or the keyboard takes from the foot of the screen, whichever is higher. */
export const footInset = () => Math.max(keyboardFrame().height, safe().bottom);
