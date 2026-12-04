# Guía de Javier de Jesus Gamez Rosas — Revisor, pruebas secundarias y correcciones finales

- GitHub: `Javier-Gamez`
- Repo: https://github.com/jesusGoliat/Agenda_AI (rama principal `main`, dueño: Jesús, `jesusGoliat`)
- Equipo: **Jesús y Javier** (2 personas). Jesús sube todo el código desde su cuenta; tú **no subes módulos**.

> **Aviso importante.** Este código se generó con ayuda de IA. Eso NO te exime de entenderlo: el profesor
> puede pedirte que expliques cualquier línea. Como revisor firmas comentarios con tu cuenta y como
> QA firmas fichas con tu nombre. Lee la sección 2 antes de revisar el primer PR.

---

## 1. Tu papel y cuándo actúas

Tienes tres papeles: **(a) revisor** de cada PR de Jesús, **(b) pruebas secundarias** en tu celular y
**(c) correcciones finales** pequeñas. Nadie aprueba su propio PR: tú dejas *Comment* y Jesús
decide el merge.

PR 2, 3 y 4 son independientes entre sí (solo dependen de `main`); el PR 5 compila sobre ellos.
Actúas cuando Jesús abre cada PR como Draft (te avisa por chat; también puedes ver `gh pr list`).

| # | Rama | Qué contiene | Qué haces tú (mínimo a reproducir en tu celular) |
|---|---|---|---|
| 1 | `main` (commit inicial, push directo) | Gradle, wrapper, `.gitignore`, `.env.example`, README corto, contratos `Tool`, ajustes DataStore, tema, navegación, Inicio y stubs | No es PR. Haz fork/clon (sección 3) y comprueba que `./gradlew assembleDebug` compila y que `.env`, `local.properties` y `*.apk` no están versionados. |
| 2 | `feature/notas-historial` | Room `AppDatabase` v1, notas (repositorio, herramientas, pantalla) e historial (repositorio, pantalla), pruebas | **CP06** (nota vacía: Guardar deshabilitado o validación, contador sin cambio). Además crear una nota, buscarla en mayúsculas, cerrar la app desde recientes y comprobar que persiste. Historial debe mostrar «Sin ejecuciones todavía» (el agente llega en el PR 5). Corre `./gradlew connectedDebugAndroidTest` (sección 5). |
| 3 | `feature/ajustes-alarmas-recordatorios-voz` | Permisos, pantalla Ajustes, alarmas, recordatorios, voz, pruebas | **CP19** (permiso denegado: calendario/micrófono/notificaciones, sin crash) y **CP21** (modo oscuro y que se conserve al reiniciar). Además, de **CP14**: crear una alarma manual (Reloj la muestra) y de **CP08** paso 5: recordatorio manual a +2 min que dispara la notificación. |
| 4 | `feature/calendario` | Pantalla Calendario, hoja «Nuevo evento», herramientas de calendario | **CP14** pasos 1–2 (evento manual visible en Calendario y en la app Calendario del teléfono) y **CP04** paso 5 (captura manual con fecha pasada: documenta qué ocurre). Con el permiso sin conceder, ver el aviso «Permiso de calendario» sin crash (parte de CP19). |
| 5 | `feature/agente-openai` | `llm/`, `agent/`, `AppContainer` final, `AppDatabase` v2 (tabla de consumo), pruebas | **CP01** completo en modo simulado, **CP02** (cancelar: nada se crea) y **CP16** (rotar con el plan pendiente: sigue ahí y confirmar ejecuta una sola vez). Revisa que el banner diga «Modo simulado · sin costo». Las pruebas con OpenAI real (CP03, CP12, CP13) las hace Jesús, no tú. |
| 6 | `docs/qa` | README final, `docs/pruebas.md`, costos, verificación, guías | Revisión de lectura (no hay app que reproducir): ¿el plan de pruebas está commiteado **antes** de los resultados (`git log -- docs/pruebas.md`)? ¿el README no contiene la boleta ni claves? ¿las ligas fijadas a SHA responden? Corre CP25 paso 1 (`grep` de secretos, sección 5). |

