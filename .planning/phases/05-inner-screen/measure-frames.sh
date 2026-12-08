#!/usr/bin/env bash
# Frame-time measurement of the two-pane inner screen (plan 05-09 Task 2, assumption A5).
# Method: .spec/research/glass-motion.md section 6.2, with one deliberate difference: the scroll is driven by
# `adb shell input swipe` (the spike scrolled inside the app), so the numbers are comparable with ADR-103 only
# as an order of magnitude plus the same frame-time definition.
#
# Usage: measure-frames.sh <package> <run-label> <x> <top-y> <bottom-y>
#   x, top-y and bottom-y are pixels of the swipe region (see `adb shell wm size`). Keep the region away from the
#   floating rail corner and from "+".
# Environment: ADB (default adb), WARMUP_S (3), RUN_S (20).
#
# Procedure: swipe up and down inside the region for WARMUP_S + RUN_S seconds; after the warm-up reset gfxinfo, then
# read `dumpsys gfxinfo <pkg> framestats` every ~0.5 s for RUN_S seconds. Parse the PROFILEDATA blocks by header
# names (CamelCase on Android 17), keep Flags 0, deduplicate by IntendedVsync, frame time = FrameCompleted minus
# IntendedVsync in ms. Prints run=, frames=, p50=, p90=, p95=, over_8_33= (percent of frames above one 120 Hz vsync)
# and interval_ms= (median FrameInterval, 8.33 means the display ran at 120 Hz during the scroll).
# Only timing numbers are printed; no journal content is read.
set -euo pipefail

if [ "$#" -ne 5 ]; then
  echo "usage: $0 <package> <run-label> <x> <top-y> <bottom-y>" >&2
  exit 2
fi
PKG=$1
LABEL=$2
X=$3
TOP=$4
BOTTOM=$5
ADB=${ADB:-adb}
WARMUP_S=${WARMUP_S:-3}
RUN_S=${RUN_S:-20}

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

TOTAL_S=$((WARMUP_S + RUN_S + 2))
# One on-device loop, time-bounded, so a failed host side never leaves a swipe loop running for long.
"$ADB" shell "end=\$((\$(date +%s) + $TOTAL_S)); while [ \$(date +%s) -lt \$end ]; do input swipe $X $BOTTOM $X $TOP 350; input swipe $X $TOP $X $BOTTOM 350; done" >/dev/null 2>&1 &
SWIPES=$!

sleep "$WARMUP_S"
"$ADB" shell dumpsys gfxinfo "$PKG" reset >/dev/null

START=$(date +%s.%N)
i=0
while :; do
  NOW=$(date +%s.%N)
  if awk -v n="$NOW" -v s="$START" -v d="$RUN_S" 'BEGIN { exit !(n - s >= d) }'; then break; fi
  "$ADB" shell dumpsys gfxinfo "$PKG" framestats > "$WORK/dump_$(printf '%04d' "$i").txt"
  i=$((i + 1))
  sleep 0.35
done
wait "$SWIPES" 2>/dev/null || true

# frame_ms<TAB>interval_ms per unique frame
cat "$WORK"/dump_*.txt | awk -F, '
  /^---PROFILEDATA---/ { inblock = !inblock; header = 1; next }
  inblock && header {
    for (k = 1; k <= NF; k++) col[$k] = k
    header = 0
    next
  }
  inblock && NF > 10 {
    if ($col["Flags"] != 0) next
    key = $col["IntendedVsync"]
    if (key in seen) next
    seen[key] = 1
    printf "%.3f\t%.3f\n", ($col["FrameCompleted"] - $col["IntendedVsync"]) / 1e6, $col["FrameInterval"] / 1e6
  }' > "$WORK/frames.tsv"

cut -f1 "$WORK/frames.tsv" | sort -n > "$WORK/ft.txt"
cut -f2 "$WORK/frames.tsv" | sort -n > "$WORK/iv.txt"

awk -v label="$LABEL" '
  { v[NR] = $1 }
  END {
    n = NR
    over = 0
    for (k = 1; k <= n; k++) if (v[k] > 8.33) over++
    printf "run=%s\n", label
    printf "frames=%d\n", n
    if (n == 0) exit
    printf "p50=%.1f\n", v[int((n * 50 + 99) / 100)]
    printf "p90=%.1f\n", v[int((n * 90 + 99) / 100)]
    printf "p95=%.1f\n", v[int((n * 95 + 99) / 100)]
    printf "over_8_33=%.1f\n", 100 * over / n
  }' "$WORK/ft.txt"

awk '{ v[NR] = $1 } END { if (NR > 0) printf "interval_ms=%.2f\n", v[int((NR + 1) / 2)] }' "$WORK/iv.txt"
