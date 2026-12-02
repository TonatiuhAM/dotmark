# Investigación de vidrio y movimiento

> Investigación obligatoria de [01-design.md](../01-design.md) §8.1 (ADR-068, ADR-098). Los valores que dependen del dispositivo o del gusto del usuario figuran como `POR_MEDIR` (se rellenan con las mediciones del Z Fold 8) o `POR_DECIDIR` (se rellenan con las elecciones del usuario en la sesión). Ningún número de esos huecos está inventado.

## 1. Propósito y método
Este documento reúne la investigación que exige [01-design.md](../01-design.md) §8.1 (ADR-068) antes de fijar los tokens de vidrio, espaciado, tipografía, springs y hápticos. Se hace al empezar el proyecto (ADR-098): es la Fase 0 del [roadmap](../roadmap.md), que en `.planning` corresponde a la Fase 1.

**Fuentes**
- Apple, WWDC25: "Meet Liquid Glass" (sesión 219) y "Applying Liquid Glass to custom views" (documentación de SwiftUI). Las citas cortas de Apple se dejan en inglés, entre comillas.
- Haze 1.7.2: código fuente, `HazeDefaults`, `docs/usage.md`, `docs/platforms.md`, `docs/performance.md` y `CHANGELOG.md` del repositorio de Haze.
- Fuentes de AndroidX y páginas de referencia de Android: `GraphicsLayer`, `RenderEffect`, `Modifier.blur`, `SpringSimulation`, `OverscrollEffect`, `HapticFeedbackConstants`, `HapticFeedbackConstantsCompat`, `HapticFeedbackType`.
- Documentación de Apple sobre `Spring`, `Animation.smooth`, `Animation.snappy` y `Animation.bouncy`.

**Evidencia**
- Investigación de gabinete (esta sección y las §2 a §5).
- Un *spike* desechable en `spike-glass/`, medido y usado en el **Samsung Galaxy Z Fold 8 modelo ancho (no el Ultra)**, en las dos pantallas (D-01, D-02, D-04). El *spike* se borra tras aprobar los tokens; sus números viven solo en este documento (D-05).
- Las elecciones de gusto (springs, hápticos, overscroll, ruido, borde) son del usuario (D-04); aquí figuran como `POR_DECIDIR` hasta la sesión.

**Alcance de la refracción:** solo se documenta, no se prototipa y no genera tokens (D-13).

**Convenciones:** el texto es español; los nombres de API y constantes van en inglés dentro de comillas invertidas; los números usan coma decimal.

## 2. Comportamiento de Liquid Glass
Fuente: WWDC25 sesión 219 y "Applying Liquid Glass to custom views". Cada subapartado cierra con la decisión para dotmark.

### 2.1 Lente y refracción
- Apple: "this new set of materials dynamically bends, shapes, and concentrates light in real time". El material no solo difumina: curva la luz del fondo cerca del borde de la forma, como una lente.
- **Decisión en dotmark:** la refracción se documenta, no se implementa (D-13) y **no tiene token**. Una versión con un `RuntimeShader` de AGSL desplazaría las muestras del fondo cerca del borde de cada superficie. Su coste: una pasada de shader a resolución completa por superficie, y `RuntimeShader` exige API 33 o superior (minSdk del proyecto: 31, ADR-004). Es lo que hace `haze-glass` en Haze 2.x, que a su vez necesita Kotlin 2.4 y Compose 1.12, es decir, una subida de toolchain y volver sobre ADR-022 (que fija vidrio esmerilado). Queda como opción futura detrás de `GlassBackend` (ADR-076).

### 2.2 Brillos especulares
- Apple: "Light sources inside of this environment shine on the material producing highlights that respond to geometry". El borde de la forma recibe un brillo que depende de su curvatura.
- **Decisión en dotmark (D-11):** borde de brillo especular estático: un trazo fino con degradado, más intenso en el borde superior y que se desvanece al rodear las esquinas. Sin respuesta al movimiento ni al giroscopio. Candidatos de implementación: degradado vertical y degradado de barrido (comparar en la sesión).

### 2.3 Transformación entre controles (morphing y materialización)
- Apple: "Liquid Glass dynamically morphs between the controls"; los objetos "materialize in and out by gradually modulating the light bending and lensing".
- **Decisión en dotmark:** sin lente no se puede reproducir la materialización tal cual. Se aproxima con escala, opacidad y desplazamiento desde el elemento de origen con springs, tal como ya dice [01-design.md](../01-design.md) §8 para hojas, menú de pantallas y menús.

