#!/usr/bin/env bash
# Starts an app, takes a picture of the screen, and fails when the app is no longer running after a while.
# usage: smoke.sh <picture without .png> <command...>
set -u
picture=$1
shift
mkdir -p "$(dirname "$picture")"
"$@" > "$picture.log" 2>&1 &
app=$!
sleep "${SMOKE_SECONDS:-20}"
case "$(uname -s)" in
  Darwin) screencapture -x "$picture.png" ;;
  Linux) import -window root "$picture.png" ;;
  *) powershell -NoProfile -File "$(dirname "$0")/screen.ps1" "$(cygpath -w "$picture.png")" ;;
esac || echo "::warning::no picture of $picture"
alive=0
kill -0 "$app" 2> /dev/null || alive=1
kill "$app" 2> /dev/null
head -c 6000 "$picture.log"
[ "$alive" = 0 ] || echo "::error::$1 did not keep running"
exit "$alive"
