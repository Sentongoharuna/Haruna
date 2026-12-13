#!/usr/bin/env bash
set -euo pipefail
mkdir -p Stage1-Video
for csv in Stage1-Exposure.csv Stage1-Continuous.csv; do
    folder="/sdcard/Movies/develop.uganda"
    if [[ "$csv" == Stage1-Continuous.csv ]]; then folder="$folder/Live"; fi
    while read -r file; do
        [[ "$file" =~ ^[A-Za-z0-9._-]+\.mp4$ ]] || exit 2
        adb pull "$folder/$file" "Stage1-Video/$file"
        test -s "Stage1-Video/$file"
    done < <(sed -n 's/^# segment=[0-9]*,file=\([^,]*\),duration_ns=.*/\1/p' "$csv")
done
