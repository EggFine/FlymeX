# FlymeX 的 NSH 版

**简体中文** &emsp; [English](README.en.md)

给 [NSH](https://github.com/longbridge/nsh) 应用用的 Flyme 风格组件。NSH 应用用 TSX 编写，可以在 iOS、Android、macOS、Windows、Linux 和网页上运行。

组件、名称、尺寸、颜色和动画参数与 [Kotlin 版](../README.md)相同，有浅色和深色两套外观。滑块、菜单、窗口的操作和无障碍来自 NSH 自带的 `nsh/base`，这里只写外观。

> [!NOTE]
> FlymeX 是非官方项目，与魅族没有关联。Flyme 是魅族的商标。项目还在开发，接口会变。

## 接入

需要 **NSH 0.12** 以上。没有发布到任何包仓库，用路径接入：把本仓库放在应用旁边，也可以作为 git 子模块，然后在应用的目录里运行

```shell
git clone https://github.com/EggFine/FlymeX ../FlymeX
nsh add --path ../FlymeX/nsh
```

`nsh.json` 里会多出一行：

```json
{
  "dependencies": { "flymex": { "path": "../FlymeX/nsh" } }
}
```

> [!IMPORTANT]
> 不能直接用 `nsh add` 加仓库的网址。NSH 只在 git 仓库的根目录找 `nsh.json`，而这个包在 `nsh` 目录里。

## 用法

所有组件都要放在 `FlymeTheme` 里。

```tsx
import { mount, signal } from "nsh";
import { Window } from "nsh/desktop";
import { FlymeAction, FlymeChoice, FlymeGroup, FlymeScaffold, FlymeSection, FlymeTexts, FlymeTheme, FlymeToggle, rememberFlymeToast } from "flymex";

const texts = FlymeTexts({ back: "返回", ok: "确定", cancel: "取消" });

function Settings() {
  const touch = signal(true);
  const speed = signal(1);
  const toast = rememberFlymeToast();
  return (
    <>
      <FlymeSection label="反馈" />
      <FlymeGroup>
        <FlymeToggle title="触感反馈" checked={touch()} onCheckedChange={touch.set} />
        <FlymeAction title="铃声" summary="默认" onPress={() => toast("还没有别的铃声")} />
        <FlymeChoice title="动画速度" options={["慢", "标准", "快"]} selectedIndex={speed()} onSelectedIndexChange={speed.set} />
      </FlymeGroup>
    </>
  );
}

mount(() => (
  <Window id="main" title="设置">
    <FlymeTheme texts={texts}>
      <FlymeScaffold title="设置">
        <Settings />
      </FlymeScaffold>
    </FlymeTheme>
  </Window>
));
```

- `FlymeTheme` 默认跟随系统，传入 `isDark` 可以固定用浅色或深色。
- 组件自带的文字默认是英文，翻译放进 `FlymeTexts`。
- 自己的界面用 `useFlyme()` 取当前的颜色：`useFlyme().colors().accent`。

每个组件的完整写法见[示例应用的页面](gallery/pages)。

## 和 Kotlin 版的不同

全部组件见[根目录的说明](../README.md#组件)。除了只有 Android 有的 `FlymeAppIcon` 和 `rememberFlymeTick`，其他都有。

**写法**

| Kotlin | TSX |
| :-- | :-- |
| `onClick`、`back` | `onPress`、`onBack` |
| `enabled = false` | `disabled` |
| `description` | `label` |
| `rowModifier` | `rowStyle` |
| `Color(0x993C3C43)` | `"#3C3C4399"`，透明度在最后 |
| `ImageVector` | `{ path: "M4 12h16", stroke: 2 }`，画在 24 × 24 里 |
| `FlymeButtonLook.OUTLINE` 等枚举 | 字符串，例如 `"outline"` |
| `LocalFlymeColors.current` | `useFlyme().colors()` |

- `FlymeScaffold` 的内容自己会滚动。想自己安排时，把内容写成函数，它会收到四周要留的距离。
- `FlymeBadge` 用 `text` 或 `count`，都不写就是红点。
- `FlymeChips` 选一个时用 `selected` 和 `onSelect`，选多个时用 `chosen` 和 `onChange`。
- `FlymePicker` 自带标题栏和搜索框。
- `FlymeIconShape` 是正方形视图的 `clipPath`。

**操作**

- 鼠标和键盘都能用。焦点有描边，方向键调整滑块和拨轮，Esc 和返回手势关闭面板，排序面板里用 Alt 加上下方向键移动一行。
- 触感只在手机上有。

**还有差别的地方**

- 滚动到头的回弹和选择文字的菜单用系统的，不是 Flyme 的样式。
- 阴影用 NSH 的阴影画成，和 Kotlin 版只是接近。
- 屏幕阅读器打开菜单时只读出各行，不读 `FlymeMenu` 的 `title`，NSH 还不能给菜单命名。
- 提示条只显示在 `FlymeScaffold` 里，或者自己放的 `FlymeToasts` 里。没有离开应用后仍然显示的提示条。
- NSH 在 macOS、Windows 和 Linux 上还不能按路径裁剪，图标形状在那里要另加 `borderRadius`。
- 在从右到左的语言里，排列、箭头、滑块、开关和菜单会翻转，拨轮、数字键盘和颜色条保持不变。只用英文的示例应用检查过，没有用阿拉伯文或希伯来文检查。要给一部分界面单独设 `direction` 时，把 `FlymeTheme` 放在那个视图里面。

## 示例应用

列出全部组件，每个组件一页，可以切换深色模式和语言。

```shell
cd nsh/gallery
nsh run --target web        # 也可以是 ios、android、macos、windows、linux
nsh package --target web    # 静态网页，放在 .nsh/out/FlymeX
```

## 测试

```shell
cd nsh/gallery
nsh check                                            # 类型
nsh test                                             # 操作，和每一页能否打开
mkdir -p shots
nsh test --target gpui --headless pages.test.tsx     # 把每一页的浅色和深色画到 shots
cd ../..
node nsh/scripts/check-colors.mjs                    # 颜色和 Kotlin 版的 FlymeTheme.kt 是否相同
```

画图用的 GPUI 后端要另外下载，是 NSH 发布页里的 `nsh-gpui-linux-x86_64.tar.gz`。

用 NSH 0.12.0（7b4d3a7）在 Linux 上测试过：无界面运行，用 GPUI 桌面后端画出每一页，以及网页构建。示例应用在 Linux、macOS、Windows 和 iPhone 模拟器里打开看过首页，在 Android 上只打过包。

```
src/         组件
gallery/     示例应用和测试
scripts/     颜色检查
```

## 许可证

[Apache License 2.0](LICENSE)，与 FlymeX 相同。没有使用 Flyme 固件里的图片、文字和声音。
