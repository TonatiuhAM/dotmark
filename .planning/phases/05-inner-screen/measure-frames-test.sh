#!/usr/bin/env bash
# Test of measure-frames.sh with no phone: `adb`, `input` and `dumpsys` are stubs in a temporary directory, and the stub adb
# runs here what it is given, so the real on-device loops run. It takes about 20 s.
#
# Usage: measure-frames-test.sh
set -euo pipefail

HERE=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
SCRIPT=$HERE/measure-frames.sh
PKG=dev.tonatiuham.dotmark

DIR=$(mktemp -d)
trap 'rm -rf "$DIR"' EXIT
mkdir "$DIR/bin"
export DIR PKG
export PATH="$DIR/bin:$PATH"
export ADB="$DIR/bin/adb"

cat > "$DIR/bin/adb" <<'EOF'
#!/bin/sh
[ "$1" = shell ] || exit 1
shift
exec sh -c "$*"
EOF

cat > "$DIR/bin/input" <<'EOF'
#!/bin/sh
echo "$*" >> "$DIR/input.log"
EOF

# The focused window is this package's the first $FOCUS_TIMES times it is asked, and $FOCUS_AFTER from then on. The keyboard
# answers $KEYBOARD, or $KEYBOARD_AFTER once there has been any input. Every frame report has the same two frames.
cat > "$DIR/bin/dumpsys" <<'EOF'
#!/bin/sh
case "$1" in
  window)
    echo x >> "$DIR/focus.log"
    if [ "$(wc -l < "$DIR/focus.log")" -le "$FOCUS_TIMES" ]; then
      echo "  mCurrentFocus=null"
      echo "  mCurrentFocus=Window{8d1f0c3 u0 $PKG/$PKG.MainActivity}"
      echo "  mFocusedApp=ActivityRecord{5a u0 $PKG/.MainActivity t12}"
    else
      echo "  mFocusedApp=ActivityRecord{5a u0 $PKG/.MainActivity t12}"
      [ -z "$FOCUS_AFTER" ] || echo "  mCurrentFocus=Window{77aa01b u0 $FOCUS_AFTER}"
    fi
    ;;
  input_method)
    if [ -s "$DIR/input.log" ]; then echo "  $KEYBOARD_AFTER"; else echo "  $KEYBOARD"; fi
    ;;
  gfxinfo)
    [ "$3" = framestats ] || exit 0
    echo "---PROFILEDATA---"
    echo "Flags,FrameTimelineVsyncId,IntendedVsync,Vsync,a,b,c,d,e,FrameInterval,FrameCompleted,"
    echo "0,1,1000000000,0,0,0,0,0,0,8333333,1006000000,"
    echo "0,2,2000000000,0,0,0,0,0,0,8333333,2012000000,"
    echo "---PROFILEDATA---"
    ;;
