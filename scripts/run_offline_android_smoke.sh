#!/usr/bin/env bash
# Run the Android instrumentation smoke suite after the emulator has booted.
# Keeping this shell wrapper in the repository lets GitHub surface a concise
# failure annotation and preserve the full Gradle log as a workflow artifact.
set -uo pipefail

adb shell svc wifi disable || true
adb shell svc data disable || true

set +e
./gradlew --no-daemon connectedDebugAndroidTest 2>&1 | tee connected-android-test.log
status="${PIPESTATUS[0]}"
set -e

if [[ "$status" -ne 0 ]]; then
  python3 - <<'PY'
from pathlib import Path
log = Path("connected-android-test.log").read_text(errors="replace")
message = log[-3500:]
escaped = message.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
print(f"::error title=Offline virtual-device smoke failure::{escaped}")
PY
  exit "$status"
fi
