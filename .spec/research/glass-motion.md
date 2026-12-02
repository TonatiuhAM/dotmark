# Investigación de vidrio y movimiento

> Investigación obligatoria de [01-design.md](../01-design.md) §8.1 (ADR-068, ADR-098). Los valores que dependen del dispositivo ya están medidos en el Z Fold 8 (§6); los que dependen del gusto del usuario son las elecciones que hizo en la sesión del dispositivo (§7). Ningún número de esos valores está inventado.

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
- Las elecciones de gusto (springs, hápticos, overscroll, ruido, borde) son del usuario (D-04); aquí figuran las que hizo en la sesión del dispositivo (§7).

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

### 4.1 Springs de iOS
Los tres presets de SwiftUI están definidos por duración y rebote (`duration` y `bounce`), documentados por Apple:
- `.smooth`: duración 0,5 s, bounce 0.
- `.snappy`: duración 0,5 s, bounce 0,15.
- `.bouncy`: duración 0,5 s, bounce 0,30.
- `spring(response:dampingFraction:)` por defecto: response 0,5 y dampingFraction 0,825.

### 4.2 Conversión a Compose (D-06)
Con masa 1:
- `stiffness` (rigidez) = (2π / duración)²
- `dampingRatio` = 1 − bounce (para bounce ≥ 0)
- `response` = duración y `dampingFraction` = `dampingRatio`. Es decir, la formulación "response + dampingFraction" de D-06 y la de duración + bounce de Apple son la misma.

**Comprobación con el ejemplo de Apple:** la página de `Spring` da, para duración 0,5 y bounce 0,3, rigidez 157,9 y amortiguación 17,6. Con la fórmula: rigidez = (2π / 0,5)² = 157,9; amortiguación = 4π · 0,7 / 0,5 = 17,6. Coincide.

El `SpringSimulation` de Compose tiene masa 1 (`naturalFreq = sqrt(stiffness)`, `c = 2 · naturalFreq · dampingRatio`), de modo que la equivalencia es exacta y no una aproximación. El rebase (overshoot) máximo de un spring subamortiguado es exp(−ζπ / √(1−ζ²)).

| Preset / candidata | Duración | Bounce | `dampingRatio` | Rigidez (`stiffness`) | Rebase |
|---|---|---|---|---|---|
| `.smooth` | 0,5 s | 0 | 1,00 | 157,9 | 0 % |
| `.snappy` | 0,5 s | 0,15 | 0,85 | 157,9 | 0,6 % |
| sutil-0,80 | 0,45 s | 0,20 | 0,80 | 195,0 | 1,5 % |
| sutil-0,75 | 0,40 s | 0,25 | 0,75 | 246,7 | 2,8 % |
| `.bouncy` | 0,5 s | 0,30 | 0,70 | 157,9 | 4,6 % |
| pulsación A | 0,20 s | 0,10 | 0,90 | 987,0 | 0,2 % |
| pulsación B | 0,15 s | 0,15 | 0,85 | 1754,6 | 0,6 % |
| pulsación C | 0,25 s | 0,10 | 0,90 | 631,7 | 0,2 % |
| reducido A | 0,30 s | 0 | 1,00 | 438,6 | 0 % |
| reducido B | 0,35 s | 0 | 1,00 | 322,3 | 0 % |

Referencia: el `spring()` heredado (response 0,5, dampingFraction 0,825) rebasa alrededor de un 1,0 %.

### 4.3 "Bouncy" (D-07 frente a ADR-065)
- ADR-065 y [01-design.md](../01-design.md) §8 dicen que el riel usa un spring **bouncy**; D-07 pide un rebase sutil "como `.snappy`".
- `.snappy` de iOS rebasa solo un 0,6 %, casi invisible; `.bouncy` rebasa un 4,6 %. "Sutil pero visible" cae entre ambos.
- El *spike* muestra ζ 0,70, 0,75, 0,80 y 0,85 lado a lado y el usuario elige. Esto se anota como pregunta de redacción, no como contradicción: **si la elección cae en ζ 0,85, el ADR de springs debe aclarar que "bouncy" de §8 designa ese valor** (aclaración de texto, que se presenta para aprobación, regla 3 de CLAUDE.md).

### 4.4 Constantes de Compose y por qué los tokens son números explícitos
`StiffnessMedium` 1500, `StiffnessMediumLow` 400, `StiffnessLow` 200 y `StiffnessVeryLow` 50; `DampingRatioNoBouncy` 1,0, `DampingRatioLowBouncy` 0,75, `DampingRatioMediumBouncy` 0,5 y `DampingRatioHighBouncy` 0,2. La rigidez 157,9 de los presets de iOS queda entre `StiffnessLow` y `StiffnessVeryLow`, así que los tokens son **números explícitos** y no constantes de Compose. El comportamiento del spring es lineal: el mismo par (ζ, k) da el mismo tiempo sea cual sea el rango animado, pero el umbral de visibilidad (`visibilityThreshold`, por defecto `Spring.DefaultDisplacementThreshold` = 0,01) lo termina antes en rangos pequeños.

### 4.5 Overscroll (D-08)
| | Estiramiento de Android | Banda elástica (iOS) |
|---|---|---|
| Implementación | Efecto por defecto de Compose en API 31+; cero código. | `OverscrollEffect` propio (`applyToScroll`, `applyToFling`, `isInProgress`, `node`), asignado con `Modifier.overscroll`. |
| Coste | Barato en GPU, coherente con la plataforma. | Hay que ser dueño del scroll anidado y del traspaso al fling. |
| Aspecto | Deforma (estira) el contenido. | Traslada el contenido como UIKit. |
| Fórmula | — | `(1 − 1 / (x · c / d + 1)) · d` con c = 0,55, aproximación muy citada, **no documentada por Apple**. |

El vidrio (riel, "+", hojas) debe quedar **fuera** del nodo con overscroll, porque ambos efectos deforman o mueven todo lo que contiene (ver §3.5). Para sustituir o desactivar el efecto de plataforma se usa `LocalOverscrollFactory`; `LocalOverscrollConfiguration` está obsoleto. El usuario elige en el *spike* (`motion.overscroll`).

### 4.6 Movimiento reducido (D-09)
- Los springs pasan a críticamente amortiguados (ζ 1,00) y más cortos, por los mismos caminos. Escalas y desplazamientos se convierten en fundidos cuando el movimiento no es necesario para entender el cambio.
- Compose lee `Settings.Global.ANIMATOR_DURATION_SCALE` e instala un `MotionDurationScale`. Con escala 0 las animaciones terminan al instante. Para aplicar D-09 ("críticamente amortiguado y más corto") la app tiene que leer **el mismo ajuste** por su cuenta, por ejemplo con `Settings.Global.getFloat(contentResolver, ANIMATOR_DURATION_SCALE, 1f)`.
- Que el interruptor "Quitar animaciones" de Samsung escriba esa clave es una suposición: se confirma en la sesión (`reduceMotion.systemScale`).

