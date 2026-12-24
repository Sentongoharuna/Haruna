#!/usr/bin/env bash
# Run after :app:compileDebugKotlin. Requires JDK 17, FFmpeg 7.1+, NumPy, Gradle 8.13.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
src="$root/ci/studio943"
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
cd "$tmp"
export CP="$root/app/build/tmp/kotlin-classes/debug:$ANDROID_HOME/platforms/android-36/android.jar:$GRADLE_HOME/lib/kotlin-stdlib-2.0.21.jar:$tmp"
javac -cp "$CP" -d . "$src"/{Metric15,Probe15}.java
java -cp "$CP" Probe15 >graph15
python3 "$src/mask.py"
python3 "$src/finishing.py"
ffmpeg -v error -f lavfi -i "testsrc2=size=320x200:rate=60:duration=6" -vf "select='if(lt(mod(n,60),30),not(mod(n,2)),not(mod(n,12)))'" -c:v libx264 -bf 0 -fps_mode vfr -pix_fmt yuv420p in.mp4
ffmpeg -v error -filter_complex_threads 2 -i in.mp4 -filter_complex "$(cat graph15)" -map '[graded]' -threads 2 -c:v mpeg4 -fps_mode:v passthrough -enc_time_base:v 1:60000 -q:v 2 -pix_fmt yuv420p out.mp4
for f in in out; do
  ffprobe -v error -select_streams v -show_entries packet=pts_time -of csv=p=0 "$f.mp4" >"$f.pts"
done
test "$(wc -l <in.pts)" = 102
cmp in.pts out.pts
echo "Passed 102 variable-frame-rate timestamps"
