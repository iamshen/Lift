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
      -derivedDataPath "$RUNNER_TEMP/LiftUI" -parallel-testing-enabled NO
      LIFT_BUNDLE_ID=app.lift.interactions)
xcodebuild "${args[@]}" build-for-testing
wait "$boot"
xcrun simctl io "$device" recordVideo --codec=h264 "$out/interactions.mp4" >"$RUNNER_TEMP/video.log" 2>&1 &
recorder=$!
stop_video() {
    kill -INT "$recorder" || true
    wait "$recorder" || true
    cat "$RUNNER_TEMP/video.log"
}
trap stop_video EXIT
until grep -q 'Recording started' "$RUNNER_TEMP/video.log" || test -s "$out/interactions.mp4"; do
    kill -0 "$recorder"
    sleep 1
done
result="$RUNNER_TEMP/Lift.xcresult"
status=0
xcodebuild "${args[@]}" -resultBundlePath "$result" test-without-building || status=$?
stop_video
trap - EXIT
test -s "$out/interactions.mp4"
xcrun xcresulttool get test-results summary --path "$result" > "$out/summary.json"
exit "$status"
