---
phase: 03
review: 03-REVIEW.md
titles: json
findings:
  - id: WR-01
    severity: warning
    disposition: open
    title: "El consumidor del observador no captura excepciones; un fallo mata la vigilancia o tumba el proceso"
  - id: WR-02
    severity: warning
    disposition: open
    title: "Al re-armar el `FileObserver` se descarta también la vigilancia del directorio y se pierden eventos entre la lectura y el re-armado"
  - id: WR-03
    severity: warning
    disposition: open
    title: "La serialización de escrituras es por instancia, pero el temporal tiene un nombre fijo por archivo"
  - id: WR-04
    severity: warning
    disposition: open
    title: "Ventana entre la relectura y el rename sin segunda verificación (pérdida de una edición externa)"
  - id: WR-05
    severity: warning
    disposition: open
    title: "`start()` no tolera una excepción de DataStore y el `DataStore` se crea sin manejador de corrupción"
  - id: IN-01
    severity: info
    disposition: open
    title: "Los eventos del repositorio son de un solo uso, sin repetición, y se pierden si nadie los recoge o el búfer se llena"
  - id: IN-02
    severity: info
    disposition: open
    title: "`ioDispatcher` se ignora cuando se pasa `scope`"
  - id: IN-03
    severity: info
    disposition: open
    title: "El heading de año no reinicia la fecha del último día válido"
  - id: IN-04
    severity: info
    disposition: open
    title: "`allowBackup=\"true\"` respalda en la nube rutas locales del dispositivo"
  - id: IN-05
    severity: info
    disposition: open
    title: "Las líneas que no son entradas se anclan por año, no por día"
  - id: IN-06
    severity: info
    disposition: open
    title: "`refresh()` no vuelve a armar el observador"
---

# Phase 03: disposición de la revisión de código

Todos los hallazgos quedan `open` por defecto, pendientes de triage. WR-04 depende de OQ9 (spec 04 §8) y WR-03 puede requerir una decisión de spec (ADR-135): ambos necesitan al usuario antes de implementarse.
