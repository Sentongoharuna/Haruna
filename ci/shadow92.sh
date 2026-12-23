#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
classes=${DU_CLASSES:-app/build/tmp/kotlin-classes/debug}
test -e "$classes/com/sentongoharuna/pulse/Media92.class"
ffmpeg -v error -i app/src/androidTest/assets/participant-check.mp4 -vf extractplanes=y -pix_fmt gray -f rawvideo - |
  java -cp "$classes" ci/Shadow92.java
