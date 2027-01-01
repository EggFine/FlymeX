#!/usr/bin/env bash
# Starts an app, takes a picture of the screen, and fails when the app is no longer running after a while,
# when it reports a crash, or, on Linux, when the screen is still empty after a minute.
# usage: smoke.sh <picture without .png> <command...>
set -u
picture=$1
shift
mkdir -p "$(dirname "$picture")"
"$@" > "$picture.log" 2>&1 &
app=$!
sleep 20
case "$(uname -s)" in
  Darwin) screencapture -x "$picture.png" ;;
  Linux)
    for _ in 1 2 3 4 5 6 7 8; do
      import -window root "$picture.png"
      shades=$(identify -format %k "$picture.png")
      [ "${shades:-0}" -lt 16 ] || break
      sleep 5
    done
    ;;
  *) powershell -NoProfile -File "$(dirname "$0")/screen.ps1" "$(cygpath -w "$picture.png")" ;;
esac || echo "::warning::no picture of $picture"
failed=0
if ! kill -0 "$app" 2> /dev/null; then
  echo "::error::$1 did not keep running"
  failed=1
elif grep -qE 'Error was captured in composition|Exception in thread' "$picture.log"; then
  # Compose then shows a window with the error and keeps running
  echo "::error::$1 runs, but has crashed"
  failed=1
elif [ "$(uname -s)" = Linux ] && [ "${shades:-0}" -lt 16 ]; then
  echo "::error::$1 runs, but shows nothing"
  failed=1
fi
kill "$app" 2> /dev/null
head -c 6000 "$picture.log"
exit "$failed"
