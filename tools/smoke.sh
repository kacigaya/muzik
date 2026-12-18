#!/bin/sh
set -eu
adb install -r app/build/outputs/apk/release/app-release.apk
adb install -r app/build/outputs/apk/androidTest/release/app-release-androidTest.apk
if [ "${1:-}" = live ]; then
  out="$(adb shell am instrument -w -e live true app.muzik.test/app.muzik.data.SmokeRunner)"
else
  out="$(adb shell am instrument -w app.muzik.test/app.muzik.data.SmokeRunner)"
fi
printf '%s\n' "$out"
case "$out" in
  *MUZIK_SMOKE_OK*) ;;
  *) echo "The smoke test did not report MUZIK_SMOKE_OK." >&2; exit 1 ;;
esac
