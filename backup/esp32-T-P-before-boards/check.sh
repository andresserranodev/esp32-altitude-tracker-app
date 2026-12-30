#!/bin/bash
# Checks the whole project: ESP32 rules, app texts and the app on Android and iPhone.
# It needs no phone, no board and no emulator. It prints little: only results and failures.
#
#   ./check.sh            everything
#   ./check.sh --android  skips the iPhone tests, which need Xcode
set -uo pipefail
cd "$(dirname "$0")" || exit 1

log=$(mktemp -d) || exit 1
trap 'rm -rf "$log"' EXIT
failed=0

report() { # name, exit code, file with the details
  if [ "$2" -eq 0 ]; then
    echo "OK    $1"
  else
    echo "FAIL  $1"
    head -n 40 "$3" | sed 's/^/      /'
    failed=1
  fi
}

tasks=(:shared:testAndroidHostTest)
platforms="Android"
if [ "${1:-}" != "--android" ]; then tasks+=(:shared:iosSimulatorArm64Test); platforms="Android and iPhone"; fi

rm -rf Altitudtracker/shared/build/test-results
(cd Altitudtracker && ./gradlew --parallel --continue "${tasks[@]}") >"$log/app" 2>&1 &
app=$!

c++ -std=c++17 tests/altitude_alert_test.cpp -o "$log/alert_test" >"$log/board" 2>&1 && "$log/alert_test" >>"$log/board" 2>&1
report "ESP32 rules and messages" $? "$log/board"

python3 tests/check_texts.py >"$log/texts" 2>&1
report "App texts in English and Spanish" $? "$log/texts"

wait $app
code=$?
python3 tests/summarize_app_tests.py Altitudtracker/shared/build/test-results >"$log/summary" 2>&1
if [ $code -ne 0 ] && [ ! -s "$log/summary" ]; then grep -E '^e: |What went wrong|^> ' "$log/app" >"$log/summary"; fi
report "App on $platforms" $code "$log/summary"
[ $code -eq 0 ] && sed 's/^/      /' "$log/summary"

exit $failed
