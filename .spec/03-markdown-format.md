# 03 — Formato markdown, parser y writer

## 1. Propósito
Define con exactitud qué líneas del archivo entiende la app (años, días, tareas, subtareas, notas y tags), cómo las interpreta, cómo detecta las que tienen formato incorrecto, cómo las modifica y dónde inserta entradas nuevas. Todo con una garantía: **nada fuera de las líneas afectadas cambia nunca**.

## 2. Alcance
### Incluye
- Modelo del archivo como lista de líneas.
- Gramática de headings de año y día, tareas, notas, jerarquía (subtareas y subnotas) y tags.
- Detección de **formato incorrecto** (indentación, headings de fecha inválidos) y su corrección.
- Líneas opacas y su preservación.
- Reglas del writer: cambiar estado, editar, borrar, convertir nota en tarea, corregir formato, insertar entradas y copiar al migrar.
- Finales de línea y codificación.
- Ejemplos de entrada y salida, y casos límite.

### No incluye
- E/S física, atomicidad y conflictos: [04-file-sync.md](04-file-sync.md).
- Presentación visual: [05-views.md](05-views.md) y [01-design.md](01-design.md).
- Estado "agendada": **fuera de alcance** (ADR-029).
- Fechas o metadatos en la línea (`📅 …`): fuera de alcance (ADR-014).

## 3. Comportamiento detallado

### 3.1 Principio rector: el archivo es intocable salvo la línea afectada
- El archivo se lee y se trata como **lista de líneas**.
- Una acción solo puede **modificar**, **insertar** o **borrar** (si el usuario lo pide) líneas concretas. Todo lo demás se copia **byte a byte**: espacios y tabs iniciales y finales, emojis, `==resaltados==`, notas, líneas en blanco, líneas desconocidas y separadores de línea.
- **Nunca** se regenera el archivo desde el modelo.
- **La app no corrige nada por su cuenta.** Las líneas con formato incorrecto solo se reescriben cuando el usuario pulsa "corregir" (§3.9).
- Test obligatorio: leer → escribir sin cambios → archivo idéntico byte a byte ([testing.md](testing.md)).

### 3.2 Clasificación de líneas
Cada línea se clasifica en **uno** de estos tipos, en este orden:

| Tipo | Patrón | Ejemplo |
|---|---|---|
| `YearHeading` | `# ` + año de 4 dígitos | `# 2026` |
| `DayHeading` | `## DD.Mmm.Ddd` **válido** (§3.3) | `## 30.Nov.Lun` |
| `MalformedDayHeading` | `## ` + algo con forma de fecha (día de 1 o 2 dígitos y dos partes no vacías separadas por puntos, mes numérico incluido; ADR-115), con a lo sumo espacios o tabs al final, que **no** es válido. Cualquier otro texto final lo hace línea opaca | `## 1.Dic.Mar`, `## 27.Nov.Lun` (en 2026), `## 30.nov.lun`, `## 17.09.Mie` |
| `Task` | indentación válida + `- [` + **un** carácter + `]` + texto (espacio opcional, texto puede estar vacío) | `- [ ] Comprar pan` |
| `Note` | indentación válida + `- ` + texto que no encaja como tarea | `- Posibles regalos…` |
| `MalformedEntry` | Lo mismo que `Task` o `Note`, pero con **indentación no válida** (§3.5) | ` - [ ] tarea` (1 espacio) |
| `OpaqueLine` | Cualquier otra línea: en blanco, `==SECCION==`, prosa, otros `##`, otras viñetas (`*`, `+`)… | `==PSICOLOGA==` |

- Las líneas opacas **no se muestran** y **se preservan siempre**.
- `==SECCION==` ya no se usa como agrupador (ADR-013); es una línea opaca.
- Los `==resaltados==` dentro del texto de una entrada son parte de su texto.
- Las `Malformed*` **se muestran con aviso de formato incorrecto** y ofrecen **corregir** (§3.9).

### 3.3 Fechas
- `# AAAA` marca un año. `## DD.Mmm.Ddd` marca un día del año del `# AAAA` más cercano por encima.
- Abreviaturas fijas, **sin acentos**, con la primera letra en mayúscula:
  - Días: `Lun Mar Mie Jue Vie Sab Dom`
  - Meses: `Ene Feb Mar Abr May Jun Jul Ago Sep Oct Nov Dic`
