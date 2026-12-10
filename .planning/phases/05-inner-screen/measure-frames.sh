#!/usr/bin/env bash
# Frame-time measurement of the two-pane inner screen (plan 05-09 Task 2, assumption A5).
# Method: .spec/research/glass-motion.md section 6.2, with one deliberate difference: the scroll is driven by
# `adb shell input swipe` (the spike scrolled inside the app), so the numbers are comparable with ADR-103 only
# as an order of magnitude plus the same frame-time definition.
#
# Usage: measure-frames.sh <package> <run-label> <x> <top-y> <bottom-y>
#   x, top-y and bottom-y are pixels of the swipe region (see `adb shell wm size`). Keep the region away from the
#   floating rail corner and from "+".
# Environment: ADB (default adb), WARMUP_S (3), RUN_S (20), GESTURE (swipe), TAP_PAUSE_S (0.9, only with GESTURE=tap).
#
# GESTURE is what moves while it measures (tap and hand, plan 05.1-20):
#   swipe  the scroll: swipes up and down between the two points.
#   tap    a flight: taps (x, top-y), which opens a surface, waits TAP_PAUSE_S, and taps (x, bottom-y), which closes it, or
#          sends the back key if bottom-y is the word "back"; and again. Choose points that are on nothing that writes or
#          switches file, with the surface open and with it closed. It stops for good, with no tap or key more, when the
#          focused window is not <package>'s (looked at before every tap and key) or the keyboard is shown (before every
#          opening tap), or when the phone does not say. A run that stopped prints stopped=focus or stopped=keyboard and no
#          frames, exits with 3 and does not count. The two questions, to try by hand first:
#            adb shell dumpsys window displays | grep mCurrentFocus=    (each one that is not null has " <package>/")
#            adb shell dumpsys input_method | grep mInputShown=         (false with no keyboard, true with it)
#   hand   a flight of a surface whose opening point, once it is open, lies on something else: it sends nothing, and says
#          when the measuring starts and ends, for a person to open and close the surface in between.
# measure-frames-test.sh tries the three of them with no phone.
#
# Procedure: make the gesture for WARMUP_S + RUN_S seconds; after the warm-up reset gfxinfo, then
# read `dumpsys gfxinfo <pkg> framestats` every ~0.5 s for RUN_S seconds. Parse the PROFILEDATA blocks by header
# names (CamelCase on Android 17), keep Flags 0, deduplicate by IntendedVsync, frame time = FrameCompleted minus
# IntendedVsync in ms. Prints run=, frames=, p50=, p90=, p95=, over_8_33= (percent of frames above one 120 Hz vsync)
# and interval_ms= (median FrameInterval, 8.33 means the display ran at 120 Hz during the scroll).
# Only timing numbers are printed; no journal content is read.
set -euo pipefail

usage() {
  echo "usage: [GESTURE=swipe|tap|hand] $0 <package> <run-label> <x> <top-y> <bottom-y, or back with GESTURE=tap>" >&2
  exit 2
}

if [ "$#" -ne 5 ]; then usage; fi
PKG=$1
LABEL=$2
X=$3
TOP=$4
BOTTOM=$5
ADB=${ADB:-adb}
WARMUP_S=${WARMUP_S:-3}
RUN_S=${RUN_S:-20}
GESTURE=${GESTURE:-swipe}
TAP_PAUSE_S=${TAP_PAUSE_S:-0.9}

case $GESTURE in swipe | tap | hand) ;; *) usage ;; esac
if [ "$BOTTOM" = back ] && [ "$GESTURE" != tap ]; then usage; fi
if ! [[ $TAP_PAUSE_S =~ ^[0-9]+(\.[0-9]+)?$ ]]; then usage; fi

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT

TOTAL_S=$((WARMUP_S + RUN_S + 2))
# One on-device loop, time-bounded, so a failed host side never leaves a loop running for long. What it prints is why it
# stopped, if it did.
case $GESTURE in
  swipe)
    LOOP="end=\$((\$(date +%s) + $TOTAL_S)); while [ \$(date +%s) -lt \$end ]; do input swipe $X $BOTTOM $X $TOP 350; input swipe $X $TOP $X $BOTTOM 350; done"
    ;;
  tap)
    if [ "$BOTTOM" = back ]; then CLOSE="keyevent KEYCODE_BACK"; else CLOSE="tap $X $BOTTOM"; fi
    LOOP="pkg='$PKG'; open='tap $X $TOP'; close='$CLOSE'; pause=$TAP_PAUSE_S; total=$TOTAL_S"'
      give_up() { echo "stopped=$1"; exit 0; }
      # Some window has the focus, and on no display does one of another app.
      in_focus() {
        focus=$(dumpsys window displays | grep "mCurrentFocus=" | grep -v "mCurrentFocus=null")
        [ -n "$focus" ] && ! printf "%s\n" "$focus" | grep -qvF " $pkg/"
      }
      no_keyboard() {
        case $(dumpsys input_method | grep -o "mInputShown=[a-z]*") in
          *=true*) return 1 ;;
          *=false*) return 0 ;;
          *) return 1 ;;
        esac
      }
      end=$(($(date +%s) + total))
      while [ $(date +%s) -lt $end ]; do
        in_focus || give_up focus
        no_keyboard || give_up keyboard
        input $open
        sleep $pause
        in_focus || give_up focus
        input $close
        sleep $pause
      done'
    ;;
  hand)
    LOOP=
    ;;
esac
: > "$WORK/loop.txt"
LOOP_PID=
if [ -n "$LOOP" ]; then
  "$ADB" shell "$LOOP" > "$WORK/loop.txt" 2>/dev/null &
  LOOP_PID=$!
else
  echo "get ready: $WARMUP_S s" >&2
fi

sleep "$WARMUP_S"
"$ADB" shell dumpsys gfxinfo "$PKG" reset >/dev/null
if [ "$GESTURE" = hand ]; then echo "measuring starts: open and close the surface for $RUN_S s" >&2; fi

START=$(date +%s.%N)
i=0
while :; do
  NOW=$(date +%s.%N)
  if grep -q stopped= "$WORK/loop.txt"; then break; fi
  if awk -v n="$NOW" -v s="$START" -v d="$RUN_S" 'BEGIN { exit !(n - s >= d) }'; then break; fi
  "$ADB" shell dumpsys gfxinfo "$PKG" framestats > "$WORK/dump_$(printf '%04d' "$i").txt"
  i=$((i + 1))
  sleep 0.35
done
if [ "$GESTURE" = hand ]; then echo "measuring ends" >&2; fi
if [ -n "$LOOP_PID" ]; then wait "$LOOP_PID" 2>/dev/null || true; fi

if grep -q stopped= "$WORK/loop.txt"; then
  printf "run=%s\n" "$LABEL"
  grep -o 'stopped=[a-z]*' "$WORK/loop.txt"
  exit 3
fi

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
