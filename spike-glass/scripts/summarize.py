#!/usr/bin/env python3
"""Reduce las corridas capturadas por measure.sh a filas de la tabla de medicion.

Las filas siguen las 15 columnas de `.spec/research/glass-motion.md` (seccion 6.3).

Uso:
  python3 -I summarize.py --self-test
  python3 -I summarize.py --dir spike-glass/out --screen exterior --refresh-hz 120

Solo biblioteca estandar. Los datos sinteticos del --self-test son pruebas del
parser y nunca se copian a ningun documento.
"""
import argparse
import math
import re
import statistics
import sys
from pathlib import Path

ARMS = [
    # nombre, radios riel/hoja (columna), ruido (columna)
    ("base", "sin blur", "0"),
    ("haze-def", "20/28", "0"),
    ("native-def", "20/28", "0"),
    ("haze-max", "40/40", "0,15"),
    ("native-max", "40/40", "0,15"),
]
SCREENS = ("exterior", "interior")

HEADER = (
    "| Pantalla | Brazo | Radios riel/hoja (dp) | Ruido | Corridas | Frames por corrida (mediana) "
    "| p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | % > 1 vsync | GPU p90 (ms) | Janky % (sistema) "
    "| Dispersión p90 (ms, mín–máx) | Δ p90 vs base (ms) |"
)
SEPARATOR = "|" + "---|" * 15

NO_DISPONIBLE = "no disponible"
NO_MEDIDO = "no medido"
MARKER = "---PROFILEDATA---"


class SummarizeError(Exception):
    pass


def fmt(x):
    """Un decimal con coma decimal (espanol)."""
    return f"{x:.1f}".replace(".", ",")


def norm(name):
    return name.strip().lower().replace("_", "")


def nearest_rank(sorted_values, p):
    n = len(sorted_values)
    idx = max(1, math.ceil(p / 100.0 * n)) - 1
    return sorted_values[idx]


def parse_framestats(text):
    """Devuelve la lista de tiempos de frame en ms (deduplicada, sin frames con flags != 0).

    El volcado imprime su propia cabecera: se parsea por nombre, no por indice.
    """
    seen = {}
    in_block = False
    header = None
    for raw in text.splitlines():
        line = raw.strip()
        if line == MARKER:
            in_block = not in_block
            header = None
            continue
        if not in_block or not line:
            continue
        cells = [c.strip() for c in line.split(",")]
        while cells and cells[-1] == "":
            cells.pop()
        if header is None:
            if any(re.search(r"[A-Za-z]", c) for c in cells):
                header = {norm(c): i for i, c in enumerate(cells)}
            continue
        try:
            flags = int(cells[header["flags"]])
            intended = int(cells[header["intendedvsync"]])
            completed = int(cells[header["framecompleted"]])
        except (KeyError, IndexError, ValueError):
            continue
        if flags != 0:
            continue
        if completed <= intended:
            continue
        if intended in seen:
            continue
        seen[intended] = (completed - intended) / 1e6
    return [seen[k] for k in sorted(seen)]


def parse_summary(text):
    """Lee el resumen agregado de `dumpsys gfxinfo`. Una etiqueta obligatoria ausente falla."""
    total = re.search(r"Total frames rendered:\s*(\d+)", text)
    if not total:
        raise SummarizeError("falta la etiqueta 'Total frames rendered'")
    janky = re.search(r"Janky frames:\s*(\d+)\s*\(\s*([\d.,]+)\s*%\s*\)", text)
    if not janky:
        raise SummarizeError("falta la etiqueta 'Janky frames'")
    gpu = re.search(r"90th gpu percentile:\s*([\d.]+)\s*ms", text)
    return {
        "total": int(total.group(1)),
        "janky_pct": float(janky.group(2).replace(",", ".")),
        "gpu_p90": float(gpu.group(1)) if gpu else None,
    }


def compute_run(framestats_text, summary_text, refresh_hz):
    frames = parse_framestats(framestats_text)
    if not frames:
        raise SummarizeError("no hay frames validos en el framestats")
    summary = parse_summary(summary_text)
    ordered = sorted(frames)
    vsync_ms = 1000.0 / refresh_hz
    return {
        "frames": len(ordered),
        "p50": nearest_rank(ordered, 50),
        "p90": nearest_rank(ordered, 90),
        "p95": nearest_rank(ordered, 95),
        "p99": nearest_rank(ordered, 99),
        "over_vsync_pct": 100.0 * sum(1 for f in ordered if f > vsync_ms) / len(ordered),
        "gpu_p90": summary["gpu_p90"],
        "janky_pct": summary["janky_pct"],
        "total": summary["total"],
    }


def med(values):
    return statistics.median(values)