Regla de oro (LECCIONES §6): **no afirmes un defecto solo por leer el código**. Si lo que ves en la
app lo contradice, plantéalo como pregunta («please confirm»).

---

## 2. Entender la app para poder defenderla

### 2.1 Visión general: el ciclo del agente (diapositivas 5–9 del PDF)

- **Diap. 5 · Ciclo.** Paso 1 el usuario escribe; paso 2 el modelo devuelve una *tool call* (función y
  argumentos en JSON); paso 3 la app ejecuta la función de Kotlin; paso 4 el modelo lee el resultado y
  responde o pide otra herramienta. En código es el `while` de `agent/AgentLoop.kt:81`
  (`while (steps < MAX_STEPS)`) con `MAX_STEPS = 5` (`AgentLoop.kt:191`); al llegar al límite responde
  «Me detuve tras 5 pasos…» (`AgentLoop.kt:125`). Es lo que cubre CP27 vía `AgentLoopTest`.
- **Diap. 6 · Herramientas.** Seis funciones descritas con esquema JSON (`name`, `description`,
  `parameters`): `consultar_eventos`, `crear_evento`, `poner_alarma`, `crear_recordatorio`,
  `guardar_nota`, `buscar_notas`. La interfaz es `tools/Tool.kt:13`; el agente las convierte con
  `Tool.toDef()` (`AgentLoop.kt:175`). `execute` nunca lanza excepciones: devuelve `ToolResult.error(...)`
  (`tools/Tool.kt:53`), para que el modelo pueda corregirse.
- **Diap. 7 · Confirmación.** Antes de modificar datos se muestra el plan completo y se confirma todo
  junto o se cancela. Cada herramienta lo declara con `requiresConfirmation` (`guardar_nota` =
  `true`, `buscar_notas` = `false`: `NotesTools.kt:24` y `:51`). El interruptor «Confirmaciones»
  vive en DataStore (`settings/SettingsRepository.kt:17` y `:34`).
- **Diap. 8 · Historial.** El agente registra cada etapa con `stage(...)`: Interpretando
  (`AgentLoop.kt:77`), Plan, Confirmación (`:105`), Herramienta (`:117`, `:121`), Respuesta (`:89`) y
  Error (`:126`). `agent/RoomAgentHistory.kt:13` las traduce a Room con
  `StepKind.valueOf(kind.name)`, por eso los enums `StepKind` y `RunStatus`
  (`history/HistoryEntities.kt:17` y `:20`) deben conservar sus nombres.
- **Diap. 9 · Permisos en dos capas** (detalle en 2.4).
- **Modo simulado.** Sin clave en `.env` la app usa `FakeLlm` (respuestas guionizadas, costo 0). Lo
  decide `di/AppContainer.kt:47-50` (modelo real `OpenAiClient` con `BudgetGuard`, o simulado).

### 2.2 Notas (Room)

- **Entidad y DAO** (`notes/NoteEntity.kt`): la categoría se guarda como **texto** («Estudio»), no como
  ordinal del enum (`NoteEntity.kt:12`, `:18`): reordenar el enum no cambia el significado de datos
  viejos. `observeAll()` (`:35`) es un `Flow`, así la lista se actualiza sola. `search` usa
  `LIKE '%' || :text || '%'` en título y contenido (`:37-39`); SQLite solo ignora mayúsculas en ASCII
  (no distingue «Cálculo» de «CÁLCULO» con acentos) y `%`/`_` no se escapan: limitaciones conocidas.
- **Repositorio con la validación** (`notes/NoteRepository.kt:20-23`):

```kotlin
require(title.isNotBlank() || content.isNotBlank()) { "La nota necesita un título o contenido." }
require(title.length <= MAX_TITLE) ...      // 120  (línea 16)
require(content.length <= MAX_CONTENT) ...  // 4000 (línea 17)
```

  **Por qué ahí y no en la UI:** la pantalla y el agente comparten las mismas reglas. El modelo puede
  mandar un título vacío o de 500 caracteres sin pasar por ningún `TextField`.