### 4.7 Duraciones
Fundidos de 150 a 200 ms, fundidos cortos de 100 ms y fundido reducido de 150 ms. Todo lo espacial usa springs, así que no hay tokens de duración salvo los fundidos.

### 4.8 Respuesta al pulsar (D-15)
Escala hacia abajo de 0,94, 0,96 o 0,97 con el spring de pulsación (§4.2), más un brillo del borde y del tinte de +0,06 o +0,10 de alfa. Se implementa con un `IndicationNodeFactory` propio y un `Modifier.Node` de dibujo que anima con `Animatable(1f)` y `spring()` (hay que llamar siempre a `drawContent()`). Es una propuesta que entra en el spec con la aprobación del grupo de springs y movimiento.

## 5. Hápticos

### 5.1 Constantes disponibles
| Constante | API | Valor | Notas |
|---|---|---|---|
| `LONG_PRESS` | API 3 | 0 | — |
| `VIRTUAL_KEY` | API 5 | 1 | — |
| `KEYBOARD_TAP` | API 8 | 3 | — |
| `CLOCK_TICK` | API 21 | 4 | Tic ligero. |
| `CONTEXT_CLICK` | API 23 | 6 | — |
| `KEYBOARD_PRESS` / `KEYBOARD_RELEASE` / `VIRTUAL_KEY_RELEASE` / `TEXT_HANDLE_MOVE` | API 27 | 3 / 7 / 8 / 9 | — |
| `CONFIRM` | API 30 | 16 | "confirmation or successful completion". |
| `REJECT` | API 30 | 17 | — |
| `GESTURE_START` / `GESTURE_END` | API 30 | 12 / 13 | — |
| `TOGGLE_ON` / `TOGGLE_OFF` | API 34 | 21 / 22 | — |
| `GESTURE_THRESHOLD_ACTIVATE` / `GESTURE_THRESHOLD_DEACTIVATE` | API 34 | 23 / 24 | "eligible at a certain threshold": es justo la semántica del umbral del swipe. |
| `DRAG_START` | API 34 | 25 | — |
| `SEGMENT_TICK` / `SEGMENT_FREQUENT_TICK` | API 34 | 26 / 27 | `SEGMENT_FREQUENT_TICK` es "expected to be very soft": el dispositivo puede no vibrar. |
| `NO_HAPTICS` | API 34 | -1 | — |

### 5.2 Alternativas para API 31 a 33
El proyecto tiene minSdk 31, así que las constantes de API 30 (`CONFIRM`, `REJECT`, `GESTURE_START`, `GESTURE_END`) existen de forma nativa en todas las versiones. Las de API 34 necesitan alternativa. `androidx.core.view.HapticFeedbackConstantsCompat` codifica la tabla, que aplican `ViewCompat.performHapticFeedback` y el `PlatformHapticFeedback` de Compose:

| Constante de API 34 | Alternativa en API 31 a 33 |
|---|---|
| `DRAG_START` | `LONG_PRESS` |
| `TOGGLE_ON`, `SEGMENT_TICK`, `GESTURE_THRESHOLD_ACTIVATE` | `CONTEXT_CLICK` |
| `TOGGLE_OFF`, `SEGMENT_FREQUENT_TICK`, `GESTURE_THRESHOLD_DEACTIVATE` | `CLOCK_TICK` |

### 5.3 Tipos de Compose
`HapticFeedbackType` ofrece `Confirm`, `Reject`, `ToggleOn`, `ToggleOff`, `GestureThresholdActivate`, `SegmentTick`, `SegmentFrequentTick`, `ContextClick` y `GestureEnd` desde Compose UI 1.8 (`LongPress`, `TextHandleMove` y `VirtualKey` ya estaban; `KeyboardTap` llega en 1.9). **No** hay tipo de Compose para `GestureThresholdDeactivate` ni `DragStart`: se usa el constructor `HapticFeedbackType(Int)` o `view.performHapticFeedback`. Antes de apoyarse en `HapticFeedbackConstantsCompat` hay que comprobar qué versión de `androidx.core` resuelve el proyecto (el catálogo fija `coreKtx` 1.10.1 y Compose 1.10.4 puede traer una más nueva).

### 5.4 Candidatos por momento de ADR-069 (D-10)
Carácter buscado: seco y ligero (clics y tics cortos, como el impacto ligero de iOS). Solo estos cuatro momentos (ADR-069).

| Momento (ADR-069) | Candidato principal | Alternativas a comparar |
|---|---|---|
| Marcar | `CONFIRM` | `TOGGLE_ON`, `CONTEXT_CLICK`, `CLOCK_TICK`, `KEYBOARD_TAP` |
| Umbral del swipe | `GESTURE_THRESHOLD_ACTIVATE` | `SEGMENT_TICK`, `CLOCK_TICK`, `CONTEXT_CLICK` |
| Migrar (confirmado) | `CONFIRM` | `GESTURE_END`, `CONTEXT_CLICK` |
| Decisión del ritual | `CONFIRM` / `CONTEXT_CLICK` | `SEGMENT_TICK`; `REJECT` para cancelar probablemente es demasiado fuerte |

### 5.5 Advertencias
- La forma de onda y la fuerza reales las decide el HAL de hápticos del fabricante y los ajustes de vibración del usuario; en Samsung, la intensidad del "feedback táctil" puede silenciar algunas constantes (suposición sin probar). La elección final es del usuario en el Z Fold 8 (`haptic.silent` anota las que no vibran).
- `VibrationEffect` y el permiso `VIBRATE` no se proponen salvo que el usuario rechace todas las constantes: añadirían un permiso al producto.
- `FLAG_IGNORE_GLOBAL_SETTING` está obsoleto desde API 33 y no se puede usar para forzar hápticos.

## 6. Mediciones en el dispositivo