- `DD` **siempre con dos dígitos** (`01`–`31`). `## 1.Dic.Mar` es un heading **mal formado** (ADR-033).
- **El día de la semana debe corresponder a la fecha.** Si no corresponde (p. ej. `## 27.Nov.Lun` en 2026, que fue viernes), el heading es **inválido** (`MalformedDayHeading`) (ADR-033).
- La fecha debe existir (no vale `## 31.Feb.…`).
- Las fechas **más recientes van arriba** (años y días en orden descendente).
- **Fecha original** de una entrada = el `DayHeading` **válido** más cercano por encima (con su año). Las entradas bajo un heading mal formado pertenecen al último heading válido de arriba. Si no hay ninguno, la entrada **no se muestra** (ADR-034).
- **Headings duplicados** (dos válidos para la misma fecha): ambos son válidos para leer; **las inserciones van al primero** (el de más arriba).

### 3.4 Tareas y estados
- Gramática: indentación + `- [` + carácter de estado + `]` + espacio opcional + texto (puede estar vacío).
  - `- [ ]` sin texto → tarea con texto vacío (se muestra y se puede editar) (ADR-035).
  - `- [ ]texto` sin espacio → tarea con texto `texto` (ADR-035).
- Estados:

| Carácter | Estado | `TaskState` | Acciones |
|---|---|---|---|
| ` ` (espacio) | Pendiente | `PENDING` | todas |
| `x` | Hecha | `DONE` | todas |
| `>` | Migrada | `MIGRATED` | todas |
| `-` | Cancelada | `CANCELLED` | todas |
| `/` | Cancelada (equivalente a `-`) | `CANCELLED` | todas |
| cualquier otro (`X`, `?`, `!`…) | Desconocido | `UNKNOWN` | todas: icono genérico; para las acciones se trata como pendiente (ADR-081) |

- Al cancelar, la app escribe **`-`**. Una `[/]` existente se lee como cancelada y se respeta; solo cambia si el usuario cambia su estado.
- El writer cambia **solo el carácter de estado**, en su posición exacta; el resto de la línea queda intacto.
- `[X]` en mayúscula **no** equivale a `[x]`: es `UNKNOWN` (ADR-030).
- Una tarea `UNKNOWN` aparece en Pendientes, se puede editar y **sí se puede cambiar de estado** con los mismos gestos que una pendiente (ADR-081). Al cambiarla, la app escribe el carácter del estado nuevo (`x`, `>` o `-`).

### 3.5 Indentación y jerarquía
- **Unidad de indentación válida:** **un tab** o **4 espacios** por nivel (ADR-031, ADR-082).
- Indentación **válida** = 0 niveles, o un número entero de unidades del mismo tipo (solo tabs o solo bloques de 4 espacios).
- Indentación **no válida** (p. ej. ` - [ ]` con un espacio, número de espacios que no es múltiplo de N, mezcla de tabs y espacios) → `MalformedEntry` (§3.9).
- **Jerarquía:** una entrada indentada (tarea **o nota**) es **hija** de la entrada anterior más cercana (tarea o nota) con **menor** indentación (ADR-036).
  - Una tarea puede tener subtareas y subnotas; una nota puede tener hijas.
- **Cortes de la jerarquía:** un `# AAAA` o un `## DD.Mmm.Ddd` válido cierra todos los padres abiertos; una entrada indentada justo después queda sin padre y cuenta como de primer nivel de su día. Una `MalformedDayHeading` y las líneas opacas no cortan la jerarquía (ADR-110).
- **`MalformedEntry` fuera de la jerarquía:** no es padre ni hija y no corta la de las entradas que la rodean (ADR-112).
- **Arrastre:** al completar o cancelar un padre, todos sus descendientes (a cualquier profundidad) pendientes o desconocidos toman el mismo estado; las demás no cambian. Revertir el padre solo cambia el padre (ADR-089, ADR-111).
- El parser admite **cualquier profundidad** (el archivo se edita en nvim), pero desde la app solo se crea **un nivel** de hijos (ADR-037, [07](07-create-entries.md)).

