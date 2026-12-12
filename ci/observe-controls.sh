#!/usr/bin/env bash
# Keep completed control captures and a bounded emulator trace even on an early disconnect.
exec >device-monitor.log 2>&1
timeout 245s adb logcat -v brief -s DU_DESIGN AndroidRuntime ActivityManager:W lmkd:I lowmemorykiller:I &
trace=$!
trap 'kill "$trace" 2>/dev/null || true' EXIT
for attempt in $(seq 1 55); do
  sleep 4
  date -u
  free -m
  ps -e -o rss,comm --sort=-rss | head -n 7
  timeout 4s adb get-state || break
  for name in SwitchesPhone Motion Contrast Hold SwitchesFold Widgets Route Workspace; do
    file="Workflow-Tactile${name}.png"
    if [[ ! -s "$file" ]] && timeout 3s adb shell test -s "/sdcard/Pictures/develop.uganda/$file"; then
      timeout 8s adb pull "/sdcard/Pictures/develop.uganda/$file" "$file.tmp" && mv "$file.tmp" "$file"
    fi
  done
  [[ -s Workflow-TactileWorkspace.png ]] && break
done