### 2.4 Adaptación al fondo
- Apple: el material puede "independently switch between light and dark" y su sombra aumenta de opacidad cuando está sobre texto.
- **Decisión en dotmark:** se aproxima con un tinte propio de cada tema (tablas `glass.tint.dark` y `glass.tint.light`). No se propone una sombra que reaccione al texto de debajo: no está en el spec.

### 2.5 Interacción al tocar
- Apple: el vidrio "responds to interaction by instantly flexing and energizing with light" y "illuminates from within as a form of feedback" (el modificador `.interactive()` da esas reacciones a los botones estándar).
- **Decisión en dotmark (D-15):** al pulsar, escala hacia abajo con un spring rápido y brillo del borde y del tinte. Es una propuesta que entra en el spec solo con la aprobación del grupo de movimiento. Valores de partida en la §4.

### 2.6 Variantes Regular y Clear
- Apple: "Regular is the most versatile"; "Clear ... is permanently more transparent".
- **Decisión en dotmark (D-14):** solo una variante de tipo Regular. La legibilidad va primero, aunque se pierda transparencia.

### 2.7 Uso del tinte
- Apple: "Tinting should only be used to bring emphasis to primary elements".
- **Decisión en dotmark:** solo el "+" (botón de acento) lleva el tinte de `accent`. El resto de superficies usan el tinte neutro de superficie del tema.

### 2.8 Contenedores y rendimiento
- Apple (`GlassEffectContainer`): "Creating too many Liquid Glass effect containers ... can degrade performance. Limit the use of Liquid Glass effects onscreen at the same time."
- **Decisión en dotmark:** la pantalla tiene pocas superficies de vidrio a la vez (riel, "+" y, como mucho, una hoja o menú). Las mediciones de la §6 se hacen con esas 2 a 4 superficies simultáneas, no con docenas.

## 3. Vidrio esmerilado en Compose (Haze frente a nativo)

### 3.1 Por qué `Modifier.blur` no sirve como fondo
`Modifier.blur` difumina el contenido del propio composable ("Draws content blurred with the specified radius") y lo renderiza en una capa gráfica aparte. Aplicado al panel de vidrio, difuminaría el panel, no lo que hay detrás. Además se ignora por debajo de API 31 (no afecta aquí: minSdk 31). La variante progresiva (`blurRadiusSpec`) llega en Compose 1.13 y no está disponible con la BOM 2026.02.01 (Compose 1.10.4).

### 3.2 Receta nativa (`RenderEffect`)
El brazo nativo del *spike* hace lo siguiente:
1. La lista que se desplaza se graba en un `GraphicsLayer` de origen (`rememberGraphicsLayer()` más `record`) y se dibuja desde esa capa.
2. Cada superficie de vidrio tiene su propio `GraphicsLayer` con `renderEffect = BlurEffect(...)`, donde dibuja una copia trasladada de la capa de origen (desplazada por la posición de la superficie).
3. Se recorta a la forma redondeada y encima se dibujan tinte, ruido y borde.

Limitaciones que hay que recordar:
- La posición de la superficie se lee en el dibujado a través de un estado, de modo que una superficie que se mueve invalida la capa.
- No se trata la invalidación de `RenderNode` en API 31 y 32 (ver §3.4).
- Es una línea base mínima para medir, no un candidato de producción: la `GlassBackend` real se escribe desde cero en la Fase 8.

### 3.3 Haze 1.7.2
- API: `rememberHazeState()`, `Modifier.hazeSource(state)` en la lista y `Modifier.hazeEffect(state, style)` en cada superficie. Un único `HazeState` compartido.
- Valores por defecto (`HazeDefaults`): blur 20 dp, ruido 0,15, alfa del tinte 0,7 (el tinte es `color.copy(alpha = color.alpha * 0,7)`), modo de mezcla `SrcOver`.
- Precedencia del estilo: lambda del `HazeEffectScope`, luego el argumento `style`, luego `LocalHazeStyle`.
- **Versión fijada: 1.7.2.** Haze 2.0.x y 2.1.0 no son utilizables con este proyecto: sus POM dependen de Kotlin 2.4.20/2.4.21 y de Compose 1.12.x, y el proyecto usa Kotlin 2.2.10 y Compose 1.10.4. Un compilador 2.2.10 no lee los metadatos 2.4.x. La 2.x trae el módulo de vidrio con refracción y borde (`haze-glass`); se anota como opción futura (ver §2.1 y §9).
- La documentación pública de Haze describe la API 2.x (`hazeBlur`, `hazeGlass`); esos nombres no existen en 1.7.2.