### 3.6 Notas
- **Nota:** `- texto` sin checkbox, con tag opcional. No es interactiva como tarea ([08-notes.md](08-notes.md)).

### 3.7 Tags
- **Sintaxis:** uno o **varios** prefijos al inicio del texto, cada uno con la forma `$NOMBRE:` seguido de **un espacio obligatorio** (ADR-032).
  - `- [ ] $PSICO: Tarea 1 de psico` → tags `[PSICO]`, texto `Tarea 1 de psico`.
  - `- $NAVIDAD: Posibles regalos son...` → tags `[NAVIDAD]`.
  - `- [ ] $CASA: $URGENTE: Pagar luz` → tags `[CASA, URGENTE]`, texto `Pagar luz`.
  - `$PSICO:texto` (sin espacio) **no** es tag; es parte del texto.
  - `$` en medio del texto (`Pagar $200`) no es tag.
- **Caracteres del nombre:** solo letras inglesas (`A–Z`, sin acentos ni `Ñ`), dígitos y `_` (ADR-085). Un `$` seguido de otros caracteres no es tag y queda como texto.
- **Mayúsculas:** los tags se tratan **sin distinguir mayúsculas y minúsculas** al leer, y **siempre se muestran en MAYÚSCULAS**. La app **escribe siempre en MAYÚSCULAS** (al crear o editar). Una línea existente con tag en minúsculas **no se reescribe** por su cuenta (§3.1); se normaliza solo si el usuario la edita.
- **Herencia:** una entrada hija hereda los tags de su padre. Sus tags efectivos son la **unión** de los propios y los heredados (para filtrar y agrupar) (ADR-085). No se escribe nada en el archivo por esto.
- El tag forma parte del texto de la línea: al cambiar el estado, no se toca.

### 3.8 Inserción
Formato de la línea nueva: tarea `- [ ] texto`, nota `- texto`, con tags opcionales `- [ ] $TAG: texto`. Separador de línea según §3.10.

**Algoritmo general** para insertar bajo una **fecha destino** D (al crear entradas, D = **hoy** en el momento de confirmar; al migrar, ver §3.8.1):
1. Buscar el **primer** `DayHeading` válido de D.
2. **Si existe:** insertar la línea después de la **última línea no vacía** de esa sección (la sección termina en la siguiente línea que empiece por `# ` o `## `, sea un heading válido, uno mal formado u otro `##` como `## Notas`; ADR-129). Las líneas en blanco intermedias de la sección no cuentan como fin, y una línea con solo espacios o tabs cuenta como en blanco (ADR-038, ADR-130).
3. **Si no existe, pero sí el `# AAAA` del año de D:** crear `## DD.Mmm.Ddd` recorriendo ese año de arriba abajo y poniendo el bloque **justo antes del primer `DayHeading` válido** con fecha anterior a D; si no hay ninguno, **al final de ese año**. Los `MalformedDayHeading` y las líneas opacas se saltan para ordenar, aunque su fecha se pueda leer (ADR-128). Formato de bloque (ADR-039):
   - Una línea en blanco **antes** del heading, solo si la línea de arriba no está en blanco; con dos o más en blanco encima, el bloque va después de todas ellas, justo antes del siguiente heading (ADR-130, a).
   - El heading, e **inmediatamente debajo** la entrada (sin línea en blanco entre ambos).
   - Una línea en blanco **después** del bloque, antes del siguiente heading; si el bloque queda al final del archivo, no se añade ninguna (ADR-130, b).
   - Si esas líneas en blanco ya existen, se reutilizan (no se duplican ni se borran líneas); también las líneas en blanco finales del archivo (ADR-130, e).
4. **Si no existe el año:** crear `# AAAA` **justo antes del primer `# AAAA` con año menor** que el de D, para mantener el orden descendente; si no hay ninguno menor, o el archivo no tiene ningún `# AAAA`, va **al final del contenido existente**, reutilizando o añadiendo la línea en blanco previa (ADR-132). El contenido sin fecha al inicio del archivo (p. ej. `TAGS: #bujo`) **se queda arriba** (ADR-040). Luego se crea el día como en el paso 3. Un archivo vacío da `# AAAA`, una línea en blanco, `## DD.Mmm.Ddd` y la entrada, con separadores LF y salto final (ADR-130, d).
5. **Heading de D mal formado:** si existe un heading que parece ser de D pero es inválido, no se usa; se crea el correcto según los pasos 3 y 4. El mal formado se queda como está (con su aviso).

