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
data=$(xcrun simctl get_app_container "$device" app.lift.practice data)
xcrun simctl launch --terminate-running-process "$device" app.lift.practice -read YES -capturePractice
sleep 5
capture home
xcrun simctl io "$device" recordVideo --codec=h264 practice.mp4 >"$RUNNER_TEMP/record.log" 2>&1 &
recorder=$!
trap 'kill -INT "$recorder" || true' EXIT
until grep -q 'Recording started' "$RUNNER_TEMP/record.log" || test -s practice.mp4; do
    kill -0 "$recorder" || { cat "$RUNNER_TEMP/record.log"; exit 1; }
    sleep 1
done
touch "$data/Documents/start-practice"
sleep 11
capture practice
sleep 44
capture finished
kill -INT "$recorder"
wait "$recorder"
trap - EXIT
cat "$RUNNER_TEMP/record.log"
test -s practice.mp4
for page in history book settings; do
    xcrun simctl launch --terminate-running-process "$device" app.lift.practice -read YES "-$page"
    sleep 4
    capture "$page"
done

# Inspect only synthetic data from this newly installed simulator.
check_records() {
    python3 - "$data/Library/Preferences/app.lift.practice.plist" "$1" "$2" <<'PY'
import json, plistlib, sys
with open(sys.argv[1], "rb") as file:
    record = json.loads(plistlib.load(file)["records"])
assert sum(record["days"].values()) == int(sys.argv[2])
assert record["seconds"] == int(sys.argv[3])
print("Verified practice count and total duration")
PY
}
check_records 6 48
xcrun simctl launch --terminate-running-process "$device" app.lift.practice -lift 10 -relax 10 -read YES -compact -staticMotion -capturePractice
sleep 8
capture compact
xcrun simctl launch --terminate-running-process "$device" app.lift.practice -lift 1 -relax 1 -read YES -capturePractice
sleep 23
xcrun simctl launch --terminate-running-process "$device" app.lift.practice -read YES -history
sleep 5
capture combined
check_records 12 60
