#!/usr/bin/env bash
set -euo pipefail

out="$PWD/iphone-interactions"
mkdir -p "$out"
cd ios
device=$(xcrun simctl list devices available -j | python3 -c '
import json,sys
phones = [d for r,group in sorted(json.load(sys.stdin)["devices"].items())
          if ".iOS-" in r for d in group if d["name"].startswith("iPhone")]
print(next((d for d in phones if d["name"] == "iPhone 16"),phones[0])["udid"])
')
xcrun simctl bootstatus "$device" -b &
boot=$!
args=(-project Lift.xcodeproj -scheme LiftInteractions -destination "id=$device"
      -derivedDataPath "$RUNNER_TEMP/LiftUI" -parallel-testing-enabled NO)

record_suite() {
    local name="$1" filter="$2" status=0
    local result="$RUNNER_TEMP/$name.xcresult"
    local build=("${args[@]}" "LIFT_BUNDLE_ID=app.lift.$name")
    xcodebuild "${build[@]}" build-for-testing
    xcrun simctl io "$device" recordVideo --codec=h264 "$out/$name.mp4" >"$RUNNER_TEMP/video.log" 2>&1 &
    recorder=$!
    trap stop_video EXIT
    until grep -q 'Recording started' "$RUNNER_TEMP/video.log" || test -s "$out/$name.mp4"; do
        kill -0 "$recorder"
        sleep 1
    done
    xcodebuild "${build[@]}" -resultBundlePath "$result" "$filter" test-without-building || status=$?
    stop_video
    trap - EXIT
    test -s "$out/$name.mp4"
    xcrun xcresulttool get test-results summary --path "$result" > "$out/$name.json"
    python3 - "$out/$name.json" "$3" <<'PY'
import json, sys
with open(sys.argv[1]) as file:
    report = json.load(file)
if report["passedTests"] != int(sys.argv[2]):
    raise SystemExit("Unexpected number of passing tests")
PY
    return "$status"
}

stop_video() {
    kill -INT "$recorder" || true
    wait "$recorder" || true
    cat "$RUNNER_TEMP/video.log"
}

wait "$boot"
record_suite interactions -only-testing:LiftUITests/LiftUITests 6
record_suite declined -only-testing:LiftUITests/DeniedTests 1
