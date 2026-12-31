// Compares the colours of src/theme.tsx with those of the Kotlin library: bun nsh/scripts/check-colors.ts
import { readFileSync } from "node:fs";
import { join } from "node:path";

const root = join(import.meta.dir, "..", "..");
const kotlin = readFileSync(join(root, "flymex/src/commonMain/kotlin/com/eggfine/flymex/FlymeTheme.kt"), "utf8");
const script = readFileSync(join(root, "nsh/src/theme.tsx"), "utf8");
const Named: Record<string, string> = { White: "#FFFFFF", Black: "#000000", Red: "#FF0000" };

type Table = Record<string, string>;

/** What stands between the bracket at `from` and the one that closes it. */
function inside(text: string, from: number, open: string, close: string) {
  let depth = 0;
  for (let i = from; i < text.length; i++) {
    if (text[i] === open) depth++;
    if (text[i] === close && --depth === 0) return text.slice(from + 1, i);
  }
  throw new Error(`no ${close} after ${from}`);
}

function fromKotlin(group: string, mode: string): Table {
  const start = `val ${mode} = ${group}(`;
  const at = kotlin.indexOf(start);
  if (at < 0) throw new Error(`FlymeTheme.kt has no "${start}"`);
  const body = inside(kotlin, at + start.length - 1, "(", ")");
  const table: Table = {};
  for (const [, name, hex, named] of body.matchAll(/(\w+) = Color(?:\(0x([0-9A-Fa-f]{8})\)|\.(\w+))/g)) {
    const color = hex ? `#${hex.slice(2)}${hex.slice(0, 2).toUpperCase() === "FF" ? "" : hex.slice(0, 2)}` : Named[named!];
    if (!color) throw new Error(`Color.${named} is not known here`);
    table[name!] = color.toUpperCase();
  }
  return table;
}

function fromScript(group: string, mode: string): Table {
  const at = script.indexOf(`export const ${group}:`);
  const mark = script.indexOf(`${mode}: {`, script.indexOf("= {", at));
  if (at < 0 || mark < 0) throw new Error(`theme.tsx has no ${group}.${mode}`);
  const body = inside(script, script.indexOf("{", mark), "{", "}");
  return Object.fromEntries([...body.matchAll(/(\w+): "(#[0-9A-Fa-f]+)"/g)].map(([, name, color]) => [name!, color!.toUpperCase()]));
}

/** The colours a Kotlin class declares, so one that is neither here nor there is not missed. */
function declared(group: string) {
  const at = kotlin.indexOf(`class ${group} `);
  const body = inside(kotlin, kotlin.indexOf("(", at), "(", ")");
  return [...body.matchAll(/val (\w+): Color/g)].map(([, name]) => name!);
}

const wrong: string[] = [];
let same = 0;
for (const group of ["FlymeColors", "FlymeTones"]) {
  const names = declared(group);
  if (!names.length) throw new Error(`${group} declares no colours`);
  for (const mode of ["Light", "Dark"]) {
    const theirs = fromKotlin(group, mode);
    const ours = fromScript(group, mode);
    // The Kotlin class works this one out itself: accent.copy(.1f)
    if (group === "FlymeColors") theirs.activeContainer = `${theirs.accent}1A`;
    for (const name of new Set([...names, ...Object.keys(theirs), ...Object.keys(ours)])) {
      if (theirs[name] && theirs[name] === ours[name]) same++;
      else wrong.push(`${group}.${mode}.${name}: ${theirs[name] ?? "missing"} in Kotlin, ${ours[name] ?? "missing"} in TypeScript`);
    }
  }
}
if (wrong.length) {
  console.error(wrong.join("\n"));
  process.exit(1);
}
console.log(`${same} colours are the same in FlymeTheme.kt and theme.tsx.`);
