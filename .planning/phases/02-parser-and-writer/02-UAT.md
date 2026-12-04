---
status: complete
phase: 02-parser-and-writer
source: [02-VERIFICATION.md]
started: 2026-12-03T00:00:00Z
updated: 2026-12-04T05:54:20.146Z
---

## Current Test

[testing complete]

## Tests

### 1. Decidir la intencion de la accion 'Hacer subtarea de la anterior' (WR-01 de 02-REVIEW.md) cuando la entrada anterior no esta en el nivel 0, o cuando la entrada indentada anterior no tiene padre
expected: O bien (a) se confirma la lectura literal de ADR-117 / 03 §3.9 ('exactamente un nivel', se ofrece si hay una entrada anterior en su dia) y se registra en un ADR junto con tests que fijen el padre resultante, o bien (b) se acuerda que la accion solo se ofrezca (o se rechace en el nucleo) cuando la linea reescrita realmente pase a ser hija de la entrada anterior inmediata
result: issue
reported: "1. b — y, ante la pregunta de seguimiento, eligió 'Sangrar un nivel más': M queda un nivel debajo de la entrada anterior, sea cual sea su nivel (con B en un tab, M queda con dos tabs y es hija de B); la acción se ofrece siempre que haya una entrada anterior en el día."
severity: major

### 2. Resolver la redaccion pendiente de 'fixture real' en testing.md, 03 §3.1/§7 y ADR-027 / ADR-079 frente a ADR-119 (copia despersonalizada)
expected: Los textos de spec describen el fixture real tal como es hoy (copia despersonalizada con estructura identica), o el usuario confirma que ADR-119 lo matiza suficientemente
result: issue
reported: "2. Actualizarla"
severity: minor

### 3. Reconfirmar G-02-1 en el UAT: leer ADR-121 y 03 §3.9 y confirmar que 'Hacer subtarea de la anterior' hace lo que el usuario decidio, incluidas las reglas derivadas
expected: Con `- [ ] A`, `<tab>- [ ] B`, ` - [ ] M`, M queda con dos tabs y es hija de B; con unidad dominante de 4 espacios y B con un tab, M queda con 8 espacios; con una entrada anterior ya indentada y sin padre, M queda hija de ella; sin entrada anterior en el dia la accion se rechaza (NO_PREVIOUS_ENTRY). Se confirman tambien las reglas derivadas, marcadas como tales en ADR-121: entrada anterior = tarea o nota mas cercana sin cruzar un heading valido, saltando opacas, MalformedDayHeading y otras MalformedEntry (de ADR-110 y ADR-112); unidad dominante por conteo, tab en empate (de ADR-082); comprobacion del padre tras releer (de ADR-114)
result: pass

## Summary

total: 3
passed: 1
issues: 2
pending: 0
skipped: 0
blocked: 0

## Gaps

- gap_id: G-02-1
  truth: "'Hacer subtarea de la anterior' deja la línea como hija real de la entrada inmediata anterior del día: la sangría resultante es el nivel de esa entrada + 1 unidad (con la unidad de sangría dominante del archivo), y la acción se ofrece siempre que exista una entrada anterior en el día"
  status: resolved
  resolved_by: 02-11-PLAN.md
  resolved_at: 2026-12-03
  reason: "User reported: 1. b, con 'Sangrar un nivel más' (nivel de la entrada anterior + 1)"
  severity: major
  test: 1
  root_cause: "FixEdits.makeChildOfPrevious reescribe la entrada mal sangrada siempre con expectedLevel = 1 (rewriteEntry), siguiendo la lectura literal de ADR-117 ('exactamente un nivel') y 03 §3.9; no calcula el nivel de la entrada anterior ni comprueba con Hierarchy.parents que el padre resultante sea esa entrada. FixTest solo comprueba texto y nivel, nunca el padre."
  artifacts:
    - path: "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt"
      issue: "makeChildOfPrevious / rewriteEntry fijan expectedLevel = 1 (líneas ~72-76)"
    - path: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt"
      issue: "no hay test que fije el padre resultante"
    - path: ".spec/03-markdown-format.md"
      issue: "§3.9 dice 'exactamente un nivel' / 'entrada anterior en su día'"
    - path: ".spec/decisions.md"
      issue: "ADR-117 (D-18) registra 'exactamente una unidad'; debe quedar superado por un ADR nuevo con la decisión del usuario"
  missing:
    - "Spec primero (CLAUDE.md reglas 1, 5): ADR nuevo que supera ADR-117 con la decisión del usuario (2026-12-03) y ajuste de 03 §3.9 a 'un nivel más que la entrada anterior, quedando como su hija'"
    - "makeChildOfPrevious: nivel resultante = nivel de la entrada anterior del día + 1, re-parse (D-14) y comprobación de que Hierarchy.parents da como padre esa entrada; si no, rechazo"
    - "Tests: padre resultante con anterior en nivel 0, 1 y 2; anterior sangrada sin padre; distintas unidades de sangría (tab, 2 y 4 espacios); sin entrada anterior → no se ofrece; inverso exacto"
  debug_session: ""

- gap_id: G-02-2
  truth: "Los specs describen el fixture real tal como es hoy: una copia despersonalizada del diario del usuario, con estructura idéntica línea a línea, no versionada en fixtures/private/"
  status: resolved
  resolved_by: 02-10-PLAN.md
  resolved_at: 2026-12-03
  reason: "User reported: 2. Actualizarla"
  severity: minor
  test: 2
  root_cause: "ADR-119 registró el cambio del fixture, pero el plan 02-09 solo permitía tocar casillas, Estado y fecha de testing.md y regiones concretas de 03, así que la redacción 'copia del archivo del usuario… puede contener datos personales' quedó intacta."
  artifacts:
    - path: ".spec/testing.md"
      issue: "§3 primer punto ('copia del archivo del usuario… Puede contener datos personales'), §4.1 primer punto, §6 último punto y §7 primer punto dicen 'fixture real'"
    - path: ".spec/03-markdown-format.md"
      issue: "§7 'Ida y vuelta… con el fixture real' y la viñeta nueva de §3.10"
    - path: ".spec/decisions.md"
      issue: "ADR-027 y ADR-079 dicen 'copia del archivo real'; añadir nota de matiz que remita a ADR-119 sin borrar su texto histórico"
    - path: ".spec/glossary.md"
      issue: "entrada 'Fixture': 'Copia del archivo real del usuario para tests (no versionada)'"
  missing:
    - "Reescribir solo esas frases para que digan 'copia despersonalizada del diario del usuario (misma estructura línea a línea, sin datos personales), no versionada'; sin tocar otras líneas de los specs"
    - "No incluir contenido, conteos ni medidas del fixture privado (ADR-079, D-02)"
  debug_session: ""
