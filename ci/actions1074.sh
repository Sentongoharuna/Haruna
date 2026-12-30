#!/usr/bin/env bash
set -euo pipefail
app=com.sentongoharuna.pulse.camera90
mkdir -p proof94
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1 || test "$(adb shell getprop ro.boot.qemu | tr -d '\r')" = 1
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = 35
adb shell wm size 1080x1920
adb shell wm density 400
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
adb shell svc power stayon true
sleep 18
case "$1" in
    privacy)
      adb shell locksettings set-disabled false
      adb shell locksettings set-pin 7391 |grep -i 'pin set'
      ;;
    actions) ;;
    *) exit 2 ;;
esac
adb install -g runner/device.apk
adb install -g runner/test.apk
runner=$(adb shell pm list instrumentation |tr -d '\r' |awk '$2 == "(target=com.sentongoharuna.pulse.camera90)" {sub(/^instrumentation:/,"",$1);print $1;exit}')
test -n "$runner"
adb shell appwidget grantbind --package "$app"
collect(){
    rc=$?
    set +e
    adb shell appwidget revokebind --package "$app"
    if [ "$1" = privacy ] || [ "$rc" != 0 ];then
        adb exec-out run-as "$app" tar cf - -C files/control1071 . |tar xf - -C proof94
    fi
    if [ "$rc" != 0 ];then
        echo "::error::$(cat proof94/step.txt) $(grep -E 'Exception|Error|FAIL|crash|1074.kt|1072Proof.kt' proof94/result.txt |head -6|tr '\n' ' '|cut -c1-1800)"
        echo "::error::$(adb logcat -d -b crash |tail -14|tr '\n' ' '|cut -c1-1400)"
        echo "::error::$(adb shell dumpsys window|grep -m2 -E 'mCurrentFocus|mFocusedApp'|tr '\n' ' ')"
        adb logcat -d -s DU1074 DUWidget |tail -30
        adb logcat -d -b crash |tail -60
        adb logcat -d -s BiometricPrompt AuthContainerView AuthCredentialView AuthCredentialPinView AndroidRuntime |tail -40
    fi
}
trap 'collect "$1"' EXIT
if test "$1" = privacy;then
    timeout 400s adb shell am instrument -w -e duCheck privacy1074 "$runner" |tee proof94/result.txt
    grep -F "OK (1 device tests)" proof94/result.txt
    test "$(adb exec-out run-as "$app" cat files/control1071/privacy.csv|grep -c ',ok,ok,ok,ok,ok,ok$')" = 4
else
    # The regular widget job exercises all 41 providers in one process.
    # Exercise the optional activity launches in five isolated invocations.
    for group in 1 2 3 4 5;do
        if test "$group" != 1;then
            # Only on this disposable CI emulator. Reset test accounts, settings and cached feeds.
            adb shell pm clear "$app" |grep Success
            adb install -r -g runner/device.apk
            adb shell appwidget grantbind --package "$app"
        fi
        timeout 600s adb shell am instrument -w -e duCheck actions1074 -e group1074 "$group" "$runner" |tee "proof94/group$group.txt"
        cat "proof94/group$group.txt" >>proof94/result.txt
        grep -F "OK (1 device tests)" "proof94/group$group.txt"
        adb exec-out run-as "$app" cat files/control1071/launches.csv >"proof94/group$group.csv"
        if test "$group" = 1;then head -1 proof94/group1.csv >proof94/launches.csv;fi
        tail -n +2 "proof94/group$group.csv" >>proof94/launches.csv
        sleep 2
    done
    test "$(grep -c ',opened$' proof94/launches.csv)" -ge 259
    test "$(cut -d, -f1,2 proof94/launches.csv|sort -u|wc -l)" = "$(wc -l <proof94/launches.csv)"
fi