esac
EOF
chmod +x "$DIR"/bin/*

FAILED=0

fail() {
  echo "FAILED: $CASE: $1" >&2
  echo "  input: $(tr '\n' ';' < "$DIR/input.log")" >&2
  echo "  output: $(tr '\n' ';' < "$DIR/out")" >&2
  FAILED=1
}

# run <case> <bottom-y>: runs the script on (100, 200) and the bottom-y; what it prints is in $DIR/out and its exit in $CODE.
run() {
  CASE=$1
  : > "$DIR/input.log"
  : > "$DIR/focus.log"
  CODE=0
  WARMUP_S=0 RUN_S=1 bash "$SCRIPT" "$PKG" test 100 200 "$2" > "$DIR/out" 2>&1 || CODE=$?
}

reset() {
  unset GESTURE
  export TAP_PAUSE_S=0.05 FOCUS_TIMES=9999 FOCUS_AFTER="com.sec.android.app.launcher/.Launcher"
  export KEYBOARD="mInputShown=false" KEYBOARD_AFTER="mInputShown=false"
}

# expect_input <line>...: that is all there was, in that order.
expect_input() {
  local want
  want=$([ "$#" -eq 0 ] || printf '%s\n' "$@")
  [ "$(cat "$DIR/input.log")" = "$want" ] || fail "expected only this input: ${*:-none}"
}

# expect_turns <first> <second>: the two in turns, starting with the first, at least twice each and ending with the second.
expect_turns() {
  awk -v a="$1" -v b="$2" '$0 != (NR % 2 ? a : b) { bad = 1 } END { exit bad || NR < 4 || NR % 2 }' "$DIR/input.log" ||
    fail "expected '$1' and '$2' in turns"
}

# expect_fields: the run ended well and printed what it always has.
expect_fields() {
  [ "$CODE" -eq 0 ] || fail "exit $CODE"
  local want="run=test frames=2 p50=6.0 p90=12.0 p95=12.0 over_8_33=50.0 interval_ms=8.33"
  [ "$(grep -E '^[a-z0-9_]+=' "$DIR/out" | tr '\n' ' ')" = "$want " ] || fail "expected the fields $want"
}

# expect_stopped <line>: the run does not count.
expect_stopped() {
  [ "$CODE" -ne 0 ] || fail "a run that stopped exits 0"
  grep -qx "$1" "$DIR/out" || fail "expected $1"
  ! grep -q '^frames=' "$DIR/out" || fail "a run that stopped prints frames"
}

expect_usage() {
  [ "$CODE" -eq 2 ] || fail "expected a usage error, exit $CODE"
  grep -q '^usage:' "$DIR/out" || fail "expected the usage"
  expect_input
}

# --- swipe ---

reset
run "with no GESTURE it swipes" 900
expect_turns "swipe 100 900 100 200 350" "swipe 100 200 100 900 350"
expect_fields

reset
export GESTURE=swipe
run "GESTURE=swipe is the same" 900
expect_turns "swipe 100 900 100 200 350" "swipe 100 200 100 900 350"
expect_fields

# --- tap ---

reset
export GESTURE=tap
run "tap opens at the top and closes at the bottom" 900
expect_turns "tap 100 200" "tap 100 900"
expect_fields

run "tap closes with back" back
expect_turns "tap 100 200" "keyevent KEYCODE_BACK"
expect_fields

for BOTTOM in 900 back; do
  reset
  export GESTURE=tap FOCUS_TIMES=1
  run "the focus goes after the opening tap ($BOTTOM)" "$BOTTOM"
  expect_input "tap 100 200"
  expect_stopped stopped=focus
done

reset
export GESTURE=tap FOCUS_TIMES=2
run "the focus goes after the closing tap" 900
expect_input "tap 100 200" "tap 100 900"
expect_stopped stopped=focus

run "the focus goes after the key" back
expect_input "tap 100 200" "keyevent KEYCODE_BACK"
expect_stopped stopped=focus

# Another app, one whose name starts like the package's, and no answer at all.
for FOCUS_AFTER in "com.sec.android.app.launcher/.Launcher" "$PKG.other/$PKG.MainActivity" ""; do
  OTHER=$FOCUS_AFTER
  reset
  export GESTURE=tap FOCUS_TIMES=0 FOCUS_AFTER=$OTHER
  run "the focus is never dotmark's (${OTHER:-no answer})" 900
  expect_input
  expect_stopped stopped=focus
done

# Shown, or an answer that is not understood.
for ANSWER in "mInputShown=true" "mSomethingElse=1"; do
  reset
  export GESTURE=tap KEYBOARD=$ANSWER KEYBOARD_AFTER=$ANSWER
  run "the keyboard answers $ANSWER" 900
  expect_input
  expect_stopped stopped=keyboard
done

reset
export GESTURE=tap KEYBOARD_AFTER="mInputShown=true"
run "the keyboard comes with the surface" 900
expect_input "tap 100 200" "tap 100 900"
expect_stopped stopped=keyboard

# --- hand ---

reset
export GESTURE=hand
run "hand sends no input" 900
expect_input
expect_fields
grep -q 'measuring starts' "$DIR/out" || fail "it does not say when it starts"
grep -q 'measuring ends' "$DIR/out" || fail "it does not say when it ends"

# --- usage ---

reset
export GESTURE=shake
run "GESTURE=shake is not a gesture" 900
expect_usage

reset
run "only tap closes with back" back
expect_usage

reset
export GESTURE=tap TAP_PAUSE_S="1; reboot"
run "the pause is a number" 900
expect_usage

if [ "$FAILED" -ne 0 ]; then exit 1; fi
echo "measure-frames-test.sh: ok"
