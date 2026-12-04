# Plan de pruebas — Agenda IA

> **Estado de este documento: PLAN, escrito y commiteado ANTES de ejecutar.** Todos los campos
> «resultado real», «estado», «evidencia» y «defecto» están en `_pendiente_`. Los resultados
> reales se llenan después de ejecutar, sin alterar los criterios, los riesgos ni los casos
> definidos aquí. El historial de commits demuestra el orden.

---

## 1. Datos comunes de la ejecución (a llenar)

| Campo | Valor |
|---|---|
| Autor de ejecución | _pendiente_ |
| Fecha(s) de ejecución | _pendiente_ |
| SHA probado | _pendiente_ |
| Versión de la app | 1.0 (`Agenda IA v1.0 · Modelo gpt-4o-mini`) |
| Dispositivo físico (marca/modelo) | _pendiente_ |
| Nivel de API de Android | _pendiente_ |
| Conexión | Celular físico por USB con `adb` (**nunca emulador**) |
| Servicios de Google / app Reloj / cuenta de calendario | _pendiente_ (sí/no cada uno) |
| SO de la laptop | Linux |
| Android Studio | 2026.2.1 |
| JDK | 21 |
| compileSdk | 35 (minSdk 26) |
| Modo de IA usado en cada caso | Se indica en cada ficha (`LLM_MOCK=true` o real) |

**Notas de entorno y datos:**

- Datos de prueba **ficticios**; nunca credenciales ni datos personales reales. Los calendarios
  y notas usados en la prueba son de una cuenta de pruebas o locales.
- La API key de OpenAI vive **solo en `.env`** (ignorado por Git). No se pega en capturas,
  chats ni issues. Las capturas de Ajustes o de logcat se revisan antes de guardarse.
- Las capturas se toman con `adb exec-out screencap -p > docs/img/NN-cpXX-descripcion.png` en
  el momento de la prueba. Si una captura sale de un intento fallido, se borra o renombra en ese momento.
- Al terminar: `./gradlew --stop`.

## 2. Modos de prueba

| Modo | Configuración en `.env` | Cuándo se usa | Costo |
|---|---|---|---|
| **Simulado (por defecto)** | `LLM_MOCK=true` | Todos los casos salvo los marcados «modo real». Usa `FakeLlm` con respuestas guionizadas. Banner visible: «Modo simulado · sin costo». | 0 USD |
| **Real** | `LLM_MOCK=false`, `OPENAI_MODEL=gpt-4o-mini`, `OPENAI_MAX_TOKENS=400`, `OPENAI_BUDGET_USD=<tope>` | Solo CP03, CP12, CP13 y la repetición de CP01 (humo). Requiere autorización previa del dueño de la key. | Máx. ~0.001 USD por instrucción (peor caso ~0.003). Tope total de la sesión: `OPENAI_BUDGET_USD` (2.00 por defecto; para CP13 se baja a un valor mínimo como 0.001). |
| **Pruebas automáticas** | Ktor `MockEngine` / `FakeLlm` | `./gradlew testDebugUnitTest` y `connectedDebugAndroidTest` | 0 USD, **cero llamadas reales** |

Reglas del modo real: se registra el número de instrucciones enviadas y el consumo que muestra
el chip «IA: x / y USD · n solicitudes» antes y después; si el chip supera lo estimado se detiene la prueba.

---

## 3. Matriz criterio → casos

Cada requisito tiene al menos dos criterios: **E** = éxito, **A** = alterno o límite.
Los IDs de caso apuntan a las fichas de la sección 5; «AUT» son las pruebas automáticas de la sección 6.

| Req. | Criterio de éxito (E) | Criterio alterno / límite (A) | Casos |
|---|---|---|---|
| **R1** Chat de texto | **E:** una instrucción obtiene respuesta del agente en ≤ 30 s. | **A:** sin red se muestra un error claro y la app no se cierra. | CP01, CP03 |
| **R2** Ciclo del agente, `MAX_PASOS`=5 | **E:** la frase de ejemplo produce 3 tool calls (`crear_evento`, `poner_alarma`, `guardar_nota`). | **A:** un modelo que siempre pide herramientas se detiene en 5 pasos con mensaje. | CP01, CP27, AUT |
| **R3** `consultar_eventos` | **E:** «¿Qué tengo el viernes?» lista los eventos reales del calendario, sin confirmación. | **A:** con permiso o interruptor de calendario apagado la herramienta no se ofrece al modelo. | CP07, CP22 |
| **R4** `crear_evento` | **E:** el evento aparece en el calendario con título, fecha y hora correctos (America/Mexico_City). | **A:** fecha en el pasado o dato inválido no crea un evento incorrecto (se avisa o se pide corrección). | CP01, CP04 |
| **R5** `poner_alarma` | **E:** la app Reloj muestra la alarma a la hora calculada («una hora antes» → 09:00). | **A:** alarma a más de 7 días o sin app Reloj compatible: mensaje claro, sin crash. | CP01, CP05, CP24 |
| **R6** `crear_recordatorio` | **E:** la notificación llega a la hora indicada (+2 min). | **A:** sin permiso de notificaciones la herramienta no se ofrece / se explica. | CP08, CP19 |
| **R7** `guardar_nota` / `buscar_notas` | **E:** la nota aparece en Notas y `buscar_notas("integrales")` la encuentra. | **A:** nota vacía no se guarda (sin crash). | CP01, CP06 |
| **R8** Esquemas JSON | **E:** los 11 esquemas son JSON válido con `name`, `description`, `parameters`. | **A:** una herramienta no disponible no aparece en la lista enviada al modelo. | AUT, CP22 |
| **R9** Confirmación en bloque | **E:** tarjeta con las N acciones; «Confirmar todo» ejecuta todas. | **A:** «Cancelar» no ejecuta ninguna; solo se ejecuta lo mostrado. | CP01, CP02, CP16 |
| **R10** Interruptor «Confirmaciones» | **E:** apagado, las acciones se ejecutan sin tarjeta. | **A:** el valor se conserva al cerrar y reabrir la app. | CP09 |
| **R11** Historial | **E:** cada ejecución muestra instrucción, hora, etapas y resultado por herramienta. | **A:** se conserva al reiniciar y «Borrar todo el historial» lo vacía con confirmación. | CP10 |
| **R12** Permisos capa 1 | **E:** cada permiso se pide al usar su función. | **A:** si se niega (incluso «no volver a preguntar») hay explicación y no hay crash. | CP19, CP20 |
| **R13** Permisos capa 2 | **E:** con calendario apagado en la app el modelo no recibe herramientas de calendario. | **A:** si el modelo intenta usarlas, el agente responde que la función está desactivada. | CP22 |
| **R14** Pantallas y modo oscuro | **E:** Inicio, Calendario, Agente, Notas y Ajustes son navegables desde la barra inferior. | **A:** el modo oscuro cambia el tema y se conserva; atrás y salir/volver conservan estado. | CP15, CP21, CP16 |
| **R15** Captura manual | **E:** cada hoja (evento, alarma, nota, recordatorio) guarda sin pasar por la IA. | **A:** tras usar el agente la captura manual sigue igual; campos vacíos se validan. | CP14, CP06 |
| **R16** Voz | **E:** el micrófono dicta (es-MX) y llena el campo; la respuesta se lee con TTS si está activada. | **A:** sin micrófono activado/permiso o sin servicios de voz, el botón se deshabilita con mensaje. | CP11, CP23 |
| **R17** Stack y red fuera del hilo principal | **E:** `libs.versions.toml` contiene el stack declarado. | **A:** StrictMode en debug no reporta red en el hilo principal durante CP01. | CP25, CP01 |
| **R18** Restricciones OpenAI | **E:** solo se acepta `gpt-4o-mini`, hay `max_tokens`, el consumo se registra y se ve en el chip. | **A:** al llegar a `OPENAI_BUDGET_USD` se bloquean nuevas llamadas; máx. 1 reintento. | CP12, CP13, CP25, AUT |
| **R19** `eliminar_evento` | **E:** el agente consulta y muestra el título e ID del evento y solo lo elimina al confirmar; el botón de Calendario también solicita confirmación. | **A:** cancelar conserva el evento, y un ID inexistente devuelve un mensaje claro. | CP28, AUT |
| **R20** `actualizar_nota` / `eliminar_nota` | **E:** el agente busca la nota, muestra título e ID y solo la edita o borra al confirmar; la edición conserva los campos no pedidos. | **A:** cancelar conserva la nota, y un ID inexistente o varias coincidencias no modifican nada. | CP29, AUT |
| **R21** Recordatorios pendientes | **E:** se listan en Inicio y con el agente, y se cancela solo el elegido (con confirmación en el agente); el aviso cancelado no llega. | **A:** sin pendientes o con un ID inexistente se muestra un mensaje claro sin cambios. | CP30, AUT |

