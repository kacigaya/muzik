#!/bin/sh
set -eu
adb install -r app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/androidTest/release/app-release-androidTest.apk
if [ "${1:-}" = live ]; then
  tries=60
  streak=0
  while [ "$streak" -lt 10 ]; do
    [ "$tries" -gt 0 ] || { echo "The device has no stable network." >&2; exit 1; }
    tries=$((tries - 1))
    if adb shell ping -c 1 -W 1 music.youtube.com 2>&1 | grep -q '^PING'; then streak=$((streak + 1)); else streak=0; fi
    sleep 1
  done
  for attempt in 1 2 3; do
    out="$(adb shell am instrument -w -e live true app.muzik.test/app.muzik.data.SmokeRunner)"
    case "$out" in *MUZIK_SMOKE_OK*) break ;; esac
    echo "Attempt $attempt of 3 failed: $out"
    [ "$attempt" -eq 3 ] || sleep 30
  done
else
  out="$(adb shell am instrument -w app.muzik.test/app.muzik.data.SmokeRunner)"
fi
printf '%s\n' "$out"
case "$out" in
  *MUZIK_SMOKE_OK*) ;;
  *) echo "The smoke test did not report MUZIK_SMOKE_OK." >&2; exit 1 ;;
esac
