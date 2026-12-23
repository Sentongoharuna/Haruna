#!/usr/bin/env bash
set -euo pipefail
mkdir -p proof
trap 'adb logcat -d -s DU77 AndroidRuntime > proof/log.txt || true' EXIT
adb shell wm size 1080x1920
adb shell wm density 400
adb shell wm dismiss-keyguard
sleep 25
adb install -g callserver/build/outputs/apk/debug/callserver-debug.apk
adb install -g callserver/build/outputs/apk/androidTest/debug/callserver-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | tr -d '\r' | awk '$2 == "(target=com.sentongoharuna.callserver52)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
timeout 120s adb shell am instrument -w "$runner" | tee proof/server.txt
grep -F 'OK (DU Server 77)' proof/server.txt
for page in Start Server Accounts Alerts Incoming GroupAlert;do
  adb exec-out run-as com.sentongoharuna.callserver52 cat "files/$page-77.png" > "proof/$page-77.png"
  test -s "proof/$page-77.png"
done