**Accesibilidad transversal** (no ligada a un solo requisito): CP17 (texto al 200 %) y CP18 (TalkBack).

---

## 4. Riesgos

Impacto y probabilidad: Alto / Medio / Bajo.

| ID | Riesgo | Impacto | Probabilidad | Mitigación esperada | Casos |
|---|---|---|---|---|---|
| RS1 | La API key queda dentro del APK (se puede extraer). | Alto | Alta (inherente al diseño) | El APK no se distribuye ni se sube al repo; tope de gasto en la app y en el panel de OpenAI; `.env` ignorado. | CP25 |
| RS2 | El modelo interpreta mal fechas relativas («el viernes», «una hora antes», «mañana»). | Alto | Media | Fecha y zona horaria en el prompt de sistema, ISO-8601 validado y plan mostrado antes de confirmar. | CP01, CP04, CP05 |
| RS3 | El celular no tiene app Reloj compatible o no tiene cuenta de calendario. | Medio | Media | `resolveActivity` antes del intent de alarma con mensaje; calendario local o primero visible. | CP24 |
| RS4 | `SpeechRecognizer` no disponible sin servicios de Google. | Medio | Media | Se comprueba `isRecognitionAvailable` y se deshabilita el botón con mensaje. | CP23, CP11 |
| RS5 | Gasto excesivo o bucle de llamadas al LLM. | Alto | Baja | `MAX_PASOS`=5, `max_tokens`=400, máx. 1 reintento, `BudgetGuard`, historial recortado a 12 mensajes. | CP12, CP13, CP27, AUT |
| RS6 | Permisos negados permanentemente («no volver a preguntar») dejan la función inutilizable o provocan crash. | Medio | Media | Explicación y acceso a «Abrir ajustes del sistema»; la herramienta no se ofrece al modelo. | CP19, CP20 |
| RS7 | `AlarmClock.ACTION_SET_ALARM` solo programa hora del día (≤ 7 días): una alarma a más de 7 días se programaría en una fecha equivocada sin aviso. | Medio | Media | La app avisa o la rechaza; se ofrece recordatorio en su lugar. | CP05 |
| RS8 | Pérdida del plan pendiente por rotación o recreación de la actividad (ejecutar sin que el usuario vea el plan, o perderlo). | Medio | Media | Estado en `ViewModel`/`StateFlow`. | CP16, CP15 |
| RS9 | Textos recortados o controles inaccesibles con texto ampliado o TalkBack. | Medio | Media | Etiquetas `contentDescription`, áreas táctiles ≥ 48 dp, scroll. | CP17, CP18 |
| RS10 | Notificación del recordatorio no llega por optimización de batería o permiso. | Medio | Media | WorkManager + canal de notificaciones; se prueba con +2 min. | CP08 |
| RS11 | Borrar un evento distinto por coincidencia de título o eliminar una serie sin querer. | Alto | Media | Identificar por ID, mostrar el título del calendario, advertir sobre series y confirmar. | CP28, AUT |
| RS12 | Editar o borrar la nota equivocada, o perder contenido al editar un solo campo. | Alto | Media | Identificar por ID, mostrar título y cambios en el plan, confirmar y conservar los campos no enviados. | CP29, AUT |
| RS13 | Cancelar el recordatorio equivocado o que uno cancelado llegue de todos modos. | Alto | Baja | Identificar por ID, mostrar título y hora, confirmar y esperar la hora del aviso cancelado. | CP30, AUT |

---

## 5. Casos de prueba (fichas)

Convenciones: «Modo» = simulado (`LLM_MOCK=true`) salvo que diga real. **Autor/fecha/SHA/dispositivo**
de cada caso son los de la sección 1, salvo que se anote otra cosa. Todos los campos «real»,
«estado», «evidencia» y «defecto» se llenan después de ejecutar.

Frase de ejemplo (FE): «Agenda el examen de cálculo el viernes a las 10, ponme una alarma una hora
antes y anota que debo repasar integrales.»

### CP01 — Ruta feliz: frase de ejemplo completa

