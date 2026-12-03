#!/usr/bin/env bash
# Fail if headless client gametest log shows mixin/resource failures or never reached the title screen.
set -euo pipefail

LOG="${1:-}"
MARKER="${2:-voidarsenal: client gametest reached title screen}"

if [[ -z "$LOG" || ! -f "$LOG" ]]; then
	echo "No client log file: ${LOG:-<unset>}" >&2
	exit 1
fi

echo "Verifying client gametest log: $LOG"

FAIL_PATTERNS=(
	"Mixin apply for mod voidarsenal failed"
	"Mixin transformation of"
	"MixinApplyError"
	"InjectionError"
	"Caught error loading resourcepacks"
	"does not exist, cannot add it to event"
)

for pattern in "${FAIL_PATTERNS[@]}"; do
	if grep -Fq "$pattern" "$LOG"; then
		echo "FAIL: log contains: $pattern" >&2
		grep -F -n --max-count=3 "$pattern" "$LOG" >&2 || true
		exit 1
	fi
done

if ! grep -Fq "$MARKER" "$LOG"; then
	echo "FAIL: title screen marker missing: $MARKER" >&2
	exit 1
fi

echo "OK: title screen marker present; no blocked error patterns."