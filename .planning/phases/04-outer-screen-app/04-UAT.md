---
status: testing
phase: 04-outer-screen-app
source: [04-VERIFICATION.md]
started: 2026-12-05T23:30:00Z
updated: 2026-12-05T23:30:00Z
---

## Current Test

number: 1
name: Tacto y scroll sobre una copia real de ~1.000 líneas (cristal, muelles, hápticos, rubber-band)
expected: |
  El cristal desenfoca la lista bajo riel, «+», menú, sheets y aviso; los hápticos de marcar, umbral de swipe y migrar suenan una vez cada uno; el scroll es fluido; las filas no saltan tras escribir.
awaiting: user response

## Tests

### 1. Tacto y scroll sobre una copia real de ~1.000 líneas (cristal, muelles, hápticos, rubber-band)
expected: El cristal desenfoca la lista bajo riel, «+», menú, sheets y aviso; los hápticos de marcar, umbral de swipe y migrar suenan una vez cada uno; el scroll es fluido; las filas no saltan tras escribir.
result: [pending]

### 2. Temas claro/oscuro/automático, fallback sin blur y fuente al 200 %
expected: Texto legible en cada superficie de cristal; con 200 % el riel, «+» y el aviso conservan destinos de 48 dp y nada se solapa con el círculo de la fila.
result: [pending]

### 3. «Quitar animaciones» de Samsung
expected: Menú, swipe y sheet pasan a fundidos cortos sin rebote; si el ajuste de Samsung no cambia el animator scale, reportarlo.
result: [pending]

### 4. Primer uso y picker tras desinstalar
expected: «Conceder acceso» habilita el paso 2 solo tras conceder; un .md abre en Pendientes; .txt y Drive muestran sus mensajes; cancelar conserva el archivo; revocar y volver muestra «Falta el acceso a los archivos».
result: [pending]

### 5. Syncthing real y nombres de conflicto
expected: Una edición hecha en nvim y sincronizada aparece con la app abierta sin reiniciar y conserva pantalla/scroll; el banner lista dos nombres .sync-conflict largos en varias líneas sin tapar la primera fila.
result: [pending]

### 6. SC-04: una semana de uso normal
expected: Ningún archivo .sync-conflict atribuible a dotmark tras una semana de uso.
result: [pending]

### 7. Aviso (notice) bajo el scrim de un sheet y dial de hora neutro
expected: El aviso de «Deshacer» queda por debajo del scrim mientras hay un sheet abierto y el selector de hora es legible con los roles neutros.
result: [pending]

### 8. Requisitos cuyo texto nombra vibración/animación: ACT-01, CRE-01, RIT-01
expected: Vibración + animación de marcar (ACT-01); la entrada nueva aparece con animación (CRE-01); la tarjeta siguiente del ritual entra con animación y háptico (RIT-01).
result: [pending]

### 9. Pasada con TalkBack en el Fold (WR-07, WR-08, WR-10, ADR-180)
expected: Las acciones Migrar/Cancelar/Desmigrar/Descancelar aparecen en el menú de acciones de cada fila; los avisos y banners se anuncian; con un sheet, el menú o el panel abiertos, TalkBack no llega a la lista de atrás, anuncia el título del panel y el scrim se lee «Cerrar»; cada fila dice su estado (Pendiente, Hecha, Migrada, Cancelada, Desconocido); el stepper dice «Reducir/Aumentar terminadas recientes».
result: [pending]

## Summary

total: 9
passed: 0
issues: 0
pending: 9
skipped: 0
blocked: 0

## Gaps