- **Cubre:** R1, R2, R4, R5, R7, R9, R17(A); riesgo RS2.
- **Categoría:** Ruta feliz.
- **Modo:** simulado; se repite una vez en modo real (humo, con autorización, ~0.001 USD).
- **Precondiciones y datos:** app instalada con `./gradlew installDebug`; permisos de calendario concedidos; interruptores Calendario y Confirmaciones encendidos; app Reloj instalada; historial vacío; anotar la fecha del «viernes» esperado.
- **Pasos:**
  1. Abrir la app y tocar el botón central «Agente».
  2. Escribir la FE en el campo «Escribe o dicta una instrucción…» y tocar «Enviar instrucción».
  3. Observar el texto «El agente está trabajando…» y la tarjeta «El agente propone 3 acción(es)».
  4. Verificar que la tarjeta lista crear_evento (viernes 10:00), poner_alarma (09:00) y guardar_nota (repasar integrales).
  5. Tocar «Confirmar todo».
  6. Abrir la app Calendario del teléfono y verificar el evento (título, fecha, hora).
  7. Abrir la app Reloj y verificar la alarma a las 09:00.
  8. Volver a Agenda IA → Notas y verificar la nota; buscar «integrales».
- **Resultado esperado:** respuesta en ≤ 30 s; 3 acciones en la tarjeta; tras confirmar, evento en el calendario a las 10:00 (America/Mexico_City), alarma a las 09:00 en Reloj, nota encontrada con la búsqueda; mensaje final del agente; sin errores de StrictMode en logcat.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_ (aprobado / fallido / bloqueado / no aplica)
- **Evidencia:** `docs/img/01-cp01-plan-tres-acciones.png`, `docs/img/02-cp01-evento-calendario.png`, `docs/img/03-cp01-alarma-reloj.png`, `docs/img/04-cp01-nota-buscada.png`
- **Defecto asociado:** _pendiente_

### CP02 — Alterna: cancelar el plan

- **Cubre:** R9 (A).
- **Categoría:** Alterna / límite.
- **Modo:** simulado.
- **Precondiciones y datos:** las de CP01; contar eventos y notas antes de empezar.
- **Pasos:**
  1. Enviar la FE en el chat del agente.
  2. Cuando aparezca la tarjeta del plan, tocar «Cancelar».
  3. Revisar el calendario del teléfono, la app Reloj y la pantalla Notas.
  4. Abrir Historial y buscar la ejecución.
- **Resultado esperado:** no se crea ningún evento, alarma ni nota; el agente informa que se canceló; el historial marca la ejecución como «Cancelado».
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/05-cp02-plan-cancelado.png`, `docs/img/06-cp02-historial-cancelado.png`
- **Defecto asociado:** _pendiente_

### CP03 — Alterna: sin red

- **Cubre:** R1 (A); R18 (máx. 1 reintento).
- **Categoría:** Alterna / límite.
- **Modo:** **real** (en modo simulado no hay red que fallar). Costo esperado: 0 USD, la solicitud no sale.
- **Precondiciones y datos:** `LLM_MOCK=false`, key válida en `.env`; poner el celular en modo avión (Wi-Fi y datos apagados).
- **Pasos:**
  1. Activar modo avión.
  2. En el chat del agente, enviar «Anota que debo comprar tinta».
  3. Esperar la respuesta (máximo 30 s) y observar el mensaje.
  4. Desactivar modo avión y enviar la misma instrucción de nuevo.
  5. Revisar Ajustes → chip de consumo.
- **Resultado esperado:** mensaje de error claro en español, sin cierre de la app, campo de texto utilizable; ningún bucle de reintentos (máx. 1 reintento y solo ante 429/5xx); con red restablecida el agente responde con normalidad; el consumo no sube por la solicitud fallida.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/07-cp03-sin-red-error.png`
- **Defecto asociado:** _pendiente_

### CP04 — Alterna: fecha en el pasado

- **Cubre:** R4 (A); riesgo RS2.
- **Categoría:** Alterna / límite.
- **Modo:** simulado (guion con fecha pasada) y, si el dueño de la key lo autoriza, una instrucción real.
- **Precondiciones y datos:** calendario permitido; fecha de hoy conocida.
- **Pasos:**
  1. En el chat, enviar «Agenda una reunión de prueba el 1 de enero de 2020 a las 10».
  2. Observar el plan o la respuesta del agente.
  3. Si hay tarjeta, tocar «Confirmar todo».
  4. En el calendario del teléfono, buscar el evento.
  5. Repetir en Calendario → «Nuevo evento» con fecha pasada (captura manual).
- **Resultado esperado:** el agente advierte que la fecha es pasada y pide confirmación o corrección; no se crea silenciosamente un evento en fecha equivocada (por ejemplo, otro año). Se documenta cuál comportamiento ocurre. La app no se cierra.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/08-cp04-fecha-pasada.png`
- **Defecto asociado:** _pendiente_

### CP05 — Límite: alarma a más de 7 días

- **Cubre:** R5 (A); riesgo RS7 y RS2.
- **Categoría:** Alterna / límite.
- **Modo:** simulado.
- **Precondiciones y datos:** app Reloj instalada; fecha de hoy conocida.
- **Pasos:**
  1. Enviar «Ponme una alarma para dentro de 10 días a las 8 de la mañana».
  2. Observar el plan y tocar «Confirmar todo» si aparece.
  3. Abrir la app Reloj y revisar la alarma programada.
  4. Repetir con una alarma a ≤ 7 días («en 3 días a las 8») como control.
- **Resultado esperado:** la app avisa que las alarmas solo admiten hora del día dentro de 7 días (o rechaza/redirige a un recordatorio); no queda una alarma a una fecha incorrecta sin aviso. El control a 3 días se programa bien.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/09-cp05-alarma-10-dias.png`, `docs/img/10-cp05-alarma-3-dias.png`
- **Defecto asociado:** _pendiente_

### CP06 — Límite: nota vacía

- **Cubre:** R7 (A), R15 (A).
- **Categoría:** Alterna / límite.
- **Modo:** simulado.
- **Precondiciones y datos:** pantalla Notas abierta; N notas existentes anotadas.
- **Pasos:**
  1. En Notas, tocar «Nueva nota».
  2. Dejar título y contenido vacíos y tocar «Guardar».
  3. Escribir solo espacios en el contenido y tocar «Guardar».
  4. En el chat del agente, enviar «Anota» (sin contenido) y observar la respuesta.
  5. Contar las notas.
