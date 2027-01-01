# FlymeX for NSH

[简体中文](README.md) &emsp; **English**

Flyme-style components for [NSH](https://github.com/longbridge/nsh) apps. NSH apps are written in TSX and run on iOS, Android, macOS, Windows, Linux and the web.

The components, names, sizes, colors and motion are those of the [Kotlin library](../docs/README.en.md), in light and dark. How sliders, menus and windows behave, and their accessibility, comes from NSH's own `nsh/base`. This package only adds the look.

> [!NOTE]
> FlymeX is unofficial and not affiliated with Meizu. Flyme is a trademark of Meizu. The project is still in development and its API will change.

## Add it

You need **NSH 0.12** or later. The package is not in any registry, so add it by path. Put this repository next to your app, or make it a git submodule, and run this in the app's directory:

```shell
git clone https://github.com/EggFine/FlymeX ../FlymeX
nsh add --path ../FlymeX/nsh
```

`nsh.json` then has one more line:

```json
{
  "dependencies": { "flymex": { "path": "../FlymeX/nsh" } }
}
```

> [!IMPORTANT]
> `nsh add` with the address of the repository does not work. NSH looks for `nsh.json` only at the root of a git repository, and this package is in the `nsh` directory.

## Use it

All components go inside `FlymeTheme`.

```tsx
import { mount, signal } from "nsh";
import { Window } from "nsh/desktop";
import { FlymeAction, FlymeChoice, FlymeGroup, FlymeScaffold, FlymeSection, FlymeTheme, FlymeToggle, rememberFlymeToast } from "flymex";

function Settings() {
  const touch = signal(true);
  const speed = signal(1);
  const toast = rememberFlymeToast();
  return (
    <>
      <FlymeSection label="Feedback" />
      <FlymeGroup>
        <FlymeToggle title="Haptic feedback" checked={touch()} onCheckedChange={touch.set} />
        <FlymeAction title="Ringtone" summary="Default" onPress={() => toast("No other ringtones yet")} />
        <FlymeChoice title="Animation speed" options={["Slow", "Normal", "Fast"]} selectedIndex={speed()} onSelectedIndexChange={speed.set} />
      </FlymeGroup>
    </>
  );
}

mount(() => (
  <Window id="main" title="Settings">
    <FlymeTheme>
      <FlymeScaffold title="Settings">
        <Settings />
      </FlymeScaffold>
    </FlymeTheme>
  </Window>
));
```

- `FlymeTheme` follows the system. Pass `isDark` to fix it to light or dark.
- The words inside the components are English by default. Pass translations with `FlymeTexts`.
- In your own views, `useFlyme()` gives the current colors: `useFlyme().colors().accent`.

The [pages of the gallery](gallery/pages) show every component in full.

## Differences from the Kotlin library

The [main README](../docs/README.en.md) lists all components. Everything is here except `FlymeAppIcon` and `rememberFlymeTick`, which only exist on Android.

**In code**

| Kotlin | TSX |
| :-- | :-- |
| `onClick`, `back` | `onPress`, `onBack` |
| `enabled = false` | `disabled` |
| `description` | `label` |
| `rowModifier` | `rowStyle` |
| `Color(0x993C3C43)` | `"#3C3C4399"`, with the alpha at the end |
| `ImageVector` | `{ path: "M4 12h16", stroke: 2 }`, drawn in 24 × 24 |
| Enums such as `FlymeButtonLook.OUTLINE` | Strings, such as `"outline"` |
| `LocalFlymeColors.current` | `useFlyme().colors()` |

- The content of `FlymeScaffold` scrolls by itself. To lay it out yourself, pass a function. It receives the space to leave on each side.
- `FlymeBadge` takes `text` or `count`. Without either it is a red dot.
- `FlymeChips` takes `selected` and `onSelect` for one choice, `chosen` and `onChange` for several.
- `FlymePicker` brings its own title bar and search field.
- `FlymeIconShape` is the `clipPath` of a square view.

**In use**

- Mouse and keyboard work too. The focus has an outline, the arrow keys move sliders and wheels, Esc and the back gesture close panels, and Alt with the up and down keys moves a row in the order panel.
- Haptic feedback is only there on phones.

**Not the same yet**

- The bounce at the end of a list and the menu for selected text are the system's, not Flyme's.
- Shadows are drawn with NSH's shadows and only come close to the Kotlin library.
- A screen reader reads the lines of a menu but not the `title` of `FlymeMenu`, since NSH cannot name a menu yet.
- Toasts appear inside a `FlymeScaffold`, or inside a `FlymeToasts` you place yourself. None of them stays after the app is left.
- NSH can not clip to a path on macOS, Windows and Linux yet, so the icon shape needs a `borderRadius` there as well.
- In languages written from the right, the layout, arrows, sliders, switches and menus turn round, while the wheels, the number pad and the color bars stay as they are. This was checked with the gallery in English, not with Arabic or Hebrew. To give a part of the app a `direction` of its own, put the `FlymeTheme` inside that view.

## Gallery

It lists all components, one page each, and switches between light and dark and between two languages.

```shell
cd nsh/gallery
nsh run --target web        # or ios, android, macos, windows, linux
nsh package --target web    # a static site in .nsh/out/FlymeX
```

## Tests

```shell
cd nsh/gallery
nsh check                                            # types
nsh test                                             # behavior, and that every page opens
mkdir -p shots
nsh test --target gpui --headless pages.test.tsx     # pictures of every page in light and dark, in shots
cd ../..
node nsh/scripts/check-colors.mjs                    # the colors against FlymeTheme.kt of the Kotlin library
```

The GPUI backend that draws the pictures is a separate download, `nsh-gpui-linux-x86_64.tar.gz` on the NSH release page.

Tested with NSH 0.12.0 (7b4d3a7) on Linux: headless, with every page drawn by the GPUI desktop backend, and as a web build. The gallery has been opened on Linux, macOS, Windows and in the simulator of an iPhone, where only its first page was looked at. For Android it has only been packaged.

```
src/         the components
gallery/     the gallery and the tests
scripts/     the color check
```

## License

[Apache License 2.0](LICENSE), as FlymeX. No images, texts or sounds from Flyme firmware are used.
