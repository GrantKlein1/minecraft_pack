#!/usr/bin/env bash
# Fail if headless client gametest log shows mixin/resource failures or never reached the title screen.
set -euo pipefail

LOG="${1:-}"
MARKER="${2:-voidarsenal: client gametest reached title screen}"
RIFT_MARKER="${3:-voidarsenal: client gametest void rift render step}"
HELD_MARKER="${4:-voidarsenal: client gametest void sword held effect step}"
DAWN_HELD_MARKER="${5:-voidarsenal: client gametest dawnblade held effect step}"
HALO_MARKER="${6:-voidarsenal: client gametest halo sentinel render step}"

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

if ! grep -Fq "$RIFT_MARKER" "$LOG"; then
	echo "FAIL: void rift render marker missing: $RIFT_MARKER" >&2
	exit 1
fi

if ! grep -Fq "$HELD_MARKER" "$LOG"; then
	echo "FAIL: void sword held effect marker missing: $HELD_MARKER" >&2
	exit 1
fi

if ! grep -Fq "$DAWN_HELD_MARKER" "$LOG"; then
	echo "FAIL: dawnblade held effect marker missing: $DAWN_HELD_MARKER" >&2
	exit 1
fi

if ! grep -Fq "$HALO_MARKER" "$LOG"; then
	echo "FAIL: halo sentinel render marker missing: $HALO_MARKER" >&2
	exit 1
fi

if grep -Fq "NullPointerException" "$LOG" && grep -Fq "EntityRenderDispatcher" "$LOG"; then
	echo "FAIL: log contains NullPointerException involving EntityRenderDispatcher" >&2
	grep -F -n --max-count=5 "NullPointerException" "$LOG" >&2 || true
	grep -F -n --max-count=5 "EntityRenderDispatcher" "$LOG" >&2 || true
	exit 1
fi

echo "OK: title, rift, halo sentinel, held-sword, and dawnblade-held markers present; no blocked error patterns."