- **Resultado esperado:** no se guarda una nota vacía; se muestra validación o el botón queda deshabilitado; el agente pide el contenido; el contador de notas no cambia y no hay crash.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/11-cp06-nota-vacia.png`
- **Defecto asociado:** _pendiente_

### CP07 — Ruta feliz: consultar eventos

- **Cubre:** R3 (E).
- **Categoría:** Ruta feliz.
- **Modo:** simulado.
- **Precondiciones y datos:** crear a mano en el calendario del teléfono 2 eventos ficticios para el próximo viernes («Evento de prueba A» 09:00, «Evento de prueba B» 15:00); permiso de calendario concedido.
- **Pasos:**
  1. En el chat del agente, enviar «¿Qué tengo el viernes?».
  2. Observar si aparece tarjeta de confirmación.
  3. Leer la respuesta y compararla con la app Calendario del teléfono.
- **Resultado esperado:** no hay tarjeta (herramienta de solo lectura); la respuesta lista los dos eventos con su hora; coincide con el calendario real.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/12-cp07-consulta-viernes.png`
- **Defecto asociado:** _pendiente_

### CP08 — Recordatorio con notificación a +2 minutos

- **Cubre:** R6 (E); riesgo RS10.
- **Categoría:** Ruta feliz.
- **Modo:** simulado.
- **Precondiciones y datos:** permiso de notificaciones concedido; interruptor Notificaciones encendido; anotar la hora actual del teléfono (HH:MM).
- **Pasos:**
  1. En el chat, enviar «Recuérdame tomar agua en 2 minutos».
  2. Confirmar el plan con «Confirmar todo».
  3. Bloquear la pantalla y esperar 2 minutos.
  4. Observar la notificación en la bandeja.
  5. Repetir desde Inicio → «Nuevo recordatorio» (captura manual) con +2 min.
- **Resultado esperado:** llega una notificación del canal «Recordatorios» con el texto indicado, en ±1 min de la hora pedida; la captura manual también dispara la notificación.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/13-cp08-notificacion-recordatorio.png`
- **Defecto asociado:** _pendiente_

### CP09 — Confirmaciones apagadas

- **Cubre:** R10 (E y A).
- **Categoría:** Alterna.
- **Modo:** simulado.
- **Precondiciones y datos:** permisos concedidos.
- **Pasos:**
  1. Ir a Ajustes → ASISTENTE y apagar «Confirmaciones».
  2. En el chat, enviar «Anota que debo llamar al dentista».
  3. Observar que no aparece tarjeta y revisar Notas.
  4. Cerrar la app por completo (deslizar desde recientes) y reabrirla.
  5. Revisar que «Confirmaciones» sigue apagado.
  6. Volver a encenderlo y repetir el paso 2.
- **Resultado esperado:** apagado, la nota se guarda sin tarjeta; el valor se conserva tras reiniciar; encendido, vuelve a aparecer la tarjeta.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/14-cp09-confirmaciones-apagadas.png`
- **Defecto asociado:** _pendiente_

### CP10 — Historial

- **Cubre:** R11 (E y A).
- **Categoría:** Ruta feliz.
- **Modo:** simulado.
- **Precondiciones y datos:** haber ejecutado CP01 y CP02 (una completada y una cancelada).
- **Pasos:**
  1. Ir a Ajustes → DATOS → «Historial del agente».
  2. Verificar que aparecen las ejecuciones con instrucción y hora.
  3. Expandir la de CP01 («Mostrar pasos») y revisar la línea de tiempo (Interpretando → Plan → Confirmado → Ejecutando X → Respuesta) y el resultado por herramienta.
  4. Cerrar la app por completo y reabrir; revisar que el historial persiste.
  5. Tocar «Borrar todo el historial», leer el diálogo, probar «Cancelar» y luego «Borrar».
- **Resultado esperado:** estados «Completado» y «Cancelado» correctos; cada herramienta con «Correcto» o «Falló»; persiste tras reiniciar; borrar pide confirmación y deja la pantalla «Sin ejecuciones todavía».
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/15-cp10-historial-pasos.png`, `docs/img/16-cp10-historial-vacio.png`
- **Defecto asociado:** _pendiente_

### CP11 — Voz: dictado y lectura

- **Cubre:** R16 (E); riesgo RS4.
- **Categoría:** Ruta feliz.
- **Modo:** simulado.
- **Precondiciones y datos:** permiso de micrófono concedido; Micrófono encendido en Ajustes; «Leer respuestas en voz alta» encendido; volumen medio; lugar silencioso.
- **Pasos:**
  1. En el chat, tocar «Dictar por voz».
  2. Decir «Anota que debo repasar integrales».
  3. Verificar que el campo se llena y tocar «Enviar instrucción».
  4. Escuchar la respuesta del agente.
  5. Apagar «Leer respuestas en voz alta» y repetir el envío.
- **Resultado esperado:** aparece «Escuchando…», el texto dictado llena el campo (es-MX); la respuesta se lee en voz alta con la opción encendida y queda en silencio con la opción apagada.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/17-cp11-dictado.png`
- **Defecto asociado:** _pendiente_

### CP12 — Consumo de IA visible en el chip

- **Cubre:** R18 (E); riesgo RS5.
- **Categoría:** Compatibilidad / entorno (modo real).
- **Modo:** **real**, 3 instrucciones (~0.003 USD en total).
- **Precondiciones y datos:** autorización del dueño de la key; `OPENAI_BUDGET_USD=2.00`; anotar el valor inicial del chip «IA: x / y USD · n solicitudes».
- **Pasos:**
  1. Abrir el chat y anotar el chip (en modo simulado muestra «Modo simulado · sin costo»).
  2. Enviar «Anota que compré pan».
  3. Anotar el chip; repetir con otras 2 instrucciones simples.
  4. Comparar el incremento por instrucción con el máximo de 0.001 USD.
- **Resultado esperado:** el chip incrementa solicitudes y costo con cada llamada; el modelo usado es gpt-4o-mini; ninguna instrucción simple supera ~0.001 USD; en modo simulado el costo no cambia.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/18-cp12-chip-consumo.png`
- **Defecto asociado:** _pendiente_

### CP13 — Tope de gasto

- **Cubre:** R18 (A); riesgo RS5.
- **Categoría:** Alterna / límite (modo real).
- **Modo:** **real**, ≤ 3 instrucciones.
- **Precondiciones y datos:** autorización del dueño de la key; reinstalar con `OPENAI_BUDGET_USD=0.001` (o un valor cercano al gasto acumulado del chip).
- **Pasos:**
  1. Instalar la compilación con el tope bajo y abrir el chat.
  2. Enviar instrucciones simples hasta que el chip se acerque o alcance el tope.
  3. Enviar una instrucción más cuando el gasto ya alcanzó el tope.
  4. Revisar logcat para confirmar que no salió una solicitud nueva.
  5. Restaurar `OPENAI_BUDGET_USD=2.00` en `.env`.
- **Resultado esperado:** al alcanzar el tope, la app muestra un mensaje claro de límite alcanzado y no hace nuevas llamadas; no hay cierre ni bucle; el consumo no sigue aumentando.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/19-cp13-tope-gasto.png`
- **Defecto asociado:** _pendiente_