### 3.4 API 31 y 32
Dos afirmaciones de Haze están en tensión:
- El KDoc de `HazeDefaults.blurEnabled()` dice que la omisión clave es el nivel de SDK 31.
- `docs/platforms.md` dice que desde Haze 1.6 el blur se reactiva en Android 12 con un mecanismo manual de invalidación previo al dibujado.

**No medido:** el Z Fold 8 no ejecuta API 31/32, así que este documento no afirma nada sobre ese comportamiento más allá de citar ambas frases. La `GlassBackend` de la Fase 8 debe pasar `blurEnabled` de forma explícita, y el respaldo sin blur (tinte sobre fondo opaco) tiene que seguir siendo legible, algo que D-14 ya exige.

### 3.5 Orden de dibujo y estructura
- Ambos brazos dibujan en el mismo orden: **fondo opaco, blur, tinte, ruido, borde**. Si el orden difiere, un tinte afinado en un brazo se ve distinto en el otro; antes de comparar tiempos de frame se comparan capturas lado a lado (paridad visual, clave `glass.parity` de la §7).
- Las superficies de vidrio son **hermanas** de la lista que se desplaza, no hijas. Es necesario para la separación `hazeSource` / `hazeEffect` y porque el overscroll (estiramiento o banda elástica) deforma todo lo que está dentro del nodo desplazable, incluido el vidrio.

### 3.6 Legibilidad (D-14)
Método: luminancia relativa de WCAG 2.x. El tinte se compone con `SrcOver` sobre el fondo difuminado, `composite = a * tinte + (1 - a) * fondo`; el texto es `Text` (`#cdd6f4`) en oscuro y `#4c4f69` en claro; el objetivo es el nivel AA de 4,5:1. Se modelan dos supuestos de fondo:

- **Cota patológica** (fondo uniformemente del peor color; no ocurre con la Base de Mocha, pero acota el peor caso):
  - Oscuro: el tinte `Surface0` necesita alfa 0,80 para llegar a 4,6:1 sobre blanco puro; con 0,70 da 3,4:1 sobre blanco y 4,1:1 sobre una mancha del color del texto. `Mantle` llega a 4,5:1 con 0,70 sobre blanco.
  - Claro: el tinte `Base` de Latte necesita 0,80 para llegar a 4,6:1 sobre `Crust` de Mocha (`#11111b`); con 0,70 da 3,6:1.
- **Fondo ocupado realista** (el blur promedia glifos de texto al 35-50 % de cobertura sobre la base del tema):
  - Oscuro: `Surface0` con 0,50 da 5,0 a 6,2:1; con 0,70 da 6,2 a 7,1:1.
  - Claro: Latte `Base` con 0,50 da 4,8 a 5,4:1.
- **Texto secundario:** `Subtext0` (`#a6adc8`) no llega a 4,5:1 sobre vidrio ni con 0,80 en el caso patológico (3,0 a 3,4:1). La fecha original va en filas de lista, no sobre vidrio; ninguna superficie de vidrio debe llevar contenido solo en `Subtext0` por debajo de 14 sp sin un tinte más alto.
- **Conclusión:** el barrido arranca en 0,72 (oscuro) y 0,80 (claro): cumplen el caso realista con margen y se acercan a la cota patológica. Los valores finales salen de la sesión de aspecto en el dispositivo.

### 3.7 Barridos de partida
Todos los rangos son propuestas de partida (no medidas); el usuario decide en el *spike* (D-12, D-16).