### 6.1 Dispositivo y condiciones
| Propiedad | Valor |
|---|---|
| Modelo | SM-F971B (Samsung Galaxy Z Fold 8, modelo ancho) |
| Android (versión y SDK) | Android 17, SDK 37 |
| One UI | `ro.build.version.oneui` = 90000 |
| Frecuencia de refresco durante las mediciones | 120 Hz (`mActiveRenderFrameRate` 120,00002; ajuste "Adaptable" con rango de 1 a 120 Hz, así que la frecuencia real puede bajar con poca actividad). Valor usado en `--refresh-hz`: 120 |
| Pantalla exterior (px, densidad, dp) | 1248 × 1972 px, 420 dpi, 475,4 × 751,2 dp (px × 160 / 420) |
| Pantalla interior (px, densidad, dp) | 2448 × 1848 px, 420 dpi, 932,6 × 704,0 dp (px × 160 / 420) |
| Fluidez de movimientos | Adaptable (leído del dispositivo: `refresh_rate_mode` = 1; el usuario respondió "listo" a la instrucción de dejarlo en Adaptable) |
| Ahorro de batería | Apagado (`settings get global low_power` = 0) |
| Estado térmico al empezar (exterior) | `Thermal Status: 0` antes de la primera ronda y tras la última |
| Estado térmico al empezar (interior) | `Thermal Status: 0` antes de la primera ronda interior y tras la última; las 15 corridas interiores registran `Thermal Status: 0` en su archivo de metadatos |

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
- Formato real del dispositivo (Z Fold 8, Android 17): la cabecera de `framestats` es `Flags,FrameTimelineVsyncId,IntendedVsync,Vsync,InputEventId,…,FrameCompleted,…` (nombres en CamelCase) y el resumen agregado trae `Total frames rendered`, `Janky frames: N (x.xx%)` y `90th gpu percentile: Nms`. El analizador los lee tal cual; la GPU se informa en ms enteros porque `dumpsys` la da así.
- Compilación medida: `perf` con R8 sobre todo el APK (sin `packageScope`). Con `packageScope = androidx/kotlin/kotlinx` el APK se cerraba al arrancar (`IllegalAccessError` en `ProcessLifecycleInitializer`), así que todas las cifras son de R8 completo, no de R8 acotado a paquetes.
- Rondas exteriores: 3 rondas, cada una con los 5 brazos en el orden `base`, `haze-def`, `native-def`, `haze-max`, `native-max` y 30 s de reposo. Tres corridas (`haze-def` 1, `native-max` 2 y `base` 3) quedaron incompletas (la captura cubría 12 a 18 s de los 20 s, con frames faltantes) y se descartaron y repitieron; las tablas solo usan corridas con captura de unos 20 s.
- Rondas interiores: el teléfono desplegado (`wm size` 2448x1848 en las 15 corridas; el panel exterior queda apagado), mismos ajustes que en la pantalla exterior (Adaptable, ahorro de batería apagado, `refresh_rate_mode` = 1). 3 rondas con los 5 brazos en el mismo orden y 30 s de reposo. Ninguna corrida se descartó: las 15 capturas cubren 20,2 s y unos 2400 frames (unos 119 fotogramas por segundo, coherente con 120 Hz), y se usó `--refresh-hz 120` como en la pantalla exterior.
- La corrida `base` 1 incluye un parón de 0,9 s en los primeros 0,2 s de la captura, durante el calentamiento (antes de que empiece el scroll); se conserva porque la captura está completa y un solo parón no cambia el p90.

### 6.3 Resultados
| Pantalla | Brazo | Radios riel/hoja (dp) | Ruido | Corridas | Frames por corrida (mediana) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | % > 1 vsync | GPU p90 (ms) | Janky % (sistema) | Dispersión p90 (ms, mín–máx) | Δ p90 vs base (ms) |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| exterior | base | sin blur | 0 | 3 | 2401,0 | 4,4 | 5,4 | 6,1 | 7,3 | 0,2 | 2,0 | 0,2 | 5,3–5,4 | — |
| exterior | haze-def | 20/28 | 0 | 3 | 2400,0 | 7,0 | 8,2 | 9,1 | 10,9 | 9,3 | 3,0 | 0,9 | 8,2–8,3 | 2,9 |
| exterior | native-def | 20/28 | 0 | 3 | 2401,0 | 5,7 | 6,9 | 7,8 | 10,1 | 3,8 | 3,0 | 0,8 | 6,8–7,1 | 1,6 |
| exterior | haze-max | 40/40 | 0,15 | 3 | 2399,0 | 8,1 | 9,4 | 10,0 | 12,1 | 35,9 | 4,0 | 0,9 | 9,3–9,4 | 4,0 |
| exterior | native-max | 40/40 | 0,15 | 3 | 2399,0 | 6,1 | 7,4 | 8,3 | 10,6 | 5,0 | 3,0 | 0,9 | 7,1–7,4 | 2,0 |
| interior | base | sin blur | 0 | 3 | 2402,0 | 4,8 | 6,0 | 6,7 | 7,8 | 0,4 | 3,0 | 0,2 | 5,9–6,0 | — |
| interior | haze-def | 20/28 | 0 | 3 | 2403,0 | 8,0 | 9,4 | 10,0 | 11,8 | 32,6 | 5,0 | 0,7 | 9,3–9,4 | 3,4 |
| interior | native-def | 20/28 | 0 | 3 | 2402,0 | 7,0 | 8,8 | 9,9 | 11,4 | 11,8 | 4,0 | 0,7 | 8,8–8,8 | 2,8 |
| interior | haze-max | 40/40 | 0,15 | 3 | 2403,0 | 9,3 | 10,6 | 11,2 | 13,7 | 78,9 | 5,0 | 0,8 | 10,5–10,9 | 4,6 |
| interior | native-max | 40/40 | 0,15 | 3 | 2402,0 | 7,6 | 9,2 | 10,4 | 11,9 | 18,2 | 5,0 | 0,8 | 9,1–9,3 | 3,2 |