- **Herramientas** (`notes/NotesTools.kt`): `GuardarNotaTool` (`:16`) pide confirmación,
  `Feature.NONE` y `androidPermissions = emptyList()` (`:24-26`): la nota es local, no necesita ni
  permiso de Android ni interruptor. Atrapa `IllegalArgumentException` y `Exception` (`:36`, `:38`) y
  devuelve error legible. `BuscarNotasTool` (`:45`) limita a `MAX_RESULTS = 10` (`:79`) para no gastar
  tokens y no confirma porque solo lee.
- **ViewModel** (`notes/NotesViewModel.kt:26-32`): `combine(repo.observe(), query, category)` y
  `stateIn(viewModelScope, WhileSubscribed(5_000), NotesUiState())`. La búsqueda sobrevive a la
  rotación (el ViewModel no se destruye) y se deja de escuchar Room 5 s después de salir de la pantalla.
- **Pantalla** (`notes/NotesScreen.kt`): `collectAsStateWithLifecycle()` (`:62`) respeta el ciclo de
  vida; borrar usa `AlertDialog` de confirmación (`:129`); los botones de ícono llevan
  `contentDescription` con el nombre de la nota para TalkBack.

### 2.3 Historial (Room)

- **Entidades** (`history/HistoryEntities.kt`): `AgentRunEntity` (`:24`) es una instrucción y su
  resultado; `AgentStepEntity` (`:46`) es un paso. La relación lleva
  `ForeignKey(... onDelete = ForeignKey.CASCADE)` (`:37-41`): al borrar una ejecución (o todo el
  historial) se borran sus pasos; sin cascada quedarían filas huérfanas. Lo demuestra
  `AppDatabaseTest.deletingRunCascadesToSteps` (`androidTest/.../data/AppDatabaseTest.kt:39`).
  `kind` y `status` se guardan como texto con el nombre del enum.
- `RunWithSteps` (`:57`) usa `@Embedded` + `@Relation`; `observeRuns()` lleva `@Transaction` (`:76`)
  porque son dos consultas que deben ser consistentes y devuelve `Flow`.
- **Repositorio** (`history/HistoryRepository.kt`): `startRun` (`:14`), `addStep` (`:17`), `finishRun`
  (`:30`), `clear` (`:39`). `observeRuns()` reordena los pasos por hora y luego por `id`
  (`:35-36`) porque `@Relation` no garantiza el orden. El reloj es inyectable (constructor, `:10`),
  así las pruebas son deterministas.
- **Base única** (`data/AppDatabase.kt`): `entities = [NoteEntity, AgentRunEntity, AgentStepEntity,
  UsageEntity]` y `version = 2` (`:22-23`; la v2 agrega la tabla de consumo de IA). Singleton con
  `@Volatile` y `synchronized` (`:32`, `:35`) para no abrir dos instancias sobre el mismo archivo.
  `fallbackToDestructiveMigration()` (`:37`): al subir de versión sin migración se **borra** la base;
  aceptable en un proyecto escolar (lo dice el comentario de `:19`), en producción se escribiría una `Migration`.
- **Pantalla** (`history/HistoryScreen.kt`): `runs` empieza en `null` = cargando
  (`HistoryViewModel.kt:11-13`) para no parpadear el estado vacío; `StatusChip` (`:192`) muestra el
  estado con texto además de color; `kindOf`/`statusOf` (`:70`, `:72`) caen en `ERROR` si el texto
  no se reconoce, así la pantalla no se cae; borrar todo pide confirmación (`:146`).

### 2.4 Las dos capas de permisos (diap. 9)