### CP14 — Regresión: captura manual tras usar el agente

- **Cubre:** R15 (E y A).
- **Categoría:** Regresión.
- **Modo:** simulado.
- **Precondiciones y datos:** haber ejecutado CP01 en la misma sesión.
- **Pasos:**
  1. Ir a Calendario → «Nuevo evento», llenar «Nombre del evento» («Evento manual de prueba»), fecha, hora y duración, y tocar «Guardar».
  2. Verificar el evento en Calendario y en la app Calendario del teléfono.
  3. En Notas → «Nueva nota», crear «Nota manual de prueba» con contenido y categoría.
  4. En Inicio → accesos rápidos, crear una «Nueva alarma» y un «Nuevo recordatorio» manuales.
  5. Verificar la alarma en Reloj y la notificación del recordatorio.
  6. Revisar que el historial del agente no registró estas capturas manuales.
- **Resultado esperado:** las cuatro hojas guardan sin pasar por la IA, con título, fecha, hora y categoría correctos; el consumo de IA no cambia; nada del agente se rompe.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/20-cp14-captura-manual-evento.png`, `docs/img/21-cp14-captura-manual-nota.png`
- **Defecto asociado:** _pendiente_

### CP15 — Navegación y estado: atrás, salir y volver

- **Cubre:** R14 (E y A); riesgo RS8.
- **Categoría:** Navegación y estado.
- **Modo:** simulado.
- **Precondiciones y datos:** chat del agente con una conversación previa (CP01).
- **Pasos:**
  1. Recorrer la barra inferior: Inicio → Calendario → Agente → Notas → Ajustes, verificando el título de cada pantalla.
  2. En Ajustes abrir «Historial del agente» y pulsar atrás (botón del sistema y flecha «Regresar»).
  3. Volver al Agente y comprobar que la conversación sigue.
  4. Enviar a segundo plano con Inicio del sistema, esperar 30 s y volver.
  5. Cerrar desde recientes y reabrir.
  6. Pulsar atrás en la pantalla de inicio de la app.
- **Resultado esperado:** navegación correcta sin duplicar pantallas; atrás regresa a la pantalla previa lógica y desde la raíz sale de la app; al volver de segundo plano el estado se conserva; tras cerrar desde recientes la app abre limpia, sin crash y con datos persistidos (notas, historial, ajustes).
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/22-cp15-navegacion.png`
- **Defecto asociado:** _pendiente_

### CP16 — Navegación y estado: rotación con plan pendiente

- **Cubre:** R9, R14 (A); riesgo RS8.
- **Categoría:** Navegación y estado.
- **Modo:** simulado.
- **Precondiciones y datos:** rotación automática activada en el celular. Si la app tiene la orientación fija, registrarlo y sustituir la rotación por «cambiar tamaño de fuente con el plan abierto» o «modo oscuro con el plan abierto».
- **Pasos:**
  1. Enviar la FE y esperar la tarjeta del plan (sin confirmar).
  2. Rotar el celular a horizontal.
  3. Verificar que la tarjeta con las 3 acciones sigue visible.
  4. Rotar de regreso a vertical.
  5. Tocar «Confirmar todo» y verificar el resultado.
  6. Repetir con una nueva FE: rotar, y tocar «Cancelar».
- **Resultado esperado:** el plan pendiente se conserva tras rotar; no se ejecuta nada solo por rotar; confirmar ejecuta las 3 acciones una sola vez (sin duplicados); cancelar no ejecuta nada.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/23-cp16-rotacion-plan.png`
- **Defecto asociado:** _pendiente_

### CP17 — Accesibilidad: texto ampliado al 200 %

- **Cubre:** riesgo RS9; R14.
- **Categoría:** Accesibilidad.
- **Modo:** simulado.
- **Precondiciones y datos:** Ajustes del teléfono → Accesibilidad → Tamaño de fuente al máximo (o escala de fuente 2.0 con `adb shell settings put system font_scale 2.0`); restaurar a 1.0 al terminar.
- **Pasos:**
  1. Con fuente al 200 %, abrir Inicio y revisar títulos, tarjeta y accesos rápidos.
  2. Abrir el chat, enviar la FE y revisar la tarjeta del plan y el botón «Confirmar todo».
  3. Abrir Notas, Calendario y Ajustes y recorrerlos con scroll.
  4. Abrir una hoja de captura («Nuevo evento») y verificar que «Guardar» es alcanzable.
  5. Restaurar la escala de fuente a 1.0.
- **Resultado esperado:** ningún texto crítico queda recortado o superpuesto; todos los botones son visibles y tocables (con scroll si hace falta); las hojas y la tarjeta de confirmación siguen siendo operables.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/24-cp17-fuente-200-inicio.png`, `docs/img/25-cp17-fuente-200-plan.png`
- **Defecto asociado:** _pendiente_

### CP18 — Accesibilidad: TalkBack

- **Cubre:** riesgo RS9; R9, R16.
- **Categoría:** Accesibilidad.
- **Modo:** simulado.
- **Precondiciones y datos:** TalkBack activado en el celular (Ajustes → Accesibilidad); volumen audible; saber el gesto para desactivarlo.
- **Pasos:**
  1. Abrir el chat con TalkBack activo.
  2. Explorar con un dedo el botón de enviar y verificar que anuncia «Enviar instrucción».
  3. Explorar el botón del micrófono y verificar que anuncia «Dictar por voz» (y «Detener dictado» durante la escucha).
  4. Escribir la FE y enviarla con doble toque.
  5. Explorar la tarjeta del plan: verificar que se leen las acciones y que «Confirmar todo» y «Cancelar» tienen nombre y rol de botón.
  6. Confirmar con doble toque y escuchar el anuncio del resultado.
  7. Revisar el orden de foco de la barra inferior (5 destinos con su nombre).
  8. Desactivar TalkBack.