### 6.4 Detalle por corrida
- **exterior** (cada línea sale de `summarize.py`; "frames" son frames válidos deduplicados de la captura, "total sistema" es el contador de `dumpsys gfxinfo`):
  - exterior base run1: frames 2407, p50 4,4, p90 5,4, janky 0,1 % (total sistema 2408, GPU p90 2,0)
  - exterior haze-def run1: frames 2396, p50 7,0, p90 8,2, janky 1,0 % (total sistema 2396, GPU p90 3,0)
  - exterior haze-max run1: frames 2399, p50 8,1, p90 9,4, janky 0,9 % (total sistema 2399, GPU p90 4,0)
  - exterior native-def run1: frames 2401, p50 5,7, p90 6,9, janky 0,8 % (total sistema 2401, GPU p90 3,0)
  - exterior native-max run1: frames 2399, p50 5,9, p90 7,1, janky 0,8 % (total sistema 2399, GPU p90 3,0)
  - exterior base run2: frames 2401, p50 4,3, p90 5,3, janky 0,2 % (total sistema 2401, GPU p90 2,0)
  - exterior haze-def run2: frames 2400, p50 7,0, p90 8,3, janky 0,9 % (total sistema 2400, GPU p90 3,0)
  - exterior haze-max run2: frames 2401, p50 8,0, p90 9,3, janky 0,8 % (total sistema 2401, GPU p90 4,0)
  - exterior native-def run2: frames 2401, p50 5,4, p90 6,8, janky 0,6 % (total sistema 2401, GPU p90 3,0)
  - exterior native-max run2: frames 2399, p50 6,1, p90 7,4, janky 0,9 % (total sistema 2399, GPU p90 3,0)
  - exterior base run3: frames 2401, p50 4,4, p90 5,4, janky 0,2 % (total sistema 2401, GPU p90 2,0)
  - exterior haze-def run3: frames 2401, p50 6,9, p90 8,2, janky 0,8 % (total sistema 2401, GPU p90 3,0)
  - exterior haze-max run3: frames 2399, p50 8,1, p90 9,4, janky 0,9 % (total sistema 2399, GPU p90 4,0)
  - exterior native-def run3: frames 2400, p50 5,7, p90 7,1, janky 0,8 % (total sistema 2400, GPU p90 3,0)
  - exterior native-max run3: frames 2399, p50 6,1, p90 7,4, janky 0,9 % (total sistema 2399, GPU p90 3,0)
- **interior** (cada línea sale de `summarize.py`; mismas definiciones que en el bloque exterior):
  - interior base run1: frames 2404, p50 4,8, p90 6,0, janky 0,2 % (total sistema 2404, GPU p90 3,0)
  - interior haze-def run1: frames 2401, p50 8,0, p90 9,3, janky 0,8 % (total sistema 2401, GPU p90 5,0)
  - interior haze-max run1: frames 2403, p50 9,3, p90 10,9, janky 0,7 % (total sistema 2403, GPU p90 5,0)
  - interior native-def run1: frames 2402, p50 7,1, p90 8,8, janky 0,8 % (total sistema 2402, GPU p90 4,0)
  - interior native-max run1: frames 2402, p50 7,5, p90 9,1, janky 0,8 % (total sistema 2402, GPU p90 5,0)
  - interior base run2: frames 2401, p50 4,8, p90 6,0, janky 0,3 % (total sistema 2401, GPU p90 3,0)
  - interior haze-def run2: frames 2403, p50 8,0, p90 9,4, janky 0,7 % (total sistema 2403, GPU p90 4,0)
  - interior haze-max run2: frames 2401, p50 9,3, p90 10,6, janky 0,8 % (total sistema 2401, GPU p90 5,0)
  - interior native-def run2: frames 2401, p50 7,0, p90 8,8, janky 0,7 % (total sistema 2401, GPU p90 4,0)
  - interior native-max run2: frames 2400, p50 7,6, p90 9,2, janky 0,8 % (total sistema 2400, GPU p90 5,0)
  - interior base run3: frames 2402, p50 4,8, p90 5,9, janky 0,2 % (total sistema 2402, GPU p90 3,0)
  - interior haze-def run3: frames 2405, p50 8,0, p90 9,4, janky 0,7 % (total sistema 2405, GPU p90 5,0)
  - interior haze-max run3: frames 2403, p50 9,3, p90 10,5, janky 0,8 % (total sistema 2403, GPU p90 5,0)
  - interior native-def run3: frames 2406, p50 7,0, p90 8,8, janky 0,6 % (total sistema 2406, GPU p90 4,0)
  - interior native-max run3: frames 2403, p50 7,6, p90 9,3, janky 0,7 % (total sistema 2403, GPU p90 5,0)

### 6.5 Conclusiones
Todas las cifras de esta sección salen de las filas de la §6.3 (producidas por `summarize.py`); no hay ninguna medida a mano ni tomada de otra fuente. Presupuesto por frame: 8,33 ms a 120 Hz (la frecuencia a la que se midió) y 16,67 ms a 60 Hz. Las 10 filas de la §6.3 y la §6.4 son de una sola compilación (`perf`, R8 de todo el APK, ver §6.2) y de un solo teléfono.

**Coste del blur frente a no tener blur (p90 en ms; GPU p90 en ms enteros porque `dumpsys` los da así; "janky" es el contador del sistema, "> 1 vsync" es la proporción de frames que superan el presupuesto de 8,33 ms).**

| Pantalla | Brazo | p90 | Δ p90 vs base | GPU p90 | Janky % | % > 1 vsync |
|---|---|---|---|---|---|---|
| exterior | `base` | 5,4 | — | 2,0 | 0,2 | 0,2 |
| exterior | `haze-def` | 8,2 | 2,9 | 3,0 | 0,9 | 9,3 |
| exterior | `native-def` | 6,9 | 1,6 | 3,0 | 0,8 | 3,8 |
| interior | `base` | 6,0 | — | 3,0 | 0,2 | 0,4 |
| interior | `haze-def` | 9,4 | 3,4 | 5,0 | 0,7 | 32,6 |
| interior | `native-def` | 8,8 | 2,8 | 4,0 | 0,7 | 11,8 |

- **Pantalla exterior (120 Hz):** el blur cuesta 2,9 ms de p90 con Haze y 1,6 ms con el nativo. El p90 de Haze (8,2 ms) queda justo por debajo del presupuesto de 8,33 ms y el del nativo (6,9 ms) con 1,4 ms de margen; la proporción de frames que superan el presupuesto es 9,3 % con Haze y 3,8 % con el nativo. El janky del sistema se queda por debajo de 1 % en los tres brazos.
- **Pantalla interior (120 Hz):** el blur cuesta 3,4 ms de p90 con Haze y 2,8 ms con el nativo; ambos p90 (9,4 y 8,8 ms) superan el presupuesto de 8,33 ms a 120 Hz, con 32,6 % y 11,8 % de frames fuera de presupuesto. Incluso sin blur la pantalla interior es más lenta (p90 6,0 frente a 5,4 ms) y tiene unas 1,8 veces los píxeles de la exterior (2448 × 1848 frente a 1248 × 1972); no se ha medido si eso explica la diferencia. Esta fase no midió a 60 Hz (presupuesto 16,67 ms), así que no afirma nada sobre ese caso.

**Haze frente a nativo (regla de empate de la §6.2: "sin diferencia medible" si |p90 Haze − p90 nativo| ≤ la mayor de las dos dispersiones, siendo cada dispersión máx − mín de los p90 de sus 3 corridas).**