| Token | Barrido | Punto de partida | Motivo |
|---|---|---|---|
| `glass.blur.rail` | 12, 20, 28, 40 dp | 20 dp | Valor por defecto de Haze; las superficies pequeñas difuminan poco fondo. |
| `glass.blur.sheet` | 20, 28, 40 dp | 28 dp | Superficie grande: más fondo que suavizar bajo el texto. |
| `glass.tint.dark` | 0,55 / 0,65 / 0,72 / 0,80 sobre `Surface0` | 0,72 | Legibilidad primero (§3.6). |
| `glass.tint.light` | 0,65 / 0,72 / 0,80 / 0,88 sobre `Base` de Latte | 0,80 | Igual (§3.6). |
| `glass.noise` | 0 / 0,05 / 0,15 | decide el usuario (D-12) | Solo aspecto. |
| `glass.rim.top` | alfa 0,25 a 0,5 | 0,35 | Borde superior más intenso. |
| `glass.rim.side` | alfa 0,06 a 0,15 | 0,10 | Los laterales se desvanecen. |
| `glass.rim.width` | 0,5 o 1 dp | 1 dp | Trazo fino. |
| `glass.rim.style` | degradado vertical o de barrido | degradado vertical | El vertical es la aproximación más barata de "más intenso arriba". |

El borde se prevé con `Modifier.border(width, brush, shape)` y un `Brush.verticalGradient` (blanco intenso arriba, casi transparente hacia el 40-60 % de la altura). Es una suposición a comprobar al compilar el *spike*; si la sobrecarga no existe se dibuja con `drawRoundRect(brush, style = Stroke)`.

### 3.8 Referencia externa de rendimiento
Haze publica un benchmark en un Pixel 6: P90 de 7,5 ms sin blur frente a 9,7 ms con blur (`docs/performance.md`). Es una **referencia externa, no medida en el Z Fold**; no se usa como resultado del dispositivo. Sirve solo para recordar que siempre hace falta el brazo sin blur como línea base.

## 4. Movimiento

## 5. Hápticos

## 6. Mediciones en el dispositivo

### 6.1 Dispositivo y condiciones
| Propiedad | Valor |
|---|---|
| Modelo | POR_MEDIR |
| Android (versión y SDK) | POR_MEDIR |
| One UI | POR_MEDIR |
| Frecuencia de refresco durante las mediciones | POR_MEDIR |
| Pantalla exterior (px, densidad, dp) | POR_MEDIR |
| Pantalla interior (px, densidad, dp) | POR_MEDIR |
| Fluidez de movimientos | POR_MEDIR |
| Ahorro de batería | POR_MEDIR |
| Estado térmico al empezar (exterior) | POR_MEDIR |
| Estado térmico al empezar (interior) | POR_MEDIR |

### 6.2 Método de medición
- Compilación `perf`: no depurable y `profileable` (una compilación de depuración distorsiona los tiempos de Compose). Nada de emulador.
- Brazos (los mismos que usa `spike-glass/scripts/measure.sh`):

  | Brazo | Backend | Radios riel/hoja (dp) | Ruido |
  |---|---|---|---|
  | `base` | sin blur | sin blur | 0 |
  | `haze-def` | Haze 1.7.2 | 20/28 | 0 |
  | `native-def` | `RenderEffect` nativo | 20/28 | 0 |
  | `haze-max` | Haze 1.7.2 | 40/40 | 0,15 |
  | `native-max` | `RenderEffect` nativo | 40/40 | 0,15 |

- 3 corridas por brazo y pantalla, intercaladas entre brazos, con 30 s de reposo entre corridas. 3 s de calentamiento y 20 s de scroll automático (dentro del *spike*, sin `adb shell input`).
- Datos de `adb shell dumpsys gfxinfo <paquete> framestats`, leídos cada 0,5 s y deduplicados por `IntendedVsync`. Se descartan los frames con `Flags` distinto de 0. Tiempo de frame = `FrameCompleted − IntendedVsync`. La estadística agregada de `dumpsys gfxinfo` se usa solo como contraste.
- Una corrida interrumpida se descarta y se repite.
- Regla de empate: si la diferencia de p90 entre Haze y nativo no supera la mayor de sus dispersiones, se informa "sin diferencia medible".
- Condiciones fijas: pantalla encendida y desbloqueada, ahorro de batería apagado, mismo brillo, frecuencia de refresco fija, mismo estado térmico (reposo entre corridas). Si la línea base sin blur ya muestra más del 30 % de frames con jank, la medición no vale (suele indicar una compilación de depuración o una frecuencia mal fijada).
- Perfetto queda como recurso solo si un número necesita explicación.