- **Resultado esperado:** los controles tienen etiqueta hablada coherente con `strings.xml` (sin «sin etiqueta» ni «botón» a secas); el orden de foco es lógico; las áreas táctiles son ≥ 48 dp; el plan y el resultado se pueden operar y entender sin ver la pantalla.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/26-cp18-talkback-enviar.png` (captura con foco visible) y nota de lo escuchado.
- **Defecto asociado:** _pendiente_

### CP19 — Entorno: permiso denegado

- **Cubre:** R12 (E y A), R6 (A); riesgo RS6.
- **Categoría:** Compatibilidad / entorno.
- **Modo:** simulado.
- **Precondiciones y datos:** reinstalar o limpiar permisos (`adb shell pm reset-permissions` o «Permisos» de la app) para que calendario, micrófono y notificaciones estén sin conceder.
- **Pasos:**
  1. Abrir Calendario y verificar el aviso «Permiso de calendario»; tocar «Conceder permiso» y elegir «No permitir».
  2. Verificar la explicación y que la app no se cierra.
  3. En el chat, tocar «Dictar por voz» y negar el micrófono; leer «Sin permiso de micrófono no se puede dictar…».
  4. En Ajustes, ver «Permiso de Android: No concedido» y tocar «Conceder»; negar notificaciones.
  5. Enviar «Recuérdame algo en 2 minutos» y observar la respuesta del agente.
  6. Conceder el permiso de calendario esta vez y verificar que la pantalla se actualiza.
- **Resultado esperado:** cada permiso se pide al usar su función; al negarlos hay explicación y no hay crash; las herramientas sin permiso no se ofrecen o responden con mensaje claro; al conceder, la función se habilita.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/27-cp19-permiso-calendario-negado.png`, `docs/img/28-cp19-mic-sin-permiso.png`
- **Defecto asociado:** _pendiente_

### CP20 — Entorno: permiso negado permanentemente

- **Cubre:** R12 (A); riesgo RS6.
- **Categoría:** Compatibilidad / entorno.
- **Modo:** simulado.
- **Precondiciones y datos:** permiso de notificaciones o calendario sin conceder.
- **Pasos:**
  1. Negar el mismo permiso dos veces seguidas (en Android 11+, la segunda negación equivale a «no volver a preguntar»).
  2. Volver a tocar «Conceder» y observar que ya no aparece el diálogo del sistema.
  3. Tocar «Abrir ajustes del sistema» y conceder el permiso desde allí.
  4. Regresar a la app y comprobar que la función ya está habilitada.
- **Resultado esperado:** no hay crash ni botón muerto; se muestra cómo corregirlo («Abrir ajustes del sistema»); al regresar tras conceder, el estado se refresca.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/29-cp20-permiso-permanente.png`
- **Defecto asociado:** _pendiente_

### CP21 — Entorno: modo oscuro

- **Cubre:** R14 (A).
- **Categoría:** Compatibilidad / entorno.
- **Modo:** simulado.
- **Precondiciones y datos:** tema claro inicial.
- **Pasos:**
  1. En Ajustes → APARIENCIA, encender «Modo oscuro».
  2. Recorrer Inicio, Calendario, Agente (con tarjeta de plan), Notas e Historial y verificar contraste y legibilidad.
  3. Cerrar la app desde recientes y reabrir.
  4. Apagar «Modo oscuro» y verificar que vuelve el tema claro.
- **Resultado esperado:** el tema cambia en todas las pantallas sin texto ilegible; el ajuste se conserva al reiniciar; apagarlo restaura el tema claro.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/30-cp21-modo-oscuro-inicio.png`, `docs/img/31-cp21-modo-oscuro-plan.png`
- **Defecto asociado:** _pendiente_

### CP22 — Entorno: interruptor de función apagado

- **Cubre:** R3 (A), R13 (E y A), R8 (A).
- **Categoría:** Compatibilidad / entorno.
- **Modo:** simulado.
- **Precondiciones y datos:** permisos de Android concedidos.
- **Pasos:**
  1. En Ajustes → PERMISOS Y AUTORIZACIONES, apagar «Calendario».
  2. En el chat, enviar «¿Qué tengo el viernes?» y luego la FE.
  3. Observar la respuesta y el plan propuesto.
  4. Revisar el historial de la ejecución.
  5. Encender «Calendario» de nuevo y apagar «Notificaciones»; enviar «Recuérdame algo en 2 minutos».
  6. Restaurar los interruptores.
- **Resultado esperado:** con el calendario apagado el modelo no recibe `consultar_eventos` ni `crear_evento`; el agente dice que la función está desactivada y no crea evento (la alarma y la nota de la FE sí pueden proponerse); lo mismo con notificaciones y `crear_recordatorio`.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/32-cp22-calendario-desactivado.png`
- **Defecto asociado:** _pendiente_

### CP23 — Entorno: sin servicios de voz

- **Cubre:** R16 (A); riesgo RS4.
- **Categoría:** Compatibilidad / entorno.
- **Modo:** simulado.
- **Precondiciones y datos:** celular con los servicios de reconocimiento de voz desactivados (deshabilitar la app «Google» / servicio de voz en Ajustes → Apps, o usar un celular sin servicios de Google). Si no es posible reproducirlo sin riesgo, registrar `no aplica` con justificación y probar solo «Micrófono» apagado en Ajustes.
- **Pasos:**
  1. Abrir el chat del agente.
  2. Observar el botón de micrófono (¿habilitado?, ¿mensaje «Micrófono desactivado o no disponible»?).
  3. Si está habilitado, tocarlo y observar el mensaje «El reconocimiento de voz no está disponible en este teléfono.».
  4. Apagar «Micrófono» en Ajustes y volver al chat.
  5. Restaurar la configuración del servicio de voz.
- **Resultado esperado:** el botón se deshabilita o muestra un mensaje claro; no hay cierre ni congelamiento; con «Micrófono» apagado el botón queda deshabilitado; el chat por texto sigue funcionando.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/33-cp23-voz-no-disponible.png`
- **Defecto asociado:** _pendiente_

### CP24 — Entorno: sin app Reloj o sin cuenta de calendario

- **Cubre:** R4 (A), R5 (A); riesgo RS3.
- **Categoría:** Compatibilidad / entorno.
- **Modo:** simulado.
- **Precondiciones y datos:** si el celular de pruebas sí tiene Reloj y calendario, deshabilitar temporalmente la app Reloj (`adb shell pm disable-user --user 0 <paquete>`) y/o quitar las cuentas de calendario; restaurar al terminar. Si no se puede, registrar `no aplica` con justificación.
- **Pasos:**
  1. Con la app Reloj deshabilitada, enviar «Ponme una alarma mañana a las 7» y confirmar.
  2. Observar el mensaje del agente.
  3. Sin cuenta de calendario, enviar «Agenda una prueba mañana a las 10» y confirmar.
  4. Observar si se usa un calendario local o se muestra un error claro.
  5. Restaurar Reloj y cuentas.