- **Capa 1, Android** (permisos en tiempo de ejecución). Cada herramienta declara
  `androidPermissions`: `consultar_eventos` pide `READ_CALENDAR` (`calendar/CalendarTools.kt:30`),
  `crear_evento` pide `READ_CALENDAR` y `WRITE_CALENDAR` (`:83`), `poner_alarma` pide `SET_ALARM`
  (`alarms/PonerAlarmaTool.kt:27`), `crear_recordatorio` pide `POST_NOTIFICATIONS`
  (`reminders/CrearRecordatorioTool.kt:29`, solo existe desde Android 13: `core/permissions/AppPermissions.kt:23-24`).
  `rememberPermissionRequest` (`AppPermissions.kt:40`) lanza el diálogo del sistema. Si el permiso queda
  negado permanentemente, Ajustes ofrece abrir los ajustes del sistema con
  `ACTION_APPLICATION_DETAILS_SETTINGS` (`settings/SettingsScreen.kt:346`). El micrófono usa
  `RECORD_AUDIO` y `SpeechRecognizer.isRecognitionAvailable` (`voice/SpeechInput.kt:28`).
- **Capa 2, la app.** Un interruptor por función en DataStore: `calendarEnabled`,
  `microphoneEnabled`, `notificationsEnabled` (`settings/SettingsRepository.kt:20-22`). Cada
  herramienta declara su `Feature` (`CALENDAR`, `MICROPHONE`, `NOTIFICATIONS`, `NONE`: `tools/Tool.kt:40`).
- **Cómo se combinan:** `ToolGate.isAllowed` (`tools/ToolRegistry.kt:31`) = interruptor encendido **y**
  todos los permisos concedidos. `ToolRegistry.available` (`:19`) filtra con eso, y el agente solo
  envía al modelo esas herramientas (`AgentLoop.kt:60-61`): **sin permiso, sin herramienta**. Si el
  modelo igual intenta una, `resolve` (`AgentLoop.kt:143`) usa `ToolGate.blockedReason`
  (`ToolRegistry.kt:35`) y responde «La función «Calendario» está desactivada en Ajustes de la app»
  o «Falta conceder en Android el permiso: …». Las notas usan `Feature.NONE`, por eso siempre pasan.
  Esto se prueba con CP19, CP20 y CP22.

### 2.5 Pruebas automáticas (para citarlas)

- `./gradlew testDebugUnitTest`: pruebas JVM (95 en el proyecto completo), sin celular y sin red;
  el LLM es `FakeLlm`/`MockEngine` (cero costo). Notas (`NotesTest`) e historial
  (`HistoryRepositoryTest`) usan DAOs falsos en memoria porque los DAO son interfaces.
- `./gradlew connectedDebugAndroidTest`: `AppDatabaseTest` (2 pruebas con Room real en memoria) en tu
  celular.

---

## 3. Preparar tu entorno

Trabajas desde un **fork** mientras no seas colaborador (la invitación llega al final).

```bash
gh auth login                                    # si gh aún no tiene tu sesión
gh repo fork jesusGoliat/Agenda_AI --clone       # origin = tu fork, upstream = jesusGoliat
cd Agenda_AI
git remote -v                                    # origin = Javier-Gamez/..., upstream = jesusGoliat/...
git log --oneline | head -5                      # debe verse el commit base de Jesús

# Identidad (solo en este repo, sin --global). Deben ser TUS datos y un correo de tu cuenta de GitHub.
git config user.name
git config user.email
git config user.name "Javier de Jesus Gamez Rosas"        # solo si falta o es de otra persona
git config user.email "tu-correo-de-github@ejemplo.com"   # o tu correo noreply de GitHub
```

- **`local.properties`** (está en `.gitignore`, no se sube): `echo "sdk.dir=$HOME/Android/Sdk" > local.properties`
  (ajusta la ruta si tu SDK está en otro lado).
- **`.env`** desde la plantilla: `cp .env.example .env`. **Déjalo sin clave**: sin
  `OPENAI_API_KEY`/`OPENAI_TOKEN` la app corre en **modo simulado** (`LLM_MOCK`, costo 0, banner
  «Modo simulado · sin costo»). **No necesitas la clave de Jesús y nunca debes pedirla por chat**;
  tampoco la pegues en capturas, issues ni comentarios. Las pruebas con OpenAI real las hace él.