**Subtarea o subnota** (desde la app, un solo nivel): se inserta **justo después de la última línea de entrada descendiente del padre** (hija o nieta, a cualquier profundidad; las líneas opacas o en blanco posteriores quedan debajo; sin descendientes, justo después del padre), con **una unidad** de indentación más que el padre (ADR-127). La unidad es la **dominante en el archivo** (tab o 4 espacios); si el archivo no tiene ninguna indentación, **tab** (ADR-082).

#### 3.8.1 Copia al migrar
Al migrar una tarea (ADR-041, [06](06-task-actions.md)):
1. La línea original cambia `[ ]` → `[>]`.
2. Sus **descendientes no completados** (pendientes o desconocidos), **a cualquier profundidad**, también cambian a `[>]` y **se copian junto con el padre**, aunque un ancestro intermedio esté hecho o cancelado: ese ancestro no se copia y queda como está (ADR-042, ADR-119). Se copian también, sin cambiar su texto ni las originales, las **notas hijas** de la tarea y las notas (con sus subnotas) de las subtareas copiadas; las notas bajo una subtarea hecha o cancelada no se copian (ADR-120). Las subtareas hechas y canceladas no se copian y quedan como están.
3. Bajo la fecha destino se inserta `- [ ] ` + texto original (con tags) y, debajo, las subtareas copiadas como `- [ ] …` y las notas hijas, conservando su indentación relativa: cada descendiente cuelga de su ancestro copiado más cercano, con la indentación recalculada respecto a él y con la misma unidad (tab o 4 espacios) de su línea original (ADR-119).
4. **Fecha destino = mañana**: el día siguiente a **hoy**, sea cual sea la fecha de la tarea (ADR-041). Ejemplo: el 1 de diciembre, una tarea del 25 de noviembre se migra al **2 de diciembre**. En el ritual de la mañana, las pendientes de ayer también van a mañana.
5. Si se migra una tarea que ya es de mañana, la copia va al mismo día (el siguiente a hoy), después de la original; §3.9.1 encuentra esa copia del mismo día (ADR-123).
6. Una subtarea se puede migrar por sí sola: ella y sus descendientes pendientes pasan a `[>]` y la copia (con sus ramas y notas según los puntos 2 y 3) se inserta como entrada de **primer nivel** bajo mañana (ADR-122).

### 3.9 Formato incorrecto y corrección
- **`MalformedEntry`** (indentación no válida): se muestra en su lista con aviso de **formato incorrecto** y una acción **corregir** con dos opciones (ADR-083):
  - **Pasar a nivel superior:** quita la indentación.
  - **Hacer subtarea de la anterior:** exactamente una unidad de indentación (nivel 1), la unidad dominante del archivo: tab o 4 espacios según cuál tenga más líneas de entradas indentadas válidas; con empate o sin ninguna, tab. No se ofrece si la entrada no tiene una tarea o nota anterior en su día (ADR-117).
  Solo se reescribe esa línea. También aparece en el `Banner` de problemas de formato.