def arm_row(screen, arm, radios, ruido, runs, base_p90):
    """Una fila de 15 celdas; sin corridas completas, cada celda numerica dice 'no medido'."""
    if not runs:
        cells = [NO_MEDIDO] * 11
        return [screen, arm, radios, ruido] + cells
    p90s = [r["p90"] for r in runs]
    gpus = [r["gpu_p90"] for r in runs if r["gpu_p90"] is not None]
    if base_p90 is None:
        delta = "—" if arm == "base" else NO_MEDIDO
    else:
        delta = "—" if arm == "base" else fmt(med(p90s) - base_p90)
    return [
        screen,
        arm,
        radios,
        ruido,
        str(len(runs)),
        fmt(med([r["frames"] for r in runs])),
        fmt(med([r["p50"] for r in runs])),
        fmt(med(p90s)),
        fmt(med([r["p95"] for r in runs])),
        fmt(med([r["p99"] for r in runs])),
        fmt(med([r["over_vsync_pct"] for r in runs])),
        fmt(med(gpus)) if gpus else NO_DISPONIBLE,
        fmt(med([r["janky_pct"] for r in runs])),
        f"{fmt(min(p90s))}–{fmt(max(p90s))}",
        delta,
    ]


def build_table(screen, runs_by_arm):
    base_runs = runs_by_arm.get("base", [])
    base_p90 = med([r["p90"] for r in base_runs]) if base_runs else None
    lines = [HEADER, SEPARATOR]
    for arm, radios, ruido in ARMS:
        cells = arm_row(screen, arm, radios, ruido, runs_by_arm.get(arm, []), base_p90)
        lines.append("| " + " | ".join(cells) + " |")
    return lines


RUN_RE = re.compile(r"^(exterior|interior)-(base|haze-def|native-def|haze-max|native-max)-run(\d+)\.framestats\.txt$")


def load_runs(directory, screen, refresh_hz):
    runs_by_arm = {}
    details = []
    files = sorted(
        (p for p in Path(directory).glob("*.framestats.txt") if RUN_RE.match(p.name)),
        key=lambda p: (int(RUN_RE.match(p.name).group(3)), p.name),
    )
    for fs_path in files:
        m = RUN_RE.match(fs_path.name)
        if m.group(1) != screen:
            continue
        arm, run = m.group(2), int(m.group(3))
        summary_path = fs_path.with_name(fs_path.name.replace(".framestats.txt", ".summary.txt"))
        if not summary_path.is_file():
            raise SummarizeError(f"falta {summary_path.name} para {fs_path.name}")
        try:
            result = compute_run(
                fs_path.read_text(errors="replace"), summary_path.read_text(errors="replace"), refresh_hz
            )
        except SummarizeError as e:
            raise SummarizeError(f"{fs_path.name}: {e}")
        runs_by_arm.setdefault(arm, []).append(result)
        gpu = fmt(result["gpu_p90"]) if result["gpu_p90"] is not None else NO_DISPONIBLE
        details.append(
            f"- {screen} {arm} run{run}: frames {result['frames']}, p50 {fmt(result['p50'])}, "
            f"p90 {fmt(result['p90'])}, janky {fmt(result['janky_pct'])} % "
            f"(total sistema {result['total']}, GPU p90 {gpu})"
        )
    return runs_by_arm, details


# ---------------------------------------------------------------------------
# Auto-prueba con muestras sinteticas (solo prueba el parser)
# ---------------------------------------------------------------------------

def _synthetic_block(header, indices, durations_ms, flags_by_index=None, base_ns=1_000_000_000, step_ns=8_333_333):
    flags_by_index = flags_by_index or {}
    lines = [MARKER, header]
    for i in indices:
        intended = base_ns + i * step_ns
        completed = intended + int(durations_ms[i] * 1e6)
        lines.append(f"{flags_by_index.get(i, 0)},{100 + i},{intended},{intended + 1},{completed},0,")
    lines.append(MARKER)
    return "\n".join(lines)


