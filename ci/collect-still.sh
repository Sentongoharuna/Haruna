#!/usr/bin/env bash
set -euo pipefail
for part in Native.txt Camera.txt Bright-Original.jpg Bright-Stack.jpg Dim-Original.jpg Dim-Stack.jpg Camera-Original.jpg Camera-Stack.jpg Raw.dng; do
  dest="Stage2-$part"
  if adb pull "/sdcard/Download/develop.uganda/$dest.b64.txt" "$dest.b64.txt"; then
    base64 --decode "$dest.b64.txt" > "$dest"
    rm "$dest.b64.txt"
    test -s "$dest"
  elif [[ "$part" != "Raw.dng" ]]; then exit 1; fi
done
cat Stage2-Native.txt Stage2-Camera.txt
