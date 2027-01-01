#!/bin/bash
# Starts an app in the simulator of an iPhone, takes a picture, and fails when the app is no longer running after a while.
# usage: simulator.sh <app> <bundle id> <picture without .png>
set -eu
id=$(xcrun simctl list devices available -j | jq -r '[.devices[][] | select(.name | startswith("iPhone"))][0].udid')
xcrun simctl bootstatus "$id" -b > /dev/null
xcrun simctl install "$id" "$1"
xcrun simctl launch "$id" "$2" -AppleLanguages '(zh-Hans)'
sleep 15
mkdir -p "$(dirname "$3")"
xcrun simctl io "$id" screenshot "$3.png"
xcrun simctl spawn "$id" launchctl list | grep "$2"