- **`MalformedDayHeading`** (día de un dígito, mes numérico, día de la semana incorrecto, mayúsculas o acentos incorrectos, fecha inexistente): se muestra un aviso con una acción **corregir**, que reescribe solo esa línea en formato `## DD.Mmm.Ddd`. Por defecto, la corrección **recalcula el día de la semana** a partir de `DD.Mmm` y el año, y **el usuario la confirma** antes de escribir. Un mes numérico de 1 a 12 pasa a su abreviatura (`## 17.09.Mie` → `## 17.Sep.Jue`). No hay corrección si el mes no se lee (p. ej. `Oc` o `13`) o la fecha no existe; el aviso se mantiene (ADR-115). El aviso aparece como un **`Banner` discreto arriba** de la lista ("Hay N problemas de formato"), que abre una lista con cada problema y su botón **corregir** (ADR-083). El botón corrige la línea de la lista que se tocó, con el modelo de esa misma lista, aunque el archivo cambie entre que se dibujó y el toque (ADR-257 (a), [06](06-task-actions.md) §3.4).
- **Corregir todo** (ADR-210): la lista de problemas ofrece este botón cuando al menos un problema tiene corrección. Cada `MalformedEntry` recibe «Hacer subtarea de la anterior» cuando está disponible (ADR-117) y si no «Pasar a nivel superior»; la disponibilidad se juzga de arriba abajo del archivo, como si el usuario corrigiera los problemas uno por uno desde arriba. Cada `MalformedDayHeading` recibe la corrección por defecto. El usuario ve la lista de cambios y confirma una sola vez. Es una sola escritura verificada y de todo o nada ([04](04-file-sync.md) §3.5), sin «Deshacer». Los problemas sin corrección (ADR-115) se quedan con su aviso. Solo cambian las líneas corregidas.
- Si cualquier corrección de la lista se descarta (aviso con «Ver qué pasó»): «Corregir todo», la corrección de un encabezado, «Pasar a nivel superior» o «Hacer subtarea de la anterior», la lista «Problemas de formato» se cierra para que el aviso sea visible (ADR-221, ampliada por ADR-232; [14](14-foldable-layout.md) §6). Implementado en la fase 5.1 (plan 05.1-02, `FormatFixAllTest`).
- La corrección es una edición normal: pasa por la verificación de [04](04-file-sync.md) y no ofrece «Deshacer» ([06](06-task-actions.md) §3.5, ADR-138).

### 3.9.1 Relación entre la original migrada y su copia (ADR-086) [cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe]
Se usa para des-migrar ([06](06-task-actions.md)). Ya **no decide qué se ve en Pendientes**: la `[>]` original no se muestra allí, aunque su copia siga pendiente; se ve en Migradas y solo como fila de contexto de un hijo pendiente ([05](05-views.md) §3.1; D-06, ADR-264).
- La **copia** de una `[>]` del día d es la tarea de primer nivel, en cualquier estado y bajo un heading válido, con **el mismo texto exacto (tags incluidos)** en un día **posterior** a d, o en d **después de la original**; entre varias, la de fecha más temprana y, con la misma fecha, la primera del archivo (ADR-086, ADR-116, ADR-123).
- Si no se encuentra ninguna (p. ej. migrada a mano en nvim sin copia), la original no tiene copia.
- La relación se deduce siempre del archivo; no se guarda en ningún otro sitio.

### 3.10 Finales de línea y codificación (ADR-043)
- Las líneas existentes conservan su separador exacto (LF, CRLF o mezclado) y la presencia o ausencia de salto de línea final.
- Las líneas **nuevas** usan el separador **dominante** del archivo; con empate entre LF y CRLF, o si el archivo no tiene saltos de línea, LF (ADR-131).
- Si se inserta después de la última línea y esta no tenía salto final, se añade el separador antes de la línea nueva. El archivo resultante conserva la ausencia de salto final.
- Codificación: **UTF-8** (con BOM preservado si existe). Si el archivo **no es UTF-8 válido**, la app lo abre en **solo lectura**, muestra un error y **no escribe nunca**.
- Revisado con el fixture real (2026-12-04): LF, sin BOM, con salto final y UTF-8 válido; estas reglas no cambian (ADR-108).