| Pantalla | Ajuste | p90 Haze | p90 nativo | Diferencia | Mayor dispersión | Veredicto |
|---|---|---|---|---|---|---|
| exterior | por defecto (20/28 dp, sin ruido) | 8,2 | 6,9 | 1,3 | 0,3 | el nativo es más rápido (medible) |
| exterior | máximo (40/40 dp, ruido 0,15) | 9,4 | 7,4 | 2,0 | 0,3 | el nativo es más rápido (medible) |
| interior | por defecto | 9,4 | 8,8 | 0,6 | 0,1 | el nativo es más rápido (medible) |
| interior | máximo | 10,6 | 9,2 | 1,4 | 0,4 | el nativo es más rápido (medible) |

No hay ninguna pantalla ni ajuste con "sin diferencia medible": en los cuatro casos la diferencia supera con holgura la dispersión entre corridas, y el nativo es más rápido en p90, en GPU p90 (igual o menor) y en frames fuera de presupuesto. La ventaja del nativo es menor en la pantalla interior en el ajuste por defecto (0,6 ms) que en la exterior (1,3 ms).

**Sensibilidad al radio 40 dp más ruido 0,15** (el brazo `max` cambia el radio y el ruido a la vez, así que no se puede repartir el coste entre los dos): sube el p90 de Haze en 1,2 ms en las dos pantallas (8,2 a 9,4 exterior; 9,4 a 10,6 interior) y el de nativo en 0,5 ms en la exterior (6,9 a 7,4) y 0,4 ms en la interior (8,8 a 9,2). La proporción de frames fuera de presupuesto de Haze pasa de 9,3 % a 35,9 % en la exterior y de 32,6 % a 78,9 % en la interior; la del nativo, de 3,8 % a 5,0 % y de 11,8 % a 18,2 %. Con Haze, el ajuste máximo supera el presupuesto de 120 Hz en las dos pantallas (en la interior ya lo supera el ajuste por defecto); con el nativo lo supera solo en la interior (9,2 ms) y no en la exterior (7,4 ms).

**API 31/32: no medido.** El Z Fold 8 ejecuta Android 17 (SDK 37), así que nada de lo anterior vale para esas versiones. Sobre Haze en API 31/32 solo se citan las dos afirmaciones en tensión de la §3.4; el respaldo sin blur sigue siendo obligatorio (D-14).

**Referencia externa.** El benchmark de Haze en un Pixel 6 (P90 de 7,5 ms sin blur frente a 9,7 ms con blur, §3.8) es una referencia externa y no se mezcla con las cifras de arriba.

**Recomendación para `glass.backend.default`: nativo (`RenderEffect`).** Regla aplicada: se elige el backend de menor p90 cuando la diferencia es medible en al menos una pantalla y no es peor de forma medible en la otra. Aquí el nativo tiene menor p90 de forma medible en las dos pantallas y en los dos ajustes, y no es peor en ninguna. Es solo el criterio de rendimiento: la paridad visual (`glass.parity`) la decide el usuario en la sesión de la §7, y la recomendación se mantiene salvo que esa sesión muestre que el nativo se ve peor que Haze. ADR-076 mantiene las dos implementaciones detrás de `GlassBackend` en cualquier caso, y el nativo no resuelve por sí solo la invalidación, el ruido ni los casos límite que Haze ya cubre (RESEARCH, "Don't Hand-Roll"); eso queda como coste de implementación de la Fase 8, no como dato de rendimiento.

## 7. Sesión en el dispositivo
El usuario decide por sensación, en las dos pantallas, los valores que no se pueden deducir de un número (D-04, D-08, D-12): springs, desbordamiento al final de la lista, hápticos y aspecto del vidrio. Cada fila registra la elección, lo descartado y notas. Las claves marcadas "(observado)" no son una elección sino algo que se anota al probar.

**Fuente y regla de resolución.** Los valores salen de `spike-glass/out/picks.txt`, copia del archivo de elecciones que el *spike* guarda en el teléfono (45 líneas, marcas de tiempo en UTC), y coinciden línea por línea con `adb logcat` filtrado por la etiqueta `SpikePick` desde el inicio de la sesión (contraste). El archivo no contiene ninguna línea `reset`, así que cuenta toda la sesión. Cuando una clave tiene varias líneas, vale la última; las anteriores distintas figuran en "Alternativas descartadas". Las 26 claves obligatorias del *spike* tienen valor; la columna "Alternativas descartadas" lista además las demás candidatas que el *spike* ofrecía para esa clave.

**Confirmación del usuario (2026-12-02, respuesta «Confirmo»).** El registro es una secuencia de toques y no dice cuál es la elección final de las claves tocadas varias veces. El usuario confirmó que el valor final de cada una es su último toque, que es el que mostraba la pantalla «Resumen de elecciones»: `haptic.check` = `KEYBOARD_TAP`, `haptic.ritualDecision` = `SEGMENT_TICK`, `radius.chip` = 8 dp y `glass.parity` = iguales (lo que respalda recomendar `glass.backend.default` = nativo, §6.5). Comentarios libres de la sesión: ninguno.