- **Celular físico por USB, nunca emulador** (LECCIONES §6: sobrecalienta la laptop y se cierra
  solo). Activa Opciones de desarrollador → Depuración USB, conecta el cable, acepta la huella RSA y:

```bash
adb devices                                      # tu celular debe aparecer como "device"
adb shell getprop ro.product.model               # anota modelo
adb shell getprop ro.build.version.sdk           # anota nivel de API
```

- Si `./gradlew` falla con `GradleWrapperMain` (falta `gradle-wrapper.jar`), regenera el wrapper pero
  **no subas** los `gradlew` regenerados (LECCIONES §6): `git checkout -- gradlew gradlew.bat gradle/wrapper/gradle-wrapper.properties`.
- Al terminar cada sesión: `./gradlew --stop`.

---

## 4. Cómo revisar un PR (LECCIONES §6 y §7)

Para que cuente la revisión debes: leer el diff, **compilar el SHA revisado**, **reproducir al menos
un caso** y citar archivo:línea, lo observado y la recomendación. Se publica como *Comment*, no como
approve.

```bash
# 1) Ver PRs abiertos y leer el diff
gh pr list --repo jesusGoliat/Agenda_AI
gh pr view <n> --repo jesusGoliat/Agenda_AI --comments
gh pr diff <n> --repo jesusGoliat/Agenda_AI | less

# 2) Traer ese PR a tu máquina (queda en una rama local)
gh pr checkout <n> --repo jesusGoliat/Agenda_AI
git rev-parse HEAD                  # ANOTA este SHA: es el que estás revisando

# 3) Compilar, probar e instalar ESE SHA en tu celular
adb devices
./gradlew testDebugUnitTest installDebug

# 4) Reproducir el caso de la tabla de la sección 1 en la app (abre "Agenda IA")
# 5) Captura de lo observado, con nombre significativo (fuera del repo si es solo para el comentario)
adb exec-out screencap -p > /tmp/pr<n>-cpXX-desc.png
./gradlew --stop
```

Si sospechas de un defecto, reprodúcelo antes de afirmarlo. Si en la app **no** se reproduce, escríbelo
como pregunta: «please confirm».

Plantilla del comentario (en inglés; guárdala como `review.md` **fuera del repo**, por ejemplo en
`/tmp`, para no commitearla):

```markdown
**Reviewed SHA:** `<git rev-parse HEAD>`

**Device / API:** <marca y modelo> · Android <versión> (API <nivel>) · physical device over USB

**Steps reproduced:**
1. <paso concreto, p. ej. Notes -> New note, leave title and content empty, tap Save>
2. <...>

**Observed:**
- <qué pasó, con cita `archivo:línea` si aplica, p. ej. `NoteRepository.kt:20-23` blocks the empty note as expected>
- `./gradlew testDebugUnitTest installDebug`: BUILD SUCCESSFUL, N tests passed.
- Screenshot: <nombre o adjunto>

**Recommendation:** <p. ej. Looks good to merge / Suggest changing X in `Archivo.kt:NN` because ...>

**(please confirm)** <solo si algo no se reproduce o lo dedujiste del código: "I could not reproduce X on my device; could you confirm whether ...?">
```

Publicarlo como comentario de revisión (no approve):

```bash
gh pr review <n> --repo jesusGoliat/Agenda_AI --comment --body-file review.md
```

No uses `--approve` ni `--request-changes`: la decisión de merge es de Jesús.

---

## 5. Pruebas secundarias

Tu celular es el **segundo dispositivo**: sirve para demostrar compatibilidad. Ejecuta **sobre el SHA
final de `main`** (o el que Jesús te indique), una vez que el plan `docs/pruebas.md` ya esté commiteado
(LECCIONES §7: primero el plan, después los resultados; no cambies criterios ni casos).

### 5.1 Pruebas automáticas en tu celular

```bash
adb devices
./gradlew connectedDebugAndroidTest     # AppDatabaseTest: 2 pruebas de Room (insertAndSearchNote, deletingRunCascadesToSteps)
./gradlew --stop
```