### 6.3 Resultados
| Pantalla | Brazo | Radios riel/hoja (dp) | Ruido | Corridas | Frames por corrida (mediana) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | % > 1 vsync | GPU p90 (ms) | Janky % (sistema) | Dispersión p90 (ms, mín–máx) | Δ p90 vs base (ms) |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| exterior | base | sin blur | 0 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |
| exterior | haze-def | 20/28 | 0 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |
| exterior | native-def | 20/28 | 0 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |
| exterior | haze-max | 40/40 | 0,15 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |
| exterior | native-max | 40/40 | 0,15 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |
| interior | base | sin blur | 0 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |
| interior | haze-def | 20/28 | 0 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |
| interior | native-def | 20/28 | 0 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |
| interior | haze-max | 40/40 | 0,15 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |
| interior | native-max | 40/40 | 0,15 | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR | POR_MEDIR |

### 6.4 Detalle por corrida
POR_MEDIR

### 6.5 Conclusiones
POR_MEDIR

## 7. Sesión en el dispositivo
El usuario decide por sensación, en las dos pantallas, los valores que no se pueden deducir de un número (D-04, D-08, D-12): springs, desbordamiento al final de la lista, hápticos y aspecto del vidrio. Cada fila registra la elección, lo descartado y notas. Las claves marcadas "(observado)" no son una elección sino algo que se anota al probar.

| Clave | Elección | Alternativas descartadas | Notas |
|---|---|---|---|
| `spring.rail` | POR_DECIDIR | | Riel y "+" al ocultarse y reaparecer. |
| `spring.sheet` | POR_DECIDIR | | Apertura de hojas y menús. |
| `spring.reflow` | POR_DECIDIR | | Recolocación de filas. |
| `spring.press` | POR_DECIDIR | | Respuesta al pulsar. |
| `spring.reduced` | POR_DECIDIR | | Movimiento reducido (D-09). |
| `press.scale` | POR_DECIDIR | | Escala al pulsar. |
| `press.brighten` | POR_DECIDIR | | Subida de brillo del borde y del tinte al pulsar. |
| `motion.overscroll` | POR_DECIDIR | | Estiramiento de Android o banda elástica (D-08). |
| `reduceMotion.systemScale` | POR_DECIDIR | | (observado) Qué escala escribe el interruptor de Samsung. |
| `haptic.check` | POR_DECIDIR | | Marcar. |
| `haptic.swipeThreshold` | POR_DECIDIR | | Umbral del swipe. |
| `haptic.migrate` | POR_DECIDIR | | Migrar. |
| `haptic.ritualDecision` | POR_DECIDIR | | Decisión del ritual. |
| `haptic.silent` | POR_DECIDIR | | (observado) Constantes que no vibran en el dispositivo. |
| `glass.blur.rail` | POR_DECIDIR | | |
| `glass.blur.sheet` | POR_DECIDIR | | |
| `glass.tint.dark` | POR_DECIDIR | | |
| `glass.tint.light` | POR_DECIDIR | | |
| `glass.rim.style` | POR_DECIDIR | | Degradado vertical o de barrido. |
| `glass.rim.top` | POR_DECIDIR | | |
| `glass.rim.side` | POR_DECIDIR | | |
| `glass.rim.width` | POR_DECIDIR | | |
| `glass.noise` | POR_DECIDIR | | D-12. |
| `glass.parity` | POR_DECIDIR | | (observado) Si Haze y nativo se ven iguales con el mismo ajuste. |
| `radius.chip` | POR_DECIDIR | | |
| `radius.row` | POR_DECIDIR | | |
| `radius.surface` | POR_DECIDIR | | |
| `radius.sheet` | POR_DECIDIR | | |
| `comentarios.espaciado` | POR_DECIDIR | | Comentarios libres sobre el espaciado. |
| `comentarios.tipografia` | POR_DECIDIR | | Comentarios libres sobre la tipografía. |

## 8. Tokens resultantes

## 9. Preguntas abiertas
- [ ] ¿Se quiere un háptico al volver por debajo del umbral del swipe (GESTURE_THRESHOLD_DEACTIVATE)? No está en ADR-069, así que no se propone como token.
- [ ] ¿Se revisa ADR-022/ADR-076 cuando el proyecto suba a Kotlin 2.4 para valorar Haze 2.x y su efecto de refracción? No bloquea esta fase.

## 10. Estado
- **Estado:** Borrador
- **Última actualización:** 2026-12-02