| Clave | Elección | Alternativas descartadas | Notas |
|---|---|---|---|
| `spring.rail` | `bouncy` (ζ 0,70, k 157,9) | `smooth`, `snappy`, `sutil-0.80`, `sutil-0.75` | Riel y "+" al ocultarse y reaparecer. picks.txt 16:40:42Z. |
| `spring.sheet` | `bouncy` (ζ 0,70, k 157,9) | `smooth`, `snappy`, `sutil-0.80`, `sutil-0.75` | Apertura de hojas y menús. picks.txt 16:40:54Z. |
| `spring.reflow` | `sutil-0.75` (ζ 0,75, k 246,7) | `smooth`, `snappy`, `sutil-0.80`, `bouncy` | Recolocación de filas. picks.txt 16:41:07Z. |
| `spring.press` | `press-0.20` (ζ 0,90, k 987,0) | `press-0.15` (ζ 0,85, k 1754,6), `press-0.25` (ζ 0,90, k 631,7) | Respuesta al pulsar. Registrada dos veces con el mismo valor (16:41:33Z y 16:41:36Z). |
| `spring.reduced` | `reducido-0.35` (ζ 1,00, k 322,3) | `reducido-0.30` (ζ 1,00, k 438,6) | Movimiento reducido (D-09). picks.txt 16:42:07Z. |
| `press.scale` | 0,96 | 0,94, 0,97 | Escala al pulsar. Registrada dos veces con el mismo valor (16:41:32Z y 16:41:35Z). |
| `press.brighten` | +0,10 | +0,06 | Subida de brillo del borde y del tinte al pulsar. picks.txt 16:41:43Z. |
| `motion.overscroll` | `rubber` (banda elástica de iOS) | `stretch` (estiramiento de Android) | Banda elástica o estiramiento (D-08). Registrada dos veces con el mismo valor (16:42:25Z y 16:42:26Z). |
| `reduceMotion.systemScale` | 1,00 | no aplica | (observado) Se leyó una sola vez, a las 16:40:25Z. El *spike* registra la clave cada vez que su valor cambia al reanudar la app y no hay ninguna otra línea: no consta ningún cambio de `ANIMATOR_DURATION_SCALE`. Por tanto **no se ha confirmado** que el interruptor «Quitar animaciones» de Samsung escriba esa clave (suposición A3 de la §4.6 sin confirmar). |
| `haptic.check` | `KEYBOARD_TAP` | `CONFIRM` (16:43:00Z), `TOGGLE_ON` (16:43:29Z); no tocadas: `CONTEXT_CLICK`, `CLOCK_TICK` | Marcar. Último toque a las 16:43:32Z; confirmada por el usuario el 2026-12-02 («Confirmo»). |
| `haptic.swipeThreshold` | `GESTURE_THRESHOLD_ACTIVATE` | `SEGMENT_TICK`, `CLOCK_TICK`, `CONTEXT_CLICK` | Umbral del swipe. picks.txt 16:43:50Z. |
| `haptic.migrate` | `CONTEXT_CLICK` | `CONFIRM`, `GESTURE_END` | Migrar. picks.txt 16:43:58Z. |
| `haptic.ritualDecision` | `SEGMENT_TICK` | `CONFIRM`, `CONTEXT_CLICK`; `REJECT` (tocada a las 16:44:12Z y sustituida un segundo después) | Decisión del ritual. Último toque a las 16:44:13Z; `SEGMENT_TICK` también a las 16:44:04Z y 16:44:08Z. Confirmada por el usuario el 2026-12-02 («Confirmo»). |
| `haptic.silent` | ninguna constante marcada | no aplica | (observado) No hay ninguna línea `haptic.silent` en picks.txt; el *spike* la graba solo al marcar «No vibra». Ninguna constante quedó marcada como «no vibra», así que no hay conflicto con las constantes elegidas. |
| `glass.blur.rail` | 12 dp | 20, 28 y 40 dp | picks.txt 16:45:32Z. |
| `glass.blur.sheet` | 28 dp | 20 y 40 dp | picks.txt 16:45:44Z. |
| `glass.tint.dark` | 0,72 | 0,55, 0,65 y 0,80 | picks.txt 16:45:57Z. |
| `glass.tint.light` | 0,80 | 0,65, 0,72 y 0,88 | picks.txt 16:49:02Z. |
| `glass.rim.style` | `vertical` (degradado vertical) | `sweep` (degradado de barrido) | picks.txt 16:46:06Z. |
| `glass.rim.top` | 0,35 | 0,25 y 0,50 | picks.txt 16:46:14Z. |
| `glass.rim.side` | 0,10 | 0,06 y 0,15 | picks.txt 16:46:18Z. |
| `glass.rim.width` | 1 dp | 0,5 dp | picks.txt 16:46:23Z. |
| `glass.noise` | 0,00 (sin ruido) | 0,05 y 0,15 | D-12. picks.txt 16:46:26Z. |
| `glass.parity` | iguales | distintos (tocado a las 16:48:50Z y sustituido un segundo después) | (observado) Haze y nativo se ven iguales con el mismo ajuste. Toques: iguales (16:46:38Z), iguales (16:48:49Z), distintos (16:48:50Z), iguales (16:48:51Z). Confirmado por el usuario el 2026-12-02 («Confirmo»): respalda `glass.backend.default` = nativo (§6.5). |
| `radius.chip` | 8 dp | `pill` (16:44:41Z) | Toques: 8 dp (16:40:01Z), `pill` (16:44:41Z), 8 dp (16:46:54Z). Confirmado por el usuario el 2026-12-02 («Confirmo»). |
| `radius.row` | 12 dp | 16 dp | Tres toques con el mismo valor (16:40:00Z, 16:44:46Z, 16:47:06Z). |
| `radius.surface` | 16 dp | 20 dp | Dos toques con el mismo valor (16:44:51Z, 16:47:17Z). |
| `radius.sheet` | 28 dp | 24 dp | Tres toques con el mismo valor (16:44:57Z y dos veces a las 16:47:19Z). |
| `comentarios.espaciado` | ninguno | no aplica | El usuario respondió solo «Hecho»; no hay comentario sobre el espaciado. |
| `comentarios.tipografia` | ninguno | no aplica | El usuario respondió solo «Hecho»; no hay comentario sobre la tipografía. |

## 8. Tokens resultantes
Cada token lleva **un solo valor** con su motivo y su fuente (D-16). Hay una sola escala de espaciado y tipografía para las dos pantallas: la pantalla interior gana espacio con dos paneles ([14-foldable-layout.md](../14-foldable-layout.md)), no con tokens más grandes (D-17). Estas tablas las copia el plan 01-06 a [01-design.md](../01-design.md) (§3.1, §5, §6, §8; D-18) y se aprueban **por grupo** (D-19), cada una con su ADR. Los valores elegidos por el usuario en la sesión de la §7 llevan como fuente "elección del usuario en el Z Fold 8 (§7)"; los que el usuario no eligió llevan "propuesta del agente" y su fuente de investigación; los que dependen del rendimiento vienen de las mediciones de la §6. No existe ningún token de lente ni de refracción (D-13).

