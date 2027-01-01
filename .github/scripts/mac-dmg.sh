#!/bin/sh
# Puts an app into a disk image, beside a link to the folder it is dragged into.
# usage: mac-dmg.sh <app> <disk image>
set -eu
folder=$(mktemp -d)
ditto "$1" "$folder/$(basename "$1")"
ln -s /Applications "$folder/Applications"
# hdiutil now and then finds the image busy
for _ in 1 2 3; do
  hdiutil create -volname "$(basename "$1" .app)" -srcfolder "$folder" -fs HFS+ -format UDZO -ov "$2" && break
  sleep 5
done
hdiutil verify "$2"
