#!/usr/bin/env bash
set -euo pipefail
umask 077
project=$PWD
work=$RUNNER_TEMP/capture
case "$1" in
  receive)
    cd "$work"
    ref="codex/du55-input-$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT"
    for try in {1..130}; do
      if gh api "/repos/$GITHUB_REPOSITORY/contents/ci/transfer55.txt?ref=$ref" --jq .content 2>/dev/null |base64 -d > descriptor && test -s descriptor;then break;fi
      sleep 8
    done
    test -s descriptor || { echo "No input received"; exit 2; }
    head -1 descriptor|base64 -d > signature
    tail -n +2 descriptor > parts
    openssl x509 -in "$project/ci/replay55-return.crt" -pubkey -noout > verifier.pem
    openssl dgst -sha256 -verify verifier.pem -signature signature parts
    test "$(head -1 parts)" = "$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT"
    tail -n +2 parts | while read -r sha;do
      [[ "$sha" =~ ^[a-f0-9]{40}$ ]] || exit 2
      gh api "/repos/$GITHUB_REPOSITORY/git/blobs/$sha" --jq .content |base64 -d
    done > in.der
    openssl cms -decrypt -binary -inform DER -in in.der -recip receive.crt -inkey session.key -out camera.mp4
    rm -f session.key in.der
    ffmpeg -nostdin -hide_banner -v error -stream_loop 36 -i camera.mp4 -map 0:v:0 -c copy -an -map_metadata -1 -y /tmp/du55-camera.mp4
    # A virtual microphone allows a separate sound check. Never mix sound into the saved videos.
    if pulseaudio --start --exit-idle-time=-1 && pactl load-module module-null-sink sink_name=camera55 rate=48000;then
      pactl set-default-source camera55.monitor
      echo 'PULSE_SOURCE=camera55.monitor' >> "$GITHUB_ENV"
      echo 'QEMU_AUDIO_DRV=pa' >> "$GITHUB_ENV"
    fi
    ;;
  test)
    mkdir -p app/build/outputs/apk/{debug,androidTest/debug} stop-evidence
    adb shell getprop ro.product.cpu.abilist |tr -d '\r' | tee stop-evidence/abis.txt
    # Use the shipped ARM package whenever Android advertises and accepts it.
    selected=device.apk
    if grep -q arm64-v8a stop-evidence/abis.txt && adb install -g "$work/app-debug.apk";then selected=app-debug.apk;fi
    echo "$selected" |tee stop-evidence/installed.txt
    cp "$work/$selected" app/build/outputs/apk/debug/app-debug.apk
    cp "$work/test.apk" app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
    sha256sum app/build/outputs/apk/debug/app-debug.apk |tee stop-evidence/installed.sha256
    adb emu avd hostmicon >stop-evidence/audio-in.txt 2>&1 || true
    if pactl info >/dev/null 2>&1;then
       ffmpeg -nostdin -v error -re -stream_loop 90 -i "$work/camera.mp4" -vn -ac 1 -ar 48000 -f s16le - 2>/dev/null | pacat -d camera55 --rate 48000 --channels=1 --format=s16le >/dev/null 2>&1 &
       feed=$!
       trap 'kill "$feed" 2>/dev/null || true' EXIT
    fi
    # Preserve the original test. Avoid reinstalling a package already installed in the ABI probe.
    sed 's/^adb install -g /adb install -r -g /' ci/check-stop.sh > "$work/run.sh"
    if ! bash "$work/run.sh" >"$work/record.log" 2>&1;then
        echo "Device gate failed. Inspect the protected evidence."
        exit 1
    fi
    echo "Android verified three outputs from Stop."
    ;;
  seal)
    if test -d stop-evidence;then
      if test -f "$work/record.log";then cp "$work/record.log" stop-evidence/transport.txt;fi
      tar czf "$work/results.tgz" stop-evidence
      openssl cms -encrypt -binary -aes-256-gcm -outform DER -out sealed55.der -in "$work/results.tgz" ci/replay55-return.crt
    fi
    rm -rf -- "$work" /tmp/du55-camera.mp4 stop-evidence
    ;;
esac