### 8.1 Vidrio (01 §3.1)
| Token | Valor propuesto | Se aplica a | Motivo | Fuente |
|---|---|---|---|---|
| `glass.blur.rail` | 12 dp | Riel, "+", avisos y menús contextuales | Elegido por el usuario entre 12, 20, 28 y 40 dp. Las mediciones de la §6 usan 20/28 dp y 40/40 dp: este radio no se midió. | elección del usuario en el Z Fold 8 (§7) |
| `glass.blur.sheet` | 28 dp | Hojas, menú de pantallas y panel izquierdo de la pantalla interior | Elegido por el usuario entre 20, 28 y 40 dp; coincide con el radio de hoja de las mediciones por defecto (§6.5). | elección del usuario en el Z Fold 8 (§7) |
| `glass.tint.dark` | 0,72 sobre `Surface0` | Superficies de vidrio en tema oscuro | Elegido por el usuario; es también el punto de partida, que cumple el caso realista de legibilidad con margen (D-14). | elección del usuario en el Z Fold 8 (§7); §3.6 |
| `glass.tint.light` | 0,80 sobre `Base` de Latte | Superficies de vidrio en tema claro | Elegido por el usuario; es también el punto de partida, que se acerca a la cota patológica de legibilidad (D-14). | elección del usuario en el Z Fold 8 (§7); §3.6 |
| `glass.tint.accent` | El alfa del tinte del tema activo (`glass.tint.dark` o `glass.tint.light`), aplicado sobre el color `accent` | Solo el "+" | Liquid Glass tiñe solo los elementos primarios. | propuesta del agente; WWDC25-219 (§2.7) |
| `glass.noise` | 0,00 (sin ruido) | Todas las superficies de vidrio | Elegido por el usuario al comparar 0,00, 0,05 y 0,15 (D-12). | elección del usuario en el Z Fold 8 (§7) |
| `glass.rim.style` | Degradado vertical | Borde de todas las superficies de vidrio | Elegido por el usuario frente al degradado de barrido; es la aproximación más barata de "más intenso arriba" (D-11). | elección del usuario en el Z Fold 8 (§7); §2.2 |
| `glass.rim.top` | Alfa 0,35 | Borde superior | Brillo especular más intenso arriba. Elegido por el usuario entre 0,25, 0,35 y 0,50. | elección del usuario en el Z Fold 8 (§7) |
| `glass.rim.side` | Alfa 0,10 | Bordes laterales e inferior | Se desvanece al rodear las esquinas. Elegido por el usuario entre 0,06, 0,10 y 0,15. | elección del usuario en el Z Fold 8 (§7) |
| `glass.rim.width` | 1 dp | Borde | Trazo fino. Elegido por el usuario entre 0,5 y 1 dp. | elección del usuario en el Z Fold 8 (§7) |
| `glass.backend.default` | nativo (`RenderEffect`) | `GlassBackend` (ADR-076) | Menor p90 medible en las dos pantallas y en los dos ajustes (exterior 6,9 frente a 8,2 ms; interior 8,8 frente a 9,4 ms por defecto). La paridad visual la confirmó el usuario ("iguales", §7), así que se mantiene. Haze se conserva como segunda implementación (ADR-076). | §6.5; elección del usuario en el Z Fold 8 (§7, `glass.parity`) |

### 8.2 Espaciado y radios (01 §6)
| Token | Valor propuesto | Se aplica a | Motivo | Fuente |
|---|---|---|---|---|
| `space.xs` | 4 dp | Separaciones mínimas, entre icono y texto | Cuadrícula de 4 dp. | propuesta del agente; `01-RESEARCH.md` (cuadrícula de 4 dp) |
| `space.sm` | 8 dp | Entre chips, relleno interno de controles pequeños | Cuadrícula de 4 dp. | propuesta del agente; `01-RESEARCH.md` (cuadrícula de 4 dp) |
| `space.md` | 12 dp | Relleno de filas | Cuadrícula de 4 dp. | propuesta del agente; `01-RESEARCH.md` (cuadrícula de 4 dp) |
| `space.lg` | 16 dp | Márgenes de pantalla y de hojas | Cuadrícula de 4 dp. | propuesta del agente; `01-RESEARCH.md` (cuadrícula de 4 dp) |
| `space.xl` | 24 dp | Separación entre grupos | Cuadrícula de 4 dp. | propuesta del agente; `01-RESEARCH.md` (cuadrícula de 4 dp) |
| `space.xxl` | 32 dp | Separación entre bloques grandes | Cuadrícula de 4 dp. | propuesta del agente; `01-RESEARCH.md` (cuadrícula de 4 dp) |
| `radius.chip` | 8 dp | `TagChip` | Elegido por el usuario frente a la píldora; confirmado el 2026-12-02. | elección del usuario en el Z Fold 8 (§7) |
| `radius.row` | 12 dp | Filas (`TaskRow`, `NoteRow`) | Elegido por el usuario frente a 16 dp. | elección del usuario en el Z Fold 8 (§7) |
| `radius.surface` | 16 dp | Riel, menús, avisos | Elegido por el usuario frente a 20 dp; coincide con la esquina continua por defecto de Haze 2.x. | elección del usuario en el Z Fold 8 (§7); CHANGELOG de Haze (Unreleased) |
| `radius.sheet` | 28 dp | Hojas | Elegido por el usuario frente a 24 dp: esquinas más grandes en la superficie mayor. | elección del usuario en el Z Fold 8 (§7) |
| `radius.pill` | La mitad de la altura del control | Botones del riel y "+" | Forma de píldora. | propuesta del agente; `01-RESEARCH.md` |

El objetivo táctil mínimo de 48 dp ya está en [01-design.md](../01-design.md) §6 y no cambia. El usuario no dejó comentarios sobre el espaciado en la sesión (§7), así que la escala de espaciado sigue siendo la propuesta del agente.

### 8.3 Tipografía (01 §5)
Tipografía del sistema (ADR-023), partiendo de la escala de Material 3. Los valores de los cinco tokens son los que imprimió el *spike* en el dispositivo desde `MaterialTheme.typography` de `material3` 1.4.0 (confirman las candidatas de memoria). El usuario no dejó comentarios sobre la tipografía en la sesión (§7), así que los cinco tokens son propuestas del agente sobre esa línea base.

Base Material 3 (material3 1.4.0) impresa por el spike en el dispositivo:

| Estilo | Tamaño / interlineado (sp) | Peso | Espaciado entre letras (sp) |
|---|---|---|---|
| `displayLarge` | 57 / 64 | 400 | -0,2 |
| `displayMedium` | 45 / 52 | 400 | 0,0 |
| `displaySmall` | 36 / 44 | 400 | 0,0 |
| `headlineLarge` | 32 / 40 | 400 | 0,0 |
| `headlineMedium` | 28 / 36 | 400 | 0,0 |
| `headlineSmall` | 24 / 32 | 400 | 0,0 |
| `titleLarge` | 22 / 28 | 400 | 0,0 |
| `titleMedium` | 16 / 24 | 500 | 0,2 |
| `titleSmall` | 14 / 20 | 500 | 0,1 |
| `bodyLarge` | 16 / 24 | 400 | 0,5 |
| `bodyMedium` | 14 / 20 | 400 | 0,2 |
| `bodySmall` | 12 / 16 | 400 | 0,4 |
| `labelLarge` | 14 / 20 | 500 | 0,1 |
| `labelMedium` | 12 / 16 | 500 | 0,5 |
| `labelSmall` | 11 / 16 | 500 | 0,5 |

