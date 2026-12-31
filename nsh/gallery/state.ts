import { colorScheme, locale, signal } from "nsh";
import { FlymeTexts } from "flymex";

/** Starts in the language of the system: Chinese, or English for every other one. */
export const chinese = signal(locale().toLowerCase().startsWith("zh"));

/** Null follows the system. */
export const dark = signal<boolean | null>(null);
export const isDark = () => dark() ?? colorScheme() === "dark";

/** The gallery speaks two languages. Both stand side by side where they are used. */
export const say = (zh: string, en: string) => (chinese() ? zh : en);

const English = FlymeTexts();

const Chinese = FlymeTexts({
  back: "返回",
  more: "更多选项",
  ok: "确定",
  cancel: "取消",
  reset: "重置",
  clear: "清除",
  search: "搜索",
  loading: "正在加载…",
  nothingFound: "没有找到",
  selected: (count) => `已选 ${count} 项`,
  moveUp: "上移",
  moveDown: "下移",
  hour: "时",
  minute: "分",
  customColor: "自定义",
  hue: "色相",
  saturation: "饱和度",
  brightness: "亮度",
  colorCode: "颜色代码",
  invalidColorCode: (example) => `请输入 6 位或 8 位代码，例如 ${example}`,
  close: "关闭",
  unread: "有新内容",
  pageOf: (page, count) => `第 ${page} 页，共 ${count} 页`,
  weekdays: ["一", "二", "三", "四", "五", "六", "日"],
  weekdayNames: ["星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日"],
  rating: "评分",
  stars: (some, all) => `${some} 颗星，共 ${all} 颗`,
  delete: "删除",
  selectAll: "全选",
  selectNone: "全不选",
  unfold: "更多",
  year: "年",
  month: "月",
  day: "日",
  dateNames: ["年", "月", "日"],
});

export const texts = () => (chinese() ? Chinese : English);