- **Resultado esperado:** mensaje claro de que no hay app compatible para la alarma (sin crash ni `ActivityNotFoundException`); el evento se guarda en un calendario local o se explica por qué no se pudo; el historial registra el fallo como «Falló».
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/34-cp24-sin-reloj.png`
- **Defecto asociado:** _pendiente_

### CP25 — Seguridad y configuración: key fuera del repo, modelo permitido, stack

- **Cubre:** R17 (E), R18 (E); riesgo RS1.
- **Categoría:** Compatibilidad / entorno (configuración).
- **Modo:** simulado (sin costo).
- **Precondiciones y datos:** repositorio clonado y APK de depuración generada (esto último en la fase de ejecución, no en este plan).
- **Pasos:**
  1. Buscar secretos en el árbol: `grep -rE "sk-[A-Za-z0-9]{10,}|OPENAI_API_KEY=.+" .` y verificar que solo coincide `.env` (ignorado por Git).
  2. Confirmar con `.gitignore` que `.env`, `local.properties`, `*.apk` están ignorados.
  3. Abrir `gradle/libs.versions.toml` y verificar Kotlin + corrutinas, Compose, ViewModel, Ktor + OkHttp, kotlinx.serialization, Room y DataStore.
  4. Cambiar `OPENAI_MODEL` a otro valor (por ejemplo `gpt-4o`) y verificar que la configuración falla al arrancar con mensaje claro; restaurar `gpt-4o-mini`.
  5. Documentar la limitación de la key dentro del APK (RS1) en los hallazgos como riesgo aceptado.
- **Resultado esperado:** ninguna key en el repo; el stack coincide con el declarado; solo se acepta `gpt-4o-mini`; se registra que la key del APK es un riesgo aceptado para la demo.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/35-cp25-grep-secretos.png`, `docs/img/36-cp25-libs-versions.png`
- **Defecto asociado:** _pendiente_

### CP26 — Compatibilidad: IDs de herramienta y orden del plan en una instrucción de dos herramientas

- **Cubre:** R2 (E), R9 (E).
- **Categoría:** Ruta feliz (variante).
- **Modo:** simulado.
- **Precondiciones y datos:** permisos concedidos.
- **Pasos:**
  1. Enviar «Anota que debo estudiar física y recuérdame en 2 minutos».
  2. Verificar que la tarjeta dice «El agente propone 2 acción(es)» y el orden de las acciones.
  3. Confirmar y verificar nota y notificación.
- **Resultado esperado:** 2 acciones en la tarjeta; ambas se ejecutan al confirmar; cada una aparece en el historial.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** `docs/img/37-cp26-plan-dos-acciones.png`
- **Defecto asociado:** _pendiente_

### CP27 — Límite: modelo que siempre pide herramientas (`MAX_PASOS`)

- **Cubre:** R2 (A); riesgo RS5.
- **Categoría:** Alterna / límite.
- **Modo:** automática con `MockEngine`/`FakeLlm`; en el celular, si el guion simulado incluye el caso, se repite visualmente.
- **Precondiciones y datos:** prueba unitaria del ciclo del agente (ver sección 6); en el celular, guion simulado de «bucle» si existe.
- **Pasos:**
  1. Ejecutar `./gradlew testDebugUnitTest` y localizar la prueba del ciclo del agente que simula un modelo que siempre devuelve tool calls.
  2. Verificar que el ciclo se detiene exactamente en 5 pasos.
  3. En el celular (si hay guion): enviar la instrucción de bucle y leer el mensaje «Me detuve tras 5 pasos para no gastar de más. Revisa el historial.».
- **Resultado esperado:** el ciclo nunca pasa de 5 pasos, devuelve un mensaje explicativo y deja la ejecución registrada en el historial.
- **Resultado real:** _pendiente_
- **Estado:** _pendiente_
- **Evidencia:** salida de la prueba (`docs/img/38-cp27-prueba-max-pasos.png`) y, si aplica, captura del mensaje.
- **Defecto asociado:** _pendiente_

### CP28 — Borrar evento con el agente y desde la pantalla

- **Cubre:** R19 (E y A), RS11.
- **Categoría:** Ruta feliz, alterna y accesibilidad del control de borrado.
- **Autor, fecha, SHA, versión y dispositivo/API:** usar los datos de la sección 1. Registrar aquí cualquier variación.
- **Modo:** simulado, en un Android físico con permisos de lectura y escritura, Calendario y Confirmaciones activos en Ajustes.
- **Precondiciones y datos:** crear tres eventos desechables el mismo día con títulos distintos, «QA28 Agente», «QA28 Pantalla» y «QA28 Control». Usar eventos sin recurrencia.
- **Pasos:**
  1. Pedir «Borra el evento QA28 Agente hoy». Verificar que el plan identifica el evento por su título e ID y advierte sobre las series.
  2. Pulsar «Cancelar» y verificar en Calendario que los tres eventos siguen presentes.
  3. Repetir la petición, pulsar «Confirmar todo» y verificar que solo desaparece «QA28 Agente».
  4. En la pestaña Calendario, localizar el control accesible «Eliminar evento QA28 Pantalla». Abrir el diálogo, cancelar y verificar que el evento sigue visible.
  5. Abrir de nuevo el diálogo, pulsar «Eliminar» y verificar que desaparece «QA28 Pantalla» y se conserva «QA28 Control». Retirar el evento de control al terminar.
  6. Ejecutar `CalendarToolsTest` y comprobar que un ID inexistente produce «No se encontró el evento» y que `consultar_eventos` devuelve IDs.
- **Resultado esperado:** ambos flujos borran únicamente el evento confirmado. Cancelar conserva los datos y la lista de Calendario se actualiza tras el borrado.
- **Resultado real:** _pendiente_.
- **Estado:** _pendiente_.
- **Evidencia:** registrar las capturas del plan, diálogo y lista final cuando se ejecute el QA formal.
- **Defecto asociado y decisión:** _pendiente_.

### CP29 — Editar y borrar una nota con el agente

- **Cubre:** R20 (E y A), RS12.
- **Categoría:** Ruta feliz y alterna (cancelar, nota inexistente).
- **Autor, fecha, SHA, versión y dispositivo/API:** usar los datos de la sección 1. Registrar aquí cualquier variación.
- **Modo:** simulado, en un Android físico, con Confirmaciones activas en Ajustes.
- **Precondiciones y datos:** crear en Notas dos notas desechables: «QA29 Editar» con contenido «version uno» y «QA29 Control» con contenido «no tocar».
- **Pasos:**
  1. Pedir «Edita la nota QA29 Editar: version dos». Verificar que el plan muestra el título, el ID y el contenido nuevo.
  2. Pulsar «Cancelar» y comprobar en Notas que el contenido sigue siendo «version uno».
  3. Repetir la petición, pulsar «Confirmar todo» y comprobar que cambió el contenido y se conservaron el título y la categoría.
  4. Pedir «Borra la nota QA29 Editar», confirmar y comprobar que solo desaparece esa nota.
  5. Pedir «Borra la nota QA29 Inexistente» y comprobar el mensaje de que no se encontró, sin tarjeta de confirmación.
  6. Retirar «QA29 Control» al terminar.
