#!/usr/bin/env bash
# Start bbo-recorder in the background; append stdout/stderr to logs/bbo-recorder.log.
# On each run: stop the process recorded in logs/bbo-recorder.pid (if still running),
# then rename the existing log file to a timestamped backup under logs/.
#
# spring-boot.run.fork=false keeps the app in the Maven JVM so the saved PID is the
# one to signal; otherwise Maven would fork a child JVM and a plain kill of mvn would
# not stop the application.

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOG_DIR="$ROOT/logs"
LOG_FILE="$LOG_DIR/bbo-recorder.log"
PID_FILE="$LOG_DIR/bbo-recorder.pid"

mkdir -p "$LOG_DIR"

if [[ -f "$PID_FILE" ]]; then
  OLD_PID="$(tr -d '[:space:]' <"$PID_FILE" || true)"
  if [[ -n "$OLD_PID" ]] && kill -0 "$OLD_PID" 2>/dev/null; then
    echo "Stopping previous process (PID $OLD_PID)..."
    kill "$OLD_PID" 2>/dev/null || true
    for _ in {1..30}; do
      kill -0 "$OLD_PID" 2>/dev/null || break
      sleep 1
    done
    if kill -0 "$OLD_PID" 2>/dev/null; then
      echo "Force killing PID $OLD_PID..."
      kill -9 "$OLD_PID" 2>/dev/null || true
    fi
  fi
  rm -f "$PID_FILE"
fi

if [[ -f "$LOG_FILE" ]]; then
  TS="$(date +%Y%m%d-%H%M%S)"
  BACKUP="${LOG_FILE}.${TS}.bak"
  echo "Backing up previous log to $BACKUP"
  mv "$LOG_FILE" "$BACKUP"
fi

cd "$ROOT"
touch "$LOG_FILE"
nohup mvn spring-boot:run -Dspring-boot.run.fork=false >>"$LOG_FILE" 2>&1 &
echo $! >"$PID_FILE"

echo "Started bbo-recorder (PID $(cat "$PID_FILE"))"
echo "Log file: $LOG_FILE"