### 3.11 Otras modificaciones de una línea
- **Editar** (tareas y notas): se reescribe la línea conservando la indentación y el estado, con forma normalizada `- [c] $TAG: texto` o `- $TAG: texto` (tags en mayúsculas). El texto se normaliza como al crear (saltos de línea a espacio, extremos recortados, `$NOMBRE: ` inicial a tag; ADR-113). Si no cambian ni el texto ni los tags, no se escribe nada. Se rechaza la edición si la línea reescrita se leería con otro tipo, estado, nivel, tags o texto (p. ej. una nota cuyo texto empieza por `[x] `; ADR-114).
- **Convertir nota en tarea:** `- texto` → `- [ ] texto` (se inserta `[ ] ` después de `- `). Conserva la fecha original.
- **Convertir tarea pendiente en nota** (ADR-240): la inversa, `- [ ] texto` → `- texto`: se quita `[ ]` y el espacio que lo sigue, si lo hay (`- [ ]texto` también pasa a `- texto`). Solo tareas `[ ]`. La indentación, las hijas y el resto de la línea quedan igual.
- **Las dos conversiones** (ADR-240): sin cambios de texto ni de tags, solo se inserta o se quita el checkbox y el resto de la línea queda byte a byte igual. Con cambios, la línea se reescribe normalizada como al editar, en la misma y única escritura. Se rechazan, sin escribir, si la línea resultante se leería con otro tipo, estado, nivel, tags o texto (ADR-114): `- [ ] [x] algo` no puede pasar a `- [x] algo`, que sería una tarea hecha. Su inverso restaura la línea original exacta.
- **Borrar:** elimina la línea de la entrada **y las de todos sus hijos** (ADR-084). Las líneas opacas y mal formadas que haya entre ellas se conservan (ADR-109).
- Toda modificación se valida antes de escribir ([04-file-sync.md](04-file-sync.md)).

### 3.12 Ejemplos de entrada y salida
Hoy = **martes 1 de diciembre de 2026** → `## 01.Dic.Mar`. `⇥` representa un tab.

#### 3.12.1 Archivo de entrada
```markdown
TAGS: #bujo

# 2026

## 30.Nov.Lun
- [ ] $PSICO: Tarea 1 de psico
⇥- [ ] Subtarea de psico
⇥- [x] Subtarea hecha
- [x] Comprar pan
==PSICOLOGA==
- Nota libre con ==resaltado== 🎉
⇥- Comentario de la nota
- $NAVIDAD: Posibles regalos son...
 - [ ] Mal indentada
- [/] Cancelada estilo slash

## 27.Nov.Lun
- [?] Estado raro
```
Clasificación:
- `TAGS: #bujo` → opaca.
- `# 2026` → YearHeading.
- `## 30.Nov.Lun` → DayHeading(2026-11-30).
- `- [ ] $PSICO: Tarea 1 de psico` → Task(PENDING, tags=[PSICO]).
- `⇥- [ ] Subtarea de psico` → Task(PENDING), hija; hereda [PSICO].
- `⇥- [x] Subtarea hecha` → Task(DONE), hija.
- `==PSICOLOGA==` → opaca.
- `- Nota libre…` → Note; `⇥- Comentario de la nota` → Note hija de esa nota.
- ` - [ ] Mal indentada` → MalformedEntry (aviso y corregir).
- `- [/] Cancelada estilo slash` → Task(CANCELLED).
- `## 27.Nov.Lun` → MalformedDayHeading (el 27 de noviembre de 2026 es viernes) → aviso y corregir a `## 27.Nov.Vie`.
- `- [?] Estado raro` → Task(UNKNOWN), pertenece al 30 de noviembre (último heading válido por encima); aparece en Pendientes con icono genérico y admite todas las acciones.

#### 3.12.2 Marcar como hecha "Tarea 1 de psico"
```diff
-- [ ] $PSICO: Tarea 1 de psico
-⇥- [ ] Subtarea de psico
+- [x] $PSICO: Tarea 1 de psico
+⇥- [x] Subtarea de psico
```
*(La subtarea pendiente también pasa a hecha (ADR-089, ADR-111); la que ya estaba hecha no cambia.)*

#### 3.12.3 Crear "Pagar luz" (no existe el heading de hoy)
```markdown
# 2026

## 01.Dic.Mar
- [ ] Pagar luz

## 30.Nov.Lun
```

#### 3.12.4 Crear "Llamar al dentista" con tags `salud` y `urgente` (el heading de hoy ya existe)
```diff
 ## 01.Dic.Mar
 - [ ] Pagar luz
+- [ ] $SALUD: $URGENTE: Llamar al dentista
 
 ## 30.Nov.Lun
```

