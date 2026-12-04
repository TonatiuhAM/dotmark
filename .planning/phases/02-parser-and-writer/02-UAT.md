---
status: testing
phase: 02-parser-and-writer
source: [02-VERIFICATION.md]
started: 2026-12-03T00:00:00Z
updated: 2026-12-03T00:00:00Z
---

## Current Test

number: 1
name: Decidir la intencion de la accion 'Hacer subtarea de la anterior' (WR-01 de 02-REVIEW.md) cuando la entrada anterior no esta en el nivel 0, o cuando la entrada indentada anterior no tiene padre
expected: |
  O bien (a) se confirma la lectura literal de ADR-117 / 03 §3.9 ('exactamente un nivel', se ofrece si hay una entrada anterior en su dia) y se registra en un ADR junto con tests que fijen el padre resultante, o bien (b) se acuerda que la accion solo se ofrezca (o se rechace en el nucleo) cuando la linea reescrita realmente pase a ser hija de la entrada anterior inmediata
awaiting: user response

## Tests

### 1. Decidir la intencion de la accion 'Hacer subtarea de la anterior' (WR-01 de 02-REVIEW.md) cuando la entrada anterior no esta en el nivel 0, o cuando la entrada indentada anterior no tiene padre
expected: O bien (a) se confirma la lectura literal de ADR-117 / 03 §3.9 ('exactamente un nivel', se ofrece si hay una entrada anterior en su dia) y se registra en un ADR junto con tests que fijen el padre resultante, o bien (b) se acuerda que la accion solo se ofrezca (o se rechace en el nucleo) cuando la linea reescrita realmente pase a ser hija de la entrada anterior inmediata
result: [pending]

### 2. Resolver la redaccion pendiente de 'fixture real' en testing.md, 03 §3.1/§7 y ADR-027 / ADR-079 frente a ADR-119 (copia despersonalizada)
expected: Los textos de spec describen el fixture real tal como es hoy (copia despersonalizada con estructura identica), o el usuario confirma que ADR-119 lo matiza suficientemente
result: [pending]

## Summary

total: 2
passed: 0
issues: 0
pending: 2
skipped: 0
blocked: 0

## Gaps
