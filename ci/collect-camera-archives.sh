#!/usr/bin/env bash
set -euo pipefail

# Capture binary exports without ADB progress output and check the entire ZIP.
for archive in Studio-Presentation MotionHistory-Pass LightScope-Relief LightScope-Tracks LightScope-Field LightScope-Motion
do
  name="$archive.zip"
  for attempt in 1 2 3
  do
    if timeout 30s adb wait-for-device &&
       timeout 90s adb exec-out cat "/sdcard/Download/develop.uganda/$name" > "$name.part" &&
       unzip -tq "$name.part" >/dev/null
    then
      mv "$name.part" "$name"
      break
    fi
    echo "Transfer $attempt failed for $name" >&2
    df -h .
    if [[ "$attempt" -eq 3 ]]; then exit 1; fi
    sleep 2
  done
done