Anota nº de pruebas, fallos y SHA. Si falla por instalación previa:
`adb uninstall mx.ipn.escom.agendaia.test` y reintenta. Si no logras correrlas, anótalo como
**bloqueado** (no cuenta como ejecutado), sin ocultarlo.

### 5.2 Casos que te tocan (de `docs/pruebas.md`)

Todos en modo simulado (`LLM_MOCK=true`, costo 0).

| Caso | Categoría | Qué haces en tu celular |
|---|---|---|
| **CP19** Permiso denegado | Compatibilidad / entorno | Sin conceder calendario, micrófono y notificaciones (`adb shell pm reset-permissions`), negarlos uno por uno; debe haber explicación y ningún crash. |
| **CP20** Permiso negado permanentemente | Compatibilidad / entorno | Negar dos veces seguidas; «Abrir ajustes del sistema» debe llevar a los ajustes de la app y al volver el estado se refresca. |
| **CP21** Modo oscuro | Compatibilidad / entorno | Ajustes → APARIENCIA → «Modo oscuro»: recorrer Inicio, Calendario, Agente (con plan), Notas e Historial; se conserva tras reiniciar. |
| **CP22** Interruptor apagado | Compatibilidad / entorno | Apagar «Calendario» y luego «Notificaciones»; el agente dice que la función está desactivada y no crea el evento / recordatorio. |
| **CP23** Sin servicios de voz | Compatibilidad / entorno | Botón de micrófono deshabilitado o con mensaje; si no puedes quitar los servicios de voz sin riesgo, registrar `no aplica` con justificación y probar solo «Micrófono» apagado. |
| **CP17** Texto al 200 % | Accesibilidad | `adb shell settings put system font_scale 2.0`; recorrer Inicio, plan del agente, Notas, Calendario, Ajustes y hoja «Nuevo evento»; restaurar con `... font_scale 1.0`. |
| **CP18** TalkBack | Accesibilidad | Activar TalkBack; «Enviar instrucción», «Dictar por voz», tarjeta del plan, «Confirmar todo»/«Cancelar», barra inferior con 5 destinos. |
| CP24 (opcional) | Compatibilidad / entorno | Sin app Reloj o sin cuenta de calendario; solo si es seguro deshabilitar la app (`adb shell pm disable-user`); si no, `no aplica` con justificación. Restaura todo al terminar. |

Jesús ejecuta en su Xiaomi (Android 16, API 36) los demás casos; tú aportas la segunda marca/versión de
Android. Si un caso ya lo ejecutó él, el tuyo cuenta como repetición en otro dispositivo, no lo
sustituye: indica en la ficha qué dispositivo es el tuyo.

### 5.3 Cómo llenar cada ficha

Edita solo estos campos de cada ficha del caso que ejecutaste (los demás no se tocan):

| Campo | Qué escribir |
|---|---|
| Autor de ejecución | Javier de Jesus Gamez Rosas |
| Fecha | día de la ejecución (AAAA-MM-DD) |
| SHA probado | `git rev-parse HEAD` del árbol que instalaste |
| Dispositivo | marca/modelo y API (`adb shell getprop ro.product.model`, `ro.build.version.sdk`) |
| Resultado real | qué viste, paso por paso donde difiera del esperado; no copies el esperado |
| Estado | aprobado / fallido / bloqueado / no aplica (un bloqueado **no** cuenta como ejecutado) |
| Evidencia | ruta de la captura `docs/img/NN-cpXX-desc.png` |
| Defecto asociado | `H<n>` del bloque de hallazgos, o «ninguno» |

Si hay defecto, agrega un bloque `H<n>` en la sección 8 del documento (pasos, esperado, observado,
severidad con justificación, evidencia y si es preexistente). **No inventes hallazgos** y no cambies
un resultado para que salga verde.

### 5.4 Capturas

Nómbralas al tomarlas con el mismo patrón y número que ya trae cada ficha de `docs/pruebas.md`:

```bash
adb exec-out screencap -p > docs/img/27-cp19-permiso-calendario-negado.png
adb exec-out screencap -p > docs/img/30-cp21-modo-oscuro-inicio.png
```

