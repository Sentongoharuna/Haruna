#!/usr/bin/env bash
set -euo pipefail

# The emulator can briefly go offline after instrumentation finishes.
# Batch the pulls and publish a screenshot only after a complete transfer.
(( $# > 0 )) || { echo "Expected workflow page names" >&2; exit 2; }
stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
screens=()
for page in "$@"; do
  screens+=("/sdcard/Pictures/develop.uganda/Workflow-$page.png")
done

for attempt in 1 2 3; do
  mkdir "$stage/$attempt"
  if timeout 30s adb wait-for-device &&
     timeout 90s adb pull "${screens[@]}" "$stage/$attempt/"; then
    complete=true
    for path in "${screens[@]}"; do
      file="$stage/$attempt/${path##*/}"
      if [[ ! -s "$file" ]] ||
         [[ $(head -c 8 "$file" | od -An -tx1 | tr -d ' \n') != 89504e470d0a1a0a ]] ||
         [[ $(tail -c 12 "$file" | od -An -tx1 | tr -d ' \n') != 0000000049454e44ae426082 ]]; then
        echo "Missing or incomplete screenshot: ${path##*/}" >&2
        complete=false
        break
      fi
    done
    if [[ "$complete" == true ]]; then
      mv "$stage/$attempt"/Workflow-*.png .
      echo "Collected $# workflow screenshots"
      exit 0
    fi
  fi
  echo "Screenshot transfer $attempt failed" >&2
  if (( attempt < 3 )); then sleep 2; fi
done
exit 1
