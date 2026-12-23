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
check_records() {
    local report="$data/Documents/check-$1"
    for _ in {1..30}; do
        if test -f "$report"; then
            local actual
            actual=$(cat "$report")
            echo "Reloaded count and duration: $actual (expected $2)"
            test "$actual" = "$2"
            return
        fi
        sleep 1
    done
    echo "Missing reload report: $1" >&2
    return 1
}
xcrun simctl launch --terminate-running-process "$device" app.lift.practice -read YES -history -first-group
check_records first-group "6 48"
sleep 4
capture history
for page in book settings; do
    xcrun simctl launch --terminate-running-process "$device" app.lift.practice -read YES "-$page"
    sleep 4
    capture "$page"
done

xcrun simctl launch --terminate-running-process "$device" app.lift.practice -lift 10 -relax 10 -read YES -compact -staticMotion -capturePractice
sleep 8
capture compact
xcrun simctl launch --terminate-running-process "$device" app.lift.practice -lift 1 -relax 1 -read YES -capturePractice
sleep 23
xcrun simctl launch --terminate-running-process "$device" app.lift.practice -read YES -history -combined
check_records combined "12 60"
sleep 5
capture combined