| Token | Valor propuesto | Se aplica a | Motivo | Fuente |
|---|---|---|---|---|
| `type.screenTitle` | `titleLarge` 22/28 sp, peso 400 | Título de pantalla | Jerarquía más alta. | propuesta del agente; línea base de M3 impresa en el dispositivo (§8.3) |
| `type.entry` | `bodyLarge` 16/24 sp, peso 400 | Texto de la entrada | Lectura cómoda. | propuesta del agente; línea base de M3 impresa en el dispositivo (§8.3) |
| `type.secondary` | `bodySmall` 12/16 sp, peso 400 | Fecha original | Más pequeña que el texto (spec 01 §5). | propuesta del agente; línea base de M3 impresa en el dispositivo (§8.3) |
| `type.tag` | `labelMedium` 12/16 sp, peso 500, en mayúsculas | `TagChip` | Chip en mayúsculas. | propuesta del agente; línea base de M3 impresa en el dispositivo (§8.3) |
| `type.label` | `labelLarge` 14/20 sp, peso 500 | Botones y avisos | Etiquetas de control. | propuesta del agente; línea base de M3 impresa en el dispositivo (§8.3) |

### 8.4 Springs y movimiento (01 §8)
| Token | Valor propuesto | Se aplica a | Motivo | Fuente |
|---|---|---|---|---|
| `spring.smooth` | ζ 1,00 · rigidez 157,9 (iOS 0,50 s, bounce 0,00) | Transiciones de pantalla y de menú | Sin rebase; transición tranquila. Preset `.smooth` de Apple. | propuesta del agente; §4.2 |
| `spring.snappy` | ζ 0,85 · rigidez 157,9 (iOS 0,50 s, bounce 0,15) | Sin momento asignado en el mapa de spec 01 §8 | Rebase del 0,6 %: asienta rápido. Preset `.snappy` de Apple. El usuario no eligió ningún spring de este valor. | propuesta del agente; §4.2 |
| `spring.bouncy` | ζ 0,70 · rigidez 157,9 (iOS 0,50 s, bounce 0,30) | Riel y "+" al ocultarse y reaparecer; hojas, menú de pantallas y menús; recolocación de filas | El usuario eligió este valor para el riel (`spring.rail`) y para las hojas (`spring.sheet`), con rebase del 4,6 %. Para la recolocación de filas eligió `sutil-0.75` (ζ 0,75 · rigidez 246,7; iOS 0,40 s, bounce 0,25): elegida `sutil-0.75`; ningún token tiene ese valor; el usuario aprobó (ADR-106) mantener la asignación a este token. Aquí se asigna a este token por ser el más cercano en `dampingRatio`. Como ζ 0,70 es menor que 0,85, "bouncy" de spec 01 §8 conserva su sentido literal. | elección del usuario en el Z Fold 8 (§7); §4.3 |
| `spring.press` | ζ 0,90 · rigidez 987,0 (iOS 0,20 s, bounce 0,10) | Respuesta al pulsar | Spring corto y rápido. Elegido por el usuario entre tres candidatas. | elección del usuario en el Z Fold 8 (§7) |
| `spring.reduced` | ζ 1,00 · rigidez 322,3 (iOS 0,35 s, bounce 0,00) | Todos los springs con movimiento reducido | Críticamente amortiguado y más corto (D-09). Elegido por el usuario frente a rigidez 438,6. | elección del usuario en el Z Fold 8 (§7) |
| `motion.fade` | 180 ms | Fundidos de opacidad | Rango de 150 a 200 ms. | propuesta del agente; §4.7 |
| `motion.fade.reduced` | 150 ms | Fundido cruzado con movimiento reducido | Sustituye escalas y desplazamientos. | propuesta del agente; §4.6, §4.7 |
| `motion.overscroll` | Banda elástica de iOS (`OverscrollEffect` propio, c 0,55) | Listas con scroll | Elegida por el usuario frente al estiramiento de Android. Cuesta código propio (§4.5); el vidrio queda fuera del nodo con overscroll. | elección del usuario en el Z Fold 8 (§7); §4.5 |
| `press.scale` | 0,96 | Botones de vidrio | Respuesta táctil (D-15). Elegida por el usuario entre 0,94, 0,96 y 0,97. | elección del usuario en el Z Fold 8 (§7) |
| `press.brighten` | +0,10 de alfa | Borde y tinte de los botones de vidrio | Iluminación al pulsar (D-15). Elegida por el usuario frente a +0,06. | elección del usuario en el Z Fold 8 (§7) |

### 8.5 Hápticos (01 §8)
| Token | Constante (API 34+) | Alternativa en API 31 a 33 | Momento (ADR-069) | Motivo | Fuente |
|---|---|---|---|---|---|
| `haptic.check` | `KEYBOARD_TAP` | La misma (API 8) | Marcar | Elegida por el usuario entre `CONFIRM`, `TOGGLE_ON`, `CONTEXT_CLICK`, `CLOCK_TICK` y `KEYBOARD_TAP`; confirmada el 2026-12-02. | elección del usuario en el Z Fold 8 (§7) |
| `haptic.swipeThreshold` | `GESTURE_THRESHOLD_ACTIVATE` | `CONTEXT_CLICK` | Umbral del swipe | Semántica exacta de "umbral alcanzado". Elegida por el usuario. | elección del usuario en el Z Fold 8 (§7); §5.1 |
| `haptic.migrate` | `CONTEXT_CLICK` | La misma (API 23) | Migrar (confirmado) | Elegida por el usuario frente a `CONFIRM` y `GESTURE_END`. | elección del usuario en el Z Fold 8 (§7) |
| `haptic.ritualDecision` | `SEGMENT_TICK` | `CONTEXT_CLICK` | Decisión del ritual | Ligera, porque se repite tarjeta a tarjeta. Elegida por el usuario; confirmada el 2026-12-02. | elección del usuario en el Z Fold 8 (§7); §5.4 |

Ninguna constante quedó marcada como "no vibra" en la sesión (`haptic.silent`, §7), así que no hay conflicto con las cuatro elegidas.

## 9. Preguntas abiertas
- [ ] ¿Se quiere un háptico al volver por debajo del umbral del swipe (GESTURE_THRESHOLD_DEACTIVATE)? No está en ADR-069, así que no se propone como token.
- [ ] ¿Escribe el interruptor «Quitar animaciones» de Samsung la clave `ANIMATOR_DURATION_SCALE`? La sesión solo leyó 1,00 y no registró ningún cambio (§7, `reduceMotion.systemScale`), así que la suposición A3 de la §4.6 sigue sin confirmar. Hasta entonces, no se sabe si la app puede detectar el movimiento reducido de Samsung con ese ajuste.
- [ ] ¿Se revisa ADR-022/ADR-076 cuando el proyecto suba a Kotlin 2.4 para valorar Haze 2.x y su efecto de refracción? No bloquea esta fase.

## 10. Estado
- **Estado:** Aprobado
- **Última actualización:** 2026-12-02