- **Resultado esperado:** solo cambia o se borra la nota confirmada; cancelar y una nota inexistente no modifican nada.
- **Resultado real:** _pendiente_.
- **Estado:** _pendiente_.
- **Evidencia:** registrar las capturas del plan y de la lista final cuando se ejecute el QA formal.
- **Defecto asociado y decisión:** _pendiente_.

### CP30 — Ver y cancelar recordatorios pendientes

- **Cubre:** R21 (E y A), RS13.
- **Categoría:** Ruta feliz, alterna (cancelar el plan, lista vacía) y accesibilidad del botón por fila.
- **Autor, fecha, SHA, versión y dispositivo/API:** usar los datos de la sección 1. Registrar aquí cualquier variación.
- **Modo:** simulado, en un Android físico, con permiso de notificaciones y Confirmaciones activas.
- **Precondiciones y datos:** sin recordatorios pendientes. Crear desde Inicio → Nuevo recordatorio «QA30 Hoja» y «QA30 Agente», ambos para dentro de al menos 10 minutos.
- **Pasos:**
  1. Abrir Inicio → Recordatorios pendientes y comprobar que aparecen los dos con su fecha y hora.
  2. Pulsar «Cancelar» en la fila «QA30 Hoja» y comprobar que desaparece solo esa fila.
  3. Pedir al agente «Qué recordatorios tengo» y comprobar que lista «QA30 Agente».
  4. Pedir «Cancela el recordatorio QA30 Agente», pulsar «Cancelar» en el plan y comprobar que sigue pendiente.
  5. Repetir, pulsar «Confirmar todo» y comprobar que la hoja muestra que no hay pendientes.
  6. Esperar a la hora programada y comprobar que no llega ninguna notificación.
- **Resultado esperado:** solo se cancela el recordatorio elegido y los cancelados no notifican.
- **Resultado real:** _pendiente_.
- **Estado:** _pendiente_.
- **Evidencia:** registrar las capturas de la hoja y del plan cuando se ejecute el QA formal.
- **Defecto asociado y decisión:** _pendiente_.

**Cobertura por categoría (para verificar el mínimo de LA §7):** ruta feliz (CP01, CP07, CP08, CP10, CP11, CP26) · alterna/límite (CP02, CP03, CP04, CP05, CP06, CP09, CP13, CP27) · regresión (CP14) · navegación y estado (CP15, CP16) · accesibilidad (CP17 texto 200 %, CP18 TalkBack) · compatibilidad/entorno (CP12, CP19–CP25). Un caso bloqueado **no** cuenta como ejecutado.

---

## 6. Pruebas automáticas

| Comando | Dónde corre | Qué cubre | Archivos de prueba |
|---|---|---|---|
| `./gradlew testDebugUnitTest` | JVM de la laptop, sin celular y sin red | Esquemas de herramientas (R8), `consultar_eventos`/`crear_evento`/`eliminar_evento` (R3, R4, R19), `actualizar_nota`/`eliminar_nota` (R20), `listar_recordatorios`/`cancelar_recordatorio` (R21), alarmas y regla de ≤ 7 días (R5), recordatorios (R6), notas (R7), historial (R11), permisos de dos capas (R12, R13), ciclo del agente con plan, una confirmación y `MAX_PASOS`=5 (R2, R9, R10), cliente OpenAI con `MockEngine`: modelo, `max_tokens`, un solo reintento, registro de consumo y `BudgetGuard` (R18). | `app/src/test/java/mx/ipn/escom/agendaia/calendar/CalendarToolsTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/alarms/AlarmPlannerTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/alarms/PonerAlarmaToolTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/reminders/CrearRecordatorioToolTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/notes/NotesTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/history/HistoryRepositoryTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/core/permissions/AppPermissionsTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/agent/AgentLoopTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/llm/OpenAiClientTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/llm/CostControlsTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/llm/FakeLlmTest.kt`<br>`app/src/test/java/mx/ipn/escom/agendaia/tools/ToolRegistryTest.kt` |
| `./gradlew connectedDebugAndroidTest` | **Celular físico conectado por USB** (`adb devices` debe listarlo; nunca emulador) | Room en dispositivo real: DAOs de notas e historial, esquema y persistencia (R7, R11). | `app/src/androidTest/java/mx/ipn/escom/agendaia/data/AppDatabaseTest.kt` |

Reglas: las pruebas no hacen llamadas reales a OpenAI (cero costo). Al terminar se registra el
resultado (nº de pruebas, fallos, SHA) en «Resultados». Una prueba automática verde **no
sustituye** los casos manuales de la sección 5. CP27 (`MAX_PASOS`) se cubre con
`AgentLoopTest`, porque el modelo real no se puede forzar a pedir herramientas sin fin.

---

## 7. Resultados

_pendiente_ — tabla resumen a llenar tras ejecutar:

| Caso | Estado | Evidencia | Defecto |
|---|---|---|---|
| CP01 … CP30 | _pendiente_ | _pendiente_ | _pendiente_ |

Pruebas automáticas: `testDebugUnitTest` _pendiente_; `connectedDebugAndroidTest` _pendiente_.
Consumo real total de IA durante la QA (chip y panel de OpenAI): _pendiente_.

## 8. Hallazgos

_pendiente_ — un bloque por defecto, sin duplicar issues:

```text
H<n> — <título>
Caso(s): CPxx
Pasos para reproducir: 1. ... 2. ...
Esperado: ...
Observado: ...
Severidad: <crítica | alta | media | baja> — justificación: ...
Evidencia: docs/img/NN-cpXX-....png
Estado: <corregido | preexistente | pendiente>  (si es preexistente, demostrarlo en el SHA base)
Issue / commit de corrección: ...
Repetición tras corrección (caso + regresión): ...
```

Si no hay defectos: indicar qué se probó y qué limitaciones quedan; no inventar.

## 9. Dictamen

_pendiente_ — ¿se recomienda integrar? Con qué evidencia, qué riesgos quedan (p. ej. RS1, key en
el APK, aceptado para la demo) y qué no se probó.

## 10. SHA final y relación con el SHA probado

- SHA probado: _pendiente_
- SHA final (el de la entrega): _pendiente_
- Relación: _pendiente_ (si son distintos, declarar que los commits posteriores solo cambian documentación o pruebas, y listar cuáles).
- Ligas de README y evidencias fijadas a SHA (`/blob/<sha>/`): _pendiente_
