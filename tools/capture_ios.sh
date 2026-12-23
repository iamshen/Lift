#!/usr/bin/env bash
set -euo pipefail

device=$(xcrun simctl list devices available -j | python3 -c '
import json, sys
devices = json.load(sys.stdin)["devices"]
phones = [d for runtime, group in sorted(devices.items()) if ".iOS-" in runtime
          for d in group if d["name"].startswith("iPhone")]
phone = next((d for d in phones if d["name"] == "iPhone 16"), phones[0])
print(phone["name"], file=sys.stderr)
print(phone["udid"])
')
xcrun simctl bootstatus "$device" -b
xcrun simctl install "$device" "$1"
mkdir -p iphone-preview
cd iphone-preview
capture() { xcrun simctl io "$device" screenshot "$1.png"; }
xcrun simctl launch "$device" app.lift.practice
sleep 7
capture guide
xcrun simctl launch --terminate-running-process "$device" app.lift.practice -read YES -capturePractice
sleep 5
capture home &
home=$!
xcrun simctl io "$device" recordVideo --codec=h264 practice.mp4 &
recorder=$!
trap 'kill -INT "$recorder" || true' EXIT
sleep 6
capture lift &
lift=$!
sleep 4
capture relax &
relax=$!
sleep 47
capture finished
kill -INT "$recorder"
wait "$recorder"
trap - EXIT
wait "$home"
wait "$lift"
wait "$relax"
test -s practice.mp4