def self_test():
    # 15 frames con duraciones 1..15 ms; el frame 3 (4 ms) lleva flags=1 y se excluye.
    durations = {i: float(i + 1) for i in range(15)}
    camel = "Flags,FrameTimelineVsyncId,IntendedVsync,Vsync,FrameCompleted,GpuCompleted,"
    snake = "FLAGS,FRAME_TIMELINE_VSYNC_ID,INTENDED_VSYNC,VSYNC,FRAME_COMPLETED,GPU_COMPLETED,"

    for header in (camel, snake):
        # Dos bloques solapados (frames 5..9 en ambos, el 7 repetido) y una fila con flags != 0.
        text = "\n".join(
            [
                "Applications Graphics Acceleration Info:",
                _synthetic_block(header, range(0, 10), durations, flags_by_index={3: 1}),
                "otra linea cualquiera",
                _synthetic_block(header, range(5, 15), durations),
            ]
        )
        frames = parse_framestats(text)
        assert len(frames) == 14, f"dedupe/flags: se esperaban 14 frames, hay {len(frames)}"
        assert 4.0 not in [round(f) for f in frames], "el frame con flags != 0 debe excluirse"
        assert len([f for f in frames if round(f) == 8]) == 1, "el frame duplicado debe contarse una vez"

        ordered = sorted(frames)
        assert round(nearest_rank(ordered, 50)) == 8, nearest_rank(ordered, 50)
        assert round(nearest_rank(ordered, 90)) == 14, nearest_rank(ordered, 90)
        assert round(nearest_rank(ordered, 95)) == 15, nearest_rank(ordered, 95)
        assert round(nearest_rank(ordered, 99)) == 15, nearest_rank(ordered, 99)

        summary_gpu = (
            "Stats since: 1ns\nTotal frames rendered: 14\nJanky frames: 7 (50.00%)\n"
            "Janky frames (legacy): 9 (64.29%)\n50th percentile: 8ms\n90th percentile: 14ms\n"
            "90th gpu percentile: 6ms\n"
        )
        summary_nogpu = "Total frames rendered: 14\nJanky frames: 7 (50.00%)\n90th percentile: 14ms\n"
        run = compute_run(text, summary_gpu, 120)
        assert run["frames"] == 14 and run["gpu_p90"] == 6.0 and run["janky_pct"] == 50.0, run
        assert abs(run["over_vsync_pct"] - 50.0) < 1e-6, run["over_vsync_pct"]
        run_nogpu = compute_run(text, summary_nogpu, 120)
        assert run_nogpu["gpu_p90"] is None, "sin linea GPU el valor debe ser None"

    # Etiqueta obligatoria ausente: error que nombra la etiqueta.
    try:
        parse_summary("Janky frames: 1 (1.00%)\n")
    except SummarizeError as e:
        assert "Total frames rendered" in str(e)
    else:
        raise AssertionError("debia fallar sin 'Total frames rendered'")
    try:
        parse_summary("Total frames rendered: 3\n")
    except SummarizeError as e:
        assert "Janky frames" in str(e)
    else:
        raise AssertionError("debia fallar sin 'Janky frames'")

    # Tabla: 15 columnas, ruta 'no disponible', 'no medido' y delta contra la base.
    base_run = dict(run_nogpu)
    haze_run = dict(run)
    haze_run["p90"] = run["p90"] + 2.0
    table = build_table("exterior", {"base": [base_run], "haze-def": [haze_run]})
    assert table[0] == HEADER and len(table) == 2 + len(ARMS)
    for line in table:
        assert line.count("|") == 16, f"se esperaban 15 columnas: {line}"
    base_cells = [c.strip() for c in table[2].strip("|").split("|")]
    haze_cells = [c.strip() for c in table[3].strip("|").split("|")]
    assert base_cells[11] == NO_DISPONIBLE and base_cells[14] == "—", base_cells
    assert haze_cells[11] == "6,0" and haze_cells[14] == "2,0", haze_cells
    assert haze_cells[13] == "16,0–16,0", haze_cells
    missing_cells = [c.strip() for c in table[4].strip("|").split("|")]
    assert missing_cells[4:] == [NO_MEDIDO] * 11, missing_cells
    assert all(c != "" for line in table[2:] for c in (x.strip() for x in line.strip("|").split("|")))
    print("self-test OK")


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--self-test", action="store_true", help="ejecuta las muestras sinteticas y sale")
    parser.add_argument("--dir", default="spike-glass/out", help="carpeta con las corridas capturadas")
    parser.add_argument("--screen", choices=SCREENS, help="exterior | interior")
    parser.add_argument("--refresh-hz", type=float, default=120.0, help="frecuencia de refresco fija de la corrida")
    args = parser.parse_args(argv)

    if args.self_test:
        self_test()
        return 0
    if not args.screen:
        parser.error("--screen es obligatorio (exterior | interior)")
    if args.refresh_hz <= 0:
        parser.error("--refresh-hz debe ser positivo")
    if not Path(args.dir).is_dir():
        print(f"error: no existe la carpeta {args.dir}", file=sys.stderr)
        return 1
    try:
        runs_by_arm, details = load_runs(args.dir, args.screen, args.refresh_hz)
    except SummarizeError as e:
        print(f"error: {e}", file=sys.stderr)
        return 1
    print("\n".join(build_table(args.screen, runs_by_arm)))
    print()
    print("\n".join(details))
    return 0


if __name__ == "__main__":
    sys.exit(main())
