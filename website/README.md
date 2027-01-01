# FlymeX 官网

静态网站，用 [Bun](https://bun.sh)、React 和 TanStack Start 制作，界面按 FlymeX 组件库的尺寸、颜色和动画重新写成网页。有简体中文和 English，中文在根目录，英文在 `/en`。

```shell
bun install
bun run dev          # http://localhost:3000
bun run build        # 静态文件输出到 dist/client
bun run preview      # 按 Cloudflare 的规则打开构建好的网站
bun run typecheck
bun run test
```

`dev` 和 `build` 会从 GitHub Releases 下载网页版示例应用，放到 `/demo`，网站上的手机里运行的就是它。要用自己编译的版本：

```shell
../gradlew -p .. :example:shared:composeCompatibilityBrowserDistribution
FLYMEX_GALLERY=../example/shared/build/dist/composeWebCompatibility/productionExecutable bun run dev
```

## 部署到 Cloudflare

配置在 `wrangler.jsonc`，只有静态文件，不需要数据库、密钥和环境变量。在 Cloudflare 后台打开 Workers & Pages，选择从 Git 仓库创建 Worker，然后填写：

| 设置 | 值 |
| :-- | :-- |
| 名称 | `flymex-website`，与 `wrangler.jsonc` 里的 `name` 一致 |
| Git branch | `main` |
| Root directory | `website` |
| Build command | `bun run build` |
| Deploy command | `npx wrangler deploy` |
| Build watch paths | 不用改。网站的内容取自整个仓库，每次更新 `main` 都重新构建 |

域名写的是 `flymex.eggfine.com`，部署时会自动创建这条域名记录。换域名要改三处：`src/address.ts`、`wrangler.jsonc`、`public/robots.txt`，漏改时 `bun run test` 不会通过。

放到别的主机也可以：`dist/client` 是全部文件，要放在域名根目录。主机要让 `/setup` 返回 `setup.html`，没有对应页面的地址返回最近一层的 `404.html`。

## 发布新版本之后

运行 `bun run sync:release`，提交 `src/data/release.json`。下载页的文件、大小和 SHA-256 都来自这里，`/demo` 也换成新版本。

发布了新的文件种类时，在 `src/files.ts` 里写明它是什么，漏写时测试不会通过。

## 内容从哪里来

`bun run data` 在每次构建前运行，直接读组件库的源码，所以这些内容不用在网站里改：

| 内容 | 来源 |
| :-- | :-- |
| 颜色 | `flymex/` 里的 `FlymeTheme.kt` |
| 组件列表、说明和示例代码的位置 | `example/shared/` 里的 `Components.kt` |
| 接入方法里的代码 | 仓库根目录、`gpui/` 和 `nsh/` 的说明，中英文各一份 |
| 版本号 | `flymex/build.gradle.kts`、`gradle/libs.versions.toml` |
| 首页的组件图 | `docs/images/` |

首页「尺寸照 Flyme 12.7」里的数字写在 `src/routes/index.tsx` 和 `src/parts/drawing.tsx`，测试会和组件库的源码核对。

## 代码在哪里

- `src/flyme/`：网页版的 Flyme 控件。图标用和 `FlymeBasics.kt` 相同的规则画出来，弹簧由 `scripts/curves.ts` 换算成 CSS 曲线。
- `src/parts/`：标题栏、底部导航、手机、壁纸和尺寸图。
- `src/routes/`：首页、组件、接入、下载。
- `src/styles.css`：全部样式。

网站自己的文案中英文写在一起，改一种时要一起改另一种。

许可证与 FlymeX 相同，[Apache License 2.0](../LICENSE)。