Patrón: `docs/img/NN-cpXX-descripcion.png`. Evidencias previstas para tus casos: CP19 → `27-` y `28-`;
CP20 → `29-`; CP21 → `30-` y `31-`; CP22 → `32-`; CP23 → `33-`; CP17 → `24-` y `25-`;
CP18 → `26-`; CP24 → `34-`. Si una captura sale de un intento fallido, bórrala o renómbrala en ese
momento. Revisa que ninguna muestre la clave de OpenAI, tu número ni datos personales.

### 5.5 Cómo subir tus resultados

```bash
git fetch upstream && git checkout main && git rebase upstream/main
git checkout -b qa/javier-secundarias
# edita docs/pruebas.md (solo tus fichas) y agrega tus capturas en docs/img/
git status
git add docs/pruebas.md docs/img/27-cp19-permiso-calendario-negado.png   # rutas explícitas, sin "git add ."
git diff --cached --stat
git commit -m "docs(qa): secondary-device results CP17-CP23 (Javier)"
git log --format="%H%n%an <%ae>%n%B" upstream/main..HEAD   # autoría (sección 6)
git push -u origin qa/javier-secundarias
gh pr create --draft --repo jesusGoliat/Agenda_AI --base main --head Javier-Gamez:qa/javier-secundarias \
  --title "docs(qa): secondary-device results (CP17-CP23)" --body-file /tmp/pr-qa.md
```

Cuerpo en inglés (`/tmp/pr-qa.md`, fuera del repo): **What changed?** (qué fichas llenaste y qué
capturas agregaste) · **Why?** (segundo dispositivo, compatibilidad y accesibilidad) · **QA evidence**
(SHA probado, modelo y API, `connectedDebugAndroidTest`: N pruebas, lista de capturas) · **Risk /
rollback** (solo documentación; revertir el PR).

---

## 6. Correcciones finales

Solo arreglos **pequeños** y comprobados: un texto, una etiqueta de accesibilidad, un bug que ya
documentaste en un hallazgo. Avisa a Jesús antes si tocas firmas públicas (el agente depende de ellas).

```bash
git fetch upstream && git checkout main && git rebase upstream/main
git checkout -b fix/<tema>              # p. ej. fix/notes-content-description
# haz el cambio mínimo; compila y prueba
./gradlew testDebugUnitTest assembleDebug
./gradlew installDebug                   # y reproduce el caso en tu celular
```

Commits pequeños, uno por idea, con rutas explícitas:

```bash
git status
git add app/src/main/res/values/strings_notes.xml
git diff --cached                        # lee lo que vas a commitear
git commit -m "fix(notes): clearer content description for the delete button"
```

Nada de `Co-Authored-By`. Antes del push verifica la autoría (cada commit debe mostrar **tu** nombre y
correo):

```bash
git log --format="%H%n%an <%ae>%n%B" upstream/main..HEAD
```

Si hay una línea `Co-Authored-By` o un autor equivocado en el último commit:
`git commit --amend --reset-author`. Si son varios, avisa a Jesús antes de reescribir historia.

```bash
git push -u origin fix/<tema>            # va a tu fork
gh pr create --draft --repo jesusGoliat/Agenda_AI --base main --head Javier-Gamez:fix/<tema> \
  --title "fix(<area>): <short description>" --body-file /tmp/pr-fix.md
```

Cuerpo del PR (en inglés, `/tmp/pr-fix.md`, fuera del repo):

```markdown
## What changed?
- <cambio concreto y archivos>

## Why?
- <defecto o hallazgo H<n>, caso CPxx que lo expuso>

## QA evidence
- `./gradlew testDebugUnitTest assembleDebug`: BUILD SUCCESSFUL, N tests passed.
- Reproduced on <modelo> (API <nivel>) before/after; screenshots: `docs/img/...` (SHA `<git rev-parse HEAD>`).

## Risk / rollback
- Risk: <bajo/medio y por qué>
- Rollback: revert this PR.
```

