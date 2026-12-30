set -euo pipefail
app=com.sentongoharuna.pulse.camera90
test "$(adb shell getprop ro.boot.qemu|tr -d '\r')" = 1 || test "$(adb shell getprop ro.kernel.qemu|tr -d '\r')" = 1
adb shell wm size 1768x2208
adb shell wm density 400
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell svc power stayon true
sleep 15
adb install -g runner/device.apk
adb install -g runner/test.apk
runner=$(adb shell pm list instrumentation |tr -d '\r' |awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
adb shell appwidget grantbind --package "$app"
adb shell am instrument -w -e duCheck cameras1075 "$runner" >res.txt &
job=$!
for n in $(seq 1 450);do
  if [ "$(adb exec-out run-as "$app" cat files/control1071/launches.csv |grep -c 'opened' || true)" = 50 ]; then
    sleep 6
    adb shell am dumpheap -g "$app" /data/local/tmp/du.hprof
    sleep 3
    adb pull /data/local/tmp/du.hprof du.hprof
    break
  fi
  kill -0 "$job" || break
  sleep 1
done
wait "$job"
tail res.txt
adb exec-out run-as "$app" cat files/control1071/idle.txt