#### 3.12.5 Migrar "Tarea 1 de psico" el 1 de diciembre (destino: mañana, 2 de diciembre, miércoles)
Se asume que ya existe `## 01.Dic.Mar` (de 3.12.3) y que todavía no existe el heading de mañana, así que se crea arriba de hoy:
```diff
 # 2026
 
+## 02.Dic.Mie
+- [ ] $PSICO: Tarea 1 de psico
+⇥- [ ] Subtarea de psico
+
 ## 01.Dic.Mar
 - [ ] Pagar luz
 
 ## 30.Nov.Lun
-- [ ] $PSICO: Tarea 1 de psico
-⇥- [ ] Subtarea de psico
+- [>] $PSICO: Tarea 1 de psico
+⇥- [>] Subtarea de psico
 ⇥- [x] Subtarea hecha
```
*(La subtarea hecha no se copia.)*

#### 3.12.6 Convertir la nota de Navidad en tarea
```diff
-- $NAVIDAD: Posibles regalos son...
+- [ ] $NAVIDAD: Posibles regalos son...
```
El camino inverso (convertir la tarea pendiente en nota) es el mismo diff al revés.

#### 3.12.7 Primer día de 2027 (viernes 1 de enero), con `TAGS:` al inicio
```markdown
TAGS: #bujo

# 2027

## 01.Ene.Vie
- [ ] Primera tarea

# 2026
…
```

## 4. UI e interacción
Capa sin UI. La representación de cada tipo (incluido el aviso de formato incorrecto) está en [01-design.md](01-design.md) y [05-views.md](05-views.md).

## 5. Datos y dependencias
- Entrada: bytes del archivo ([04](04-file-sync.md)).
- Salida: modelo (`List<Line>` + entradas: `Task`, `Note`, `MalformedEntry`, `DayHeading`, `MalformedDayHeading`, `YearHeading`, tags) y ediciones (`ReplaceStateChar`, `ReplaceLine`, `InsertLines`, `DeleteLines`).
- Lo usan: [05](05-views.md), [06](06-task-actions.md), [07](07-create-entries.md), [08](08-notes.md), [09](09-tags.md), [10](10-migration-ritual.md), [11](11-quick-entry.md) y [12](12-widget.md).
- Módulo puro `core` ([02](02-architecture.md)), testeable en JVM.

## 6. Casos límite y manejo de errores
| Caso | Comportamiento esperado |
|---|---|
| Archivo vacío | Sin entradas. La primera inserción crea `# AAAA` y `## DD.Mmm.Ddd`. |
| Contenido antes del primer `# AAAA` | Opaco y preservado; las entradas que haya ahí no se muestran (sin fecha). |
| Heading de fecha inválido (un dígito, día de la semana incorrecto, acentos, fecha inexistente) | `MalformedDayHeading`: aviso y corregir; sus entradas pertenecen al último válido de arriba. |
| Otro `##` sin forma de fecha | Opaco. |
| `==SECCION==` | Opaca; no cambia la fecha de las entradas. |
| Indentación no válida | `MalformedEntry`: se muestra con aviso y corregir. |
| `[X]`, `[?]`, etc. | `UNKNOWN`: icono genérico; en Pendientes; acciones como si fuera pendiente. |
| `$Ñ:` o `$CAFÉ:` | No es tag (solo `A–Z`, dígitos y `_`); queda como texto. |
| `[/]` | Cancelada. |
| `- [ ]` sin texto o `- [ ]texto` | Tarea (texto vacío o `texto`), editable. |
| Tag en minúsculas en el archivo | Se muestra en mayúsculas; no se reescribe salvo que el usuario edite la línea. |
| Espacios o tabs finales, emojis, no ASCII | Se preservan. |
| CRLF, finales mezclados, sin salto final | Se preservan; las líneas nuevas usan el separador dominante. |
| Archivo no UTF-8 | Solo lectura más error. |
| Headings duplicados | Se leen ambos; se inserta en el primero. |
| Hija de una entrada con más de un nivel (creada en nvim) | Se lee y se muestra con su profundidad. |

