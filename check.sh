#!/bin/bash
# Checks the whole project: ESP32 rules, app texts, Kotlin style and the app on Android and iPhone.
# It needs no phone, no board and no emulator. It prints little: only results and failures.
#
#   ./check.sh            everything
#   ./check.sh --android  skips the iPhone tests, which need Xcode
#   ./check.sh --boards   only compiles the ESP32 program for every supported board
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

if [ "${1:-}" = "--boards" ]; then
  cli=$(command -v arduino-cli || echo "/Applications/Arduino IDE.app/Contents/Resources/app/lib/backend/resources/arduino-cli")
  boards=(esp32 nologo_esp32c3_super_mini esp32s3)
  pids=()
  for board in "${boards[@]}"; do
    "$cli" --config-file ~/.arduinoIDE/arduino-cli.yaml compile -b "esp32:esp32:$board" \
      --build-path "$log/build-$board" esp32-T-P >"$log/$board" 2>&1 &
    pids+=($!)
  done
  for i in "${!boards[@]}"; do
    wait "${pids[$i]}"
    report "Program for ${boards[$i]}" $? "$log/${boards[$i]}"
    grep -E '^(Sketch|Global)' "$log/${boards[$i]}" | sed 's/^/      /'
  done
  exit $failed
fi

tasks=(:shared:testAndroidHostTest)
platforms="Android"
if [ "${1:-}" != "--android" ]; then tasks+=(:shared:iosSimulatorArm64Test); platforms="Android and iPhone"; fi

rm -rf Altitudtracker/shared/build/test-results
(
  cd Altitudtracker || exit 1
  # One after the other, because two Gradle builds of the same project wait for each other.
  ./gradlew --parallel --continue ktlintCheck >"$log/ktlint" 2>&1
  echo $? >"$log/ktlint_code"
  ./gradlew --parallel --continue "${tasks[@]}"
) >"$log/app" 2>&1 &
app=$!

c++ -std=c++17 tests/altitude_alert_test.cpp -o "$log/alert_test" >"$log/board" 2>&1 && "$log/alert_test" >>"$log/board" 2>&1
report "ESP32 rules and messages" $? "$log/board"

python3 tests/check_texts.py >"$log/texts" 2>&1
report "App texts in English and Spanish" $? "$log/texts"

wait $app
code=$?
grep -E '\.kts?:[0-9]+:[0-9]+ ' "$log/ktlint" | sed "s|$PWD/||" >"$log/style"
if [ ! -s "$log/style" ]; then grep -A 3 'What went wrong' "$log/ktlint" >"$log/style"; fi
report "Kotlin style (./gradlew ktlintFormat fixes most problems)" "$(cat "$log/ktlint_code")" "$log/style"

python3 tests/summarize_app_tests.py Altitudtracker/shared/build/test-results >"$log/summary" 2>&1
if [ $code -ne 0 ] && [ ! -s "$log/summary" ]; then grep -E '^e: |What went wrong|^> ' "$log/app" >"$log/summary"; fi
report "App on $platforms" $code "$log/summary"
[ $code -eq 0 ] && sed 's/^/      /' "$log/summary"

exit $failed
