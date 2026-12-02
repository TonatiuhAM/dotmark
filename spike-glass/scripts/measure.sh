#!/usr/bin/env bash
# Captura UNA corrida de medicion (pantalla, brazo, corrida) del spike de vidrio.
#
# Uso: measure.sh PANTALLA BRAZO CORRIDA [SEGUNDOS]
#   PANTALLA  exterior | interior
#   BRAZO     base | haze-def | native-def | haze-max | native-max
#   CORRIDA   entero >= 1
#   SEGUNDOS  duracion del auto-scroll (por defecto 20)
#
# Salida en spike-glass/out/ (ignorada por git):
#   PANTALLA-BRAZO-runN.framestats.txt  sondeos de `dumpsys gfxinfo <pkg> framestats`
#   PANTALLA-BRAZO-runN.summary.txt     `dumpsys gfxinfo <pkg>` (resumen agregado)
#   PANTALLA-BRAZO-runN.meta.txt        wm size/density, hora ISO, estado termico
#
# Solo usa estos verbos de adb (T-01-05, T-01-06): get-state, am start / force-stop del paquete del spike,
# dumpsys gfxinfo del paquete del spike, wm size / density, dumpsys thermalservice.
# Nunca `settings put`, nunca `logcat -c`. Respeta ANDROID_SERIAL.
set -euo pipefail

PKG="dev.tonatiuham.dotmark.spike"
WARMUP_MS=3000

usage() {
  echo "uso: $0 PANTALLA BRAZO CORRIDA [SEGUNDOS]" >&2
  echo "  PANTALLA: exterior | interior" >&2
  echo "  BRAZO: base | haze-def | native-def | haze-max | native-max" >&2
  exit 2
}

[ $# -ge 3 ] && [ $# -le 4 ] || usage
SCREEN="$1"
ARM="$2"
RUN="$3"
SECONDS_RUN="${4:-20}"

case "$SCREEN" in exterior | interior) ;; *) usage ;; esac
case "$RUN" in '' | *[!0-9]*) usage ;; esac
[ "$RUN" -ge 1 ] || usage
case "$SECONDS_RUN" in '' | *[!0-9]*) usage ;; esac
[ "$SECONDS_RUN" -ge 5 ] && [ "$SECONDS_RUN" -le 120 ] || usage

# Tabla de brazos (la misma que summarize.py): backend, radio riel, radio hoja, ruido.
case "$ARM" in
  base) BACKEND=none; RAIL=20; SHEET=28; NOISE=0 ;;
  haze-def) BACKEND=haze; RAIL=20; SHEET=28; NOISE=0 ;;
  native-def) BACKEND=native; RAIL=20; SHEET=28; NOISE=0 ;;
  haze-max) BACKEND=haze; RAIL=40; SHEET=40; NOISE=0.15 ;;
  native-max) BACKEND=native; RAIL=40; SHEET=40; NOISE=0.15 ;;
  *) usage ;;
esac

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT_DIR="$SCRIPT_DIR/../out"
mkdir -p "$OUT_DIR"
OUT_DIR="$(cd "$OUT_DIR" && pwd)"
STEM="$OUT_DIR/${SCREEN}-${ARM}-run${RUN}"
FRAMESTATS="$STEM.framestats.txt"
SUMMARY="$STEM.summary.txt"
META="$STEM.meta.txt"

command -v adb >/dev/null 2>&1 || { echo "adb no esta en el PATH" >&2; exit 1; }
STATE="$(adb get-state 2>/dev/null | tr -d '\r' || true)"
if [ "$STATE" != "device" ]; then
  echo "adb get-state devolvio '${STATE:-nada}' (se esperaba 'device'); conecta el telefono o fija ANDROID_SERIAL" >&2
  exit 1
fi

cleanup_files() { rm -f "$FRAMESTATS" "$SUMMARY" "$META"; }
stop_spike() { adb shell am force-stop "$PKG" >/dev/null 2>&1 || true; }
trap stop_spike EXIT

cleanup_files
stop_spike

START_EPOCH_MS=$(( $(date +%s%N) / 1000000 ))
adb shell am start -n "$PKG/.SpikeActivity" \
  --es scene blur --es backend "$BACKEND" \
  --ei railBlurDp "$RAIL" --ei sheetBlurDp "$SHEET" \
  --ef noise "$NOISE" --ei seconds "$SECONDS_RUN" --ei warmupMs "$WARMUP_MS" >/dev/null

sleep 2
adb shell dumpsys gfxinfo "$PKG" reset >/dev/null

# Sondeo cada 0,5 s hasta que pasen warmup + SEGUNDOS + 1 s desde el arranque.
DEADLINE_MS=$(( START_EPOCH_MS + WARMUP_MS + SECONDS_RUN * 1000 + 1000 ))
: > "$FRAMESTATS"
while :; do
  NOW_MS=$(( $(date +%s%N) / 1000000 ))
  [ "$NOW_MS" -lt "$DEADLINE_MS" ] || break
  adb shell dumpsys gfxinfo "$PKG" framestats | tr -d '\r' >> "$FRAMESTATS" || true
  sleep 0.5
done

adb shell dumpsys gfxinfo "$PKG" | tr -d '\r' > "$SUMMARY" || true

{
  echo "pantalla: $SCREEN"
  echo "brazo: $ARM (backend=$BACKEND riel=$RAIL hoja=$SHEET ruido=$NOISE)"
  echo "corrida: $RUN"
  echo "segundos: $SECONDS_RUN"
  echo "fecha: $(date -u +%Y-%m-%dT%H:%M:%SZ)"
  echo "wm size: $(adb shell wm size | tr -d '\r' | tr '\n' ' ')"
  echo "wm density: $(adb shell wm density | tr -d '\r' | tr '\n' ' ')"
  echo "termico: $(adb shell dumpsys thermalservice | tr -d '\r' | grep -m1 -i 'thermal status' || echo 'no disponible')"
} > "$META" || true

stop_spike

# Una corrida interrumpida o incompleta nunca alimenta las tablas.
if ! grep -q -- '---PROFILEDATA---' "$FRAMESTATS" || ! grep -q 'Total frames rendered' "$SUMMARY"; then
  echo "corrida incompleta (falta ---PROFILEDATA--- o 'Total frames rendered'); se borran los archivos de la corrida" >&2
  cleanup_files
  exit 1
fi

echo "ok: $STEM.{framestats,summary,meta}.txt"