## 7. Criterios de aceptación
- [x] Cada línea se clasifica en exactamente uno de los tipos de §3.2.
- [x] Ida y vuelta byte a byte con el fixture real y los fixtures sintéticos.
- [x] Cambiar el estado modifica solo el carácter de estado.
- [x] Reconoce `[ ]`, `[x]`, `[>]`, `[-]` y `[/]` (los dos últimos como cancelada); el resto queda como `UNKNOWN`, que admite las mismas acciones que una pendiente.
- [x] Al cancelar escribe `[-]`.
- [x] Indentación válida: tab o bloques de 4 espacios; el resto es `MalformedEntry`.
- [x] Las hijas creadas desde la app usan la unidad dominante del archivo (tab si no hay ninguna).
- [x] Headings con un dígito o con día de la semana incorrecto son `MalformedDayHeading`.
- [x] La acción corregir reescribe solo la línea afectada, previa confirmación; una entrada mal indentada ofrece "nivel superior" o "subtarea de la anterior".
- [x] Jerarquía de tareas y notas; los tags efectivos de una hija son la unión de los suyos y los del padre.
- [x] Tags múltiples con espacio obligatorio; sin distinguir mayúsculas al leer; mayúsculas al mostrar y al escribir.
- [x] Inserción tras la última línea no vacía de la sección de la fecha destino (en el primer heading si hay duplicados).
- [x] Heading nuevo en su posición cronológica, con una línea en blanco antes y después del bloque y la entrada justo debajo del heading.
- [x] Año nuevo justo antes del primer `# AAAA` existente, sin mover el contenido sin fecha.
- [x] Migrar marca `[>]` en la original y en sus subtareas pendientes, y las copia (con sus notas hijas) bajo **mañana**.
- [x] Borrar elimina la entrada y todos sus hijos.
- [x] Convertir una tarea pendiente en nota solo quita su checkbox; una conversión que se leería de otra manera se rechaza sin escribir (ADR-240, fase 5.1). (`EntryEditTest.aPendingTaskBecomesANoteAndOnlyItsCheckboxGoes`, `convertTaskLeavesItsChildrenAndTheLinesAmongThem` y `aTaskThatWouldReadAsAnotherTaskIsNotConverted`; `RepositoryDiffTest.convertTaskToNoteChangesOnlyThatLine`; `RealFixtureSweepTest`)
- [x] La relación original–copia se deduce según §3.9.1.
- [x] Las líneas nuevas usan el separador dominante; un archivo no UTF-8 queda en solo lectura.
- [x] «Corregir todo» corrige de una vez todos los problemas que tienen corrección, tras una sola confirmación, y solo cambian esas líneas (ADR-210).

## 8. Preguntas abiertas
- **Des-migrar y descendientes migrados por su cuenta:** des-migrar devuelve a `[ ]` todas las `[>]` descendientes de la original, también una subtarea migrada sola antes (§3.8.1 punto 6) o que ya era `[>]` antes de migrar; en ese último caso la copia ya no coincide con el bloque esperado y se conserva con aviso (ADR-121). ¿Debe revertirse solo lo que migró esa misma acción? (OQ6)
- **Tarea con fecha posterior a mañana:** su copia va a mañana, antes que la original, así que §3.9.1 no la encuentra y des-migrar solo revierte la original. La respuesta a OQ1 hablaba de una tarea fechada «mañana o más tarde» cuya copia va al mismo día, pero §3.8.1 punto 4 manda siempre a mañana; el código sigue el punto 4. ¿Debe la copia ir al mismo día en ese caso?
- **Tarea escrita dos veces el mismo día:** con ADR-123, una tarea idéntica de primer nivel escrita después de una `[>]` el mismo día se toma como su copia antes que la copia real de un día posterior, y des-migrar puede borrarla si es idéntica al bloque esperado. ¿Es aceptable?
- **Migrar con el día destino ya con una línea idéntica:** migrar inserta una copia más (no fusiona) y §3.9.1 toma como copia la más temprana, que puede ser la línea que ya existía; al des-migrar se borra esa. ¿Debe fusionarse o contarse como copia la recién insertada?

## 9. Estado
- **Estado:** Implementado (la conversión de ADR-240, en la fase 5.1); los cambios de la fase 06.1 (ADR-264), en Borrador hasta que el usuario los apruebe (§3.9.1: la relación original–copia sirve para des-migrar, ya no para decidir qué se ve en Pendientes)
- **Última actualización:** 2026-12-15