Jesús revisa y decide el merge (nadie aprueba su propio PR). Para mantener tu fork al día:

```bash
git fetch upstream && git rebase upstream/main
./gradlew testDebugUnitTest assembleDebug      # vuelve a probar siempre tras rebasar
git push --force-with-lease                    # solo tras un rebase y solo en TU rama
```

Si el conflicto está en `gradlew`, `gradle/`, `libs.versions.toml` o archivos que no son tuyos, no lo
resuelvas a ciegas: queda lo de `main` y avisa a Jesús.

---

## 7. Tu conclusión y preguntas del profesor

### 7.1 Conclusión en el README

La conclusión de la sección de tu parte **la escribes tú, en primera persona**, con tus palabras; no se
la pides a la IA. Un guion de qué incluir (3 a 6 frases):

- Qué hiciste: qué PRs revisaste (números y SHAs), cuántos casos ejecutaste y en qué dispositivo/API.
- Qué encontraste de verdad: hallazgos (`H<n>`) o «no encontré defectos en lo que probé» y qué **no** probaste.
- Qué aprendiste del ciclo del agente, de los permisos de dos capas o de revisar código generado con IA.
- Qué corregiste (si hubo `fix/<tema>`) y qué quedó como limitación conocida.

### 7.2 Preguntas probables del profesor sobre tu parte

1. **¿Qué hiciste en el proyecto si no subiste un módulo?**
   Revisé los PRs de Jesús (compilé cada SHA, lo instalé en mi celular y reproduje casos; comentarios con archivo:línea), ejecuté pruebas secundarias en un segundo dispositivo y hice correcciones pequeñas. Puedo mostrar mis comentarios con el SHA revisado.
2. **¿Cómo sabes que tu revisión no fue solo leer el código?**
   Cada comentario lleva el SHA (`git rev-parse HEAD`), modelo y API del celular, los pasos reproducidos y lo observado. Lo que no pude reproducir lo planteé como «please confirm».
3. **¿Por qué las validaciones de notas están en el repositorio y no en la pantalla?**
   Para que la UI y el agente usen las mismas reglas (`NoteRepository.kt:20-23`); el modelo puede mandar datos inválidos sin pasar por el `TextField`, y `execute` devuelve `ToolResult.error` en vez de lanzar.
4. **Explica las dos capas de permisos.**
   Capa 1: permiso de Android en tiempo de ejecución (`androidPermissions`). Capa 2: interruptor de la app por función (`Feature` + DataStore). `ToolGate.isAllowed` exige ambas (`ToolRegistry.kt:31`) y el agente solo ofrece al modelo las herramientas permitidas (`AgentLoop.kt:60`): sin permiso, sin herramienta. Lo probé con CP19, CP20 y CP22.
5. **¿Para qué sirve el `CASCADE` en el historial y cómo se comprobó?**
   Al borrar una ejecución se borran sus pasos (`HistoryEntities.kt:37-41`). Lo verifica `AppDatabaseTest.deletingRunCascadesToSteps` en el celular con Room real (`connectedDebugAndroidTest`).
6. **¿Por qué `fallbackToDestructiveMigration` y es peligroso?**
   La v2 agrega la tabla de consumo sin escribir migración (`AppDatabase.kt:23`, `:37`); en un proyecto escolar es aceptable, pero borra datos. En producción se escribiría una `Migration`.
7. **¿Qué impide que el agente gaste de más y cómo lo probaron?**
   `MAX_STEPS = 5` (`AgentLoop.kt:191`), `max_tokens`, un solo reintento y `BudgetGuard` con tope por instalación. El límite de pasos se cubre con `AgentLoopTest` (CP27) porque el modelo real no se puede forzar a bucle; mis pruebas fueron en modo simulado, sin costo.
8. **¿Por qué probaron en celular físico y no en emulador?**
   El emulador sobrecalienta la laptop y se cerró solo a mitad de pruebas (LECCIONES §6). Además, permisos, Reloj, notificaciones y voz dependen del sistema real; mi celular aporta un segundo dispositivo y API.
