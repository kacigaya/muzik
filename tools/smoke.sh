#!/bin/sh
set -eu
adb install -r app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/androidTest/release/app-release-androidTest.apk
if [ "${1:-}" = live ]; then
  tries=60
  until adb shell ping -c 1 -W 1 music.youtube.com 2>&1 | grep -q '^PING'; do
    tries=$((tries - 1))
    [ "$tries" -gt 0 ] || { echo "The device cannot resolve music.youtube.com." >&2; exit 1; }
    sleep 1
  done
  out="$(adb shell am instrument -w -e live true app.muzik.test/app.muzik.data.SmokeRunner)"
else
  out="$(adb shell am instrument -w app.muzik.test/app.muzik.data.SmokeRunner)"
fi
printf '%s\n' "$out"
case "$out" in
  *MUZIK_SMOKE_OK*) ;;
  *) echo "The smoke test did not report MUZIK_SMOKE_OK." >&2; exit 1 ;;
esac
