#!/usr/bin/env bash
# Run after the debug build with JDK 17, FFmpeg 7.1+, Python and NumPy.
set -euo pipefail
cd "$(dirname "$0")/../.."
root="$PWD"
cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches"
lib=$(find "$cache/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.2.20" -name '*.jar' -print -quit)
kit=$(find "$cache/8.13/transforms" -name 'jetified-ffmpeg-kit-min-8.1.7-api.jar' -print -quit)
tmp=$(mktemp -d)
trap 'python3 -c "import shutil,sys;shutil.rmtree(sys.argv[1])" "$tmp"' EXIT
"${JAVA_HOME}/bin/java" -cp "app/build/tmp/kotlin-classes/debug:$lib:$kit:$ANDROID_HOME/platforms/android-36/android.jar" ci/optics963/Probe27.java "$tmp"
cd "$tmp"
python3 "$root/ci/optics963/check.py"
