#!/usr/bin/env bash
set -euo pipefail
mkdir -p build
openbox >build/window-manager.log 2>&1 &
manager=$!
trap 'kill "$manager" 2>/dev/null || true' EXIT
bash gradlew lwjgl3:run --console=plain >build/desktop-run.log 2>&1 &
launcher=$!
window=''
for attempt in $(seq 1 90); do
  window=$(xdotool search --onlyvisible --name '^SpaceChickenKiller$' 2>/dev/null | head -1 || true)
  if [ -n "$window" ]; then break; fi
  if ! kill -0 "$launcher" 2>/dev/null; then cat build/desktop-run.log; exit 1; fi
  sleep 1
done
if [ -z "$window" ]; then kill "$launcher" || true; cat build/desktop-run.log; exit 1; fi
sleep 4
xdotool windowactivate --sync "$window" key alt+F4
wait "$launcher"
cat build/desktop-run.log
echo 'DESKTOP_RUN_OK: visible native window, graceful close, exit 0'
