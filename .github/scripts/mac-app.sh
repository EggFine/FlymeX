#!/bin/sh
# Puts an executable for macOS into an app that opens with a double click.
# usage: mac-app.sh <executable> <name> <bundle id> <version> <folder>
set -eu
here=$(cd "$(dirname "$0")/../.." && pwd)
app="$5/$2.app"
mkdir -p "$app/Contents/MacOS" "$app/Contents/Resources"
cp "$1" "$app/Contents/MacOS/$2"
cp "$here/example/shared/icons/flymex.icns" "$app/Contents/Resources/AppIcon.icns"
plist="$app/Contents/Info.plist"
set_key() { /usr/libexec/PlistBuddy -c "Add :$1 $2 $3" "$plist" > /dev/null; }
set_key CFBundlePackageType string APPL
set_key CFBundleInfoDictionaryVersion string 6.0
set_key CFBundleDevelopmentRegion string en
set_key CFBundleName string "$2"
set_key CFBundleDisplayName string "$2"
set_key CFBundleExecutable string "$2"
set_key CFBundleIdentifier string "$3"
set_key CFBundleShortVersionString string "$4"
set_key CFBundleVersion string "$4"
set_key CFBundleIconFile string AppIcon
set_key NSHighResolutionCapable bool true
# The oldest system the executable says it runs on
set_key LSMinimumSystemVersion string "$(vtool -show-build "$1" | awk '/minos|^ *version/ { print $2; exit }')"
# macOS calls an app without any signature damaged. This one names nobody, and still has to be allowed by hand.
codesign --force --deep --sign - "$app"
codesign --verify --deep --strict "$app"
plutil -p "$plist"
