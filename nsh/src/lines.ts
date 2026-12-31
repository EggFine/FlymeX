/** Where each laid out line starts in its `text`. The lines come without the breaks between them. */
export function lineStarts(text: string, lines: readonly string[]): number[] {
  let at = 0;
  return lines.map((line) => {
    const found = text.indexOf(line, at);
    const start = found < 0 ? at : found;
    at = start + line.length;
    if (!line.endsWith("\n") && text[at] === "\n") at++;
    return start;
  });
}
