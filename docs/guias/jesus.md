# Guía de Jesús Ángel González Arellano: sube todo el código (PR1 a PR6)

- Usuario de GitHub: `jesusGoliat` (dueño del repo `https://github.com/jesusGoliat/Agenda_AI`, público y **vacío**, rama `main`).
- Equipo de 2: tú (sube **todo** el código desde tu cuenta) y Javier de Jesus Gamez Rosas (`Javier-Gamez`, **revisor** de cada PR y pruebas secundarias; ver `docs/guias/javier.md`).
- Carpetas con los archivos exactos de cada entrega: `/home/jesus/Desktop/Materias/Moviles/Agenda_AI_entrega/<carpeta>/` (`pr1-base` … `pr6-docs`).
- Ramas: PR1 = commits directos en `main` (el repo no tiene commits); los demás = una rama por PR (tabla 1.1).

> **Importante, con honestidad.** Este código y esta guía se generaron con ayuda de IA (Claude). Eso no te libera de entenderlo: el profesor puede preguntarte por cualquier línea de **toda** la app y tú firmas los commits. Antes de subir cada PR: lee los archivos de ese PR junto a su explicación de la sección 2, haz las pruebas de la sección 4 en tu celular y comprueba que puedes contestar la sección 3 **sin leer**. Si algo no lo entiendes, no lo subas todavía. El README dice la verdad sobre el uso de IA; no lo cambies para ocultarlo.

> **Ruta base de los archivos Kotlin** (para abreviar): `B = app/src/main/java/mx/ipn/escom/agendaia/`. En las citas `archivo:línea` escribo solo la parte posterior a `B`. Las líneas son las de las carpetas de `Agenda_AI_entrega` (cada cita indica a qué carpeta pertenece: `pr1`…`pr5`); si editas un archivo, recalcula con `grep -n`.

---

## 1. Orden de trabajo completo

Cada paso compila sobre el anterior (verificado). Javier no sube módulos: revisa tus PR desde su celular físico y ejecuta pruebas secundarias (sección 4.4). Nadie aprueba su propio PR: **tú no mergeas un PR hasta que Javier haya comentado su revisión**.

### 1.1 Tabla de los 6 pasos

| Paso | Rama | Carpeta de `Agenda_AI_entrega` | Qué contiene | Depende de | Revisor |
|---|---|---|---|---|---|
| 1 | `main` (commit inicial, push directo) | `pr1-base` (46 archivos) | Gradle y wrapper, `.gitignore`, `.env.example`, README corto, contratos `Tool`, ajustes DataStore, tema, navegación, inicio y **stubs** de los módulos | nada | Javier lo revisa después del push (clon limpio, compila, secretos) |
| 2 | `feature/notas-historial` | `pr2-notas-historial` (19) | Room `AppDatabase` v1, notas (entidad, repositorio, herramientas `guardar_nota`/`buscar_notas`, pantalla), historial del agente (entidades, repositorio, pantalla), prueba instrumentada, 10 pruebas JVM | paso 1 | Javier |
| 3 | `feature/ajustes-alarmas-recordatorios-voz` | `pr3-ajustes-alarmas-voz` (23) | Permisos de 2 capas (`AppPermissions`, pantalla Ajustes), alarmas (`AlarmPlanner`, `poner_alarma`), recordatorios (WorkManager + notificación), voz (dictado y TTS), 18 pruebas JVM | paso 1 | Javier |
| 4 | `feature/calendario` | `pr4-calendario` (8) | `CalendarGateway` (CalendarContract), herramientas `consultar_eventos`/`crear_evento`, pantalla de calendario, nuevo evento, 11 pruebas JVM | paso 1 | Javier |
| 5 | `feature/agente-openai` | `pr5-agente` (23) | `llm/` (cliente OpenAI, simulado, costos), `agent/` (ciclo, ViewModel, chat), `AppContainer` final, Room v2 (`consumo_ia`), 56 pruebas JVM | pasos 1, 2, 3 y 4 mergeados | Javier |
| 6 | `docs/qa` | `pr6-docs` (6) | README final, `docs/pruebas.md`, costos, verificación de lecciones, guías | paso 5 | Javier |

Los pasos 2, 3 y 4 son **independientes entre sí** (tocan archivos distintos): el orden entre ellos da igual, pero haz uno por vez (crea la rama desde el `main` actualizado, mergea, y sigue).

Acumulado de pruebas unitarias JVM sobre `main`: tras el paso 2 = 10; tras el 3 = 28; tras el 4 = 39; tras el 5 = **95** (56 del agente + 39 de los otros). Además hay 2 pruebas instrumentadas (`AppDatabaseTest`) que corre Javier en su celular.

Después del paso 6: conclusiones (cada quien en primera persona; Javier la manda por PR desde su fork), correcciones finales de Javier (`fix/<tema>` desde su fork, las revisas tú) y cierre (sección 5d: invitación, fecha, boletas, ligas a SHA, autoría).

### 1.2 Qué contiene PR1 y por qué así

Es el **commit inicial en `main`**. Contiene lo que todo el proyecto comparte:

- **Gradle con versiones fijadas** (`gradle/libs.versions.toml`, AGP 8.7.2, Gradle 8.9, Kotlin 2.0.21, KSP, Room 2.6.1, Ktor 3.0.1…) y el wrapper. Las dependencias de **todos** los módulos (Room, WorkManager, DataStore, Ktor, serialización) van en `app/build.gradle.kts:87-111`; así ningún PR posterior lo edita.
- **`AndroidManifest.xml`** con **todos** los permisos y `<queries>` (`AndroidManifest.xml:6-11` y `:15-25`): INTERNET, calendario, SET_ALARM, notificaciones, micrófono, y consultas para Reloj, reconocimiento de voz y TTS.
- **Navegación** (`core/ui/navigation/AppNavigation.kt`): rutas, barra inferior y `NavHost` ya apuntan a `CalendarScreen`, `NotesScreen`, `SettingsScreen`, `HistoryScreen` y `ChatScreen`. Cada PR solo cambia el **contenido** de su pantalla.
- **Contratos**: `tools/Tool.kt`, `tools/ToolSchema.kt`, `tools/ToolRegistry.kt` y `settings/SettingsRepository.kt` (DataStore).
- **`di/AppContainer.kt`** que ya llama a `calendarTools(context) + alarmTools(context) + reminderTools(context) + notesTools(context)` (`pr1/di/AppContainer.kt:22-29`).
- **Núcleo de UI** (`FormSheet`, `Formats`, `PlaceholderScreen`, tema) y la pantalla de inicio con 4 accesos rápidos.
- **Stubs** («// STUB del PR base»): `calendarTools`, `alarmTools`, `reminderTools`, `notesTools`, `CalendarScreen`, `NotesScreen`, `HistoryScreen`, `SettingsScreen`, `ChatScreen`, `NuevoEventoSheet`, `NuevaAlarmaSheet`, `NuevaNotaSheet`, `NuevoRecordatorioSheet`. **Por qué stubs:** con ellos PR1 compila solo y cada módulo llega como el **reemplazo** de su stub (en `git status` y en el diff aparecen como **modificados**, no como agregados). Es lo esperado, no un error.
- `.gitignore` y `.env.example` desde el **primer commit** (LECCIONES §1: decidir qué no se sube antes de subir nada; ignora `.env`, `local.properties`, PDFs y `LECCIONES_APRENDIDAS.md`).

### 1.3 Qué esperar en `git status` por PR

| PR | Modificados (`M`, reemplazan stub o versión previa) | Nuevos (`??`) |
|---|---|---|
| PR2 | `history/HistoryScreen.kt`, `notes/NotesModule.kt`, `notes/NotesScreen.kt`, `notes/NuevaNotaSheet.kt` | `data/AppDatabase.kt`, `history/*` (entidades, repo, módulo, ViewModel), `notes/*` (entidad, repo, tools, ViewModel), `schemas/.../1.json`, strings, pruebas |
| PR3 | `alarms/AlarmsModule.kt`, `alarms/NuevaAlarmaSheet.kt`, `reminders/RemindersModule.kt`, `reminders/NuevoRecordatorioSheet.kt`, `settings/SettingsScreen.kt` | `alarms/AlarmLauncher.kt`, `AlarmPlanner.kt`, `PonerAlarmaTool.kt`, `core/permissions/`, `reminders/*`, `voice/*`, strings, pruebas |
| PR4 | `calendar/CalendarModule.kt`, `calendar/CalendarScreen.kt`, `calendar/NuevoEventoSheet.kt` | `CalendarGateway.kt`, `CalendarTools.kt`, `CalendarViewModel.kt`, strings, pruebas |
| PR5 | `agent/ChatScreen.kt`, `di/AppContainer.kt`, `data/AppDatabase.kt` (el de PR2, ahora v2) | `llm/*`, `agent/*` (ciclo, modelos, ViewModel, tarjeta, adaptador), `schemas/.../2.json`, strings, pruebas |
| PR6 | `README.md` (el corto de PR1), `docs/guias/jesus.md` si ya existía | `docs/*` |

---

## 2. Explicación del código para defenderlo (toda la app)

### 2.1 Visión general (diapositiva 5)

El usuario escribe (o dicta) una frase. `AgentLoop` se la manda al modelo junto con la lista de herramientas (nombre, descripción, esquema JSON). El modelo contesta con texto o con *tool calls*. La app **no confía ciegamente**: resuelve cada llamada, arma un plan, pide **una** confirmación, ejecuta, devuelve los resultados al modelo y repite hasta que el modelo responda solo texto o se acabe el límite de pasos. El modelo nunca toca el teléfono: solo propone; el código Kotlin decide y ejecuta. Las herramientas son las funciones de cada módulo: `crear_evento`/`consultar_eventos` (calendario), `poner_alarma` (Reloj), `crear_recordatorio` (WorkManager), `guardar_nota`/`buscar_notas` (Room).

### 2.2 PR1, base: Tool, ToolSchema, ToolRegistry y ToolGate

- **`Tool`** (`pr1/tools/Tool.kt:13-37`) es el contrato: `name`, `description`, `parameters` (esquema JSON), `requiresConfirmation`, `feature`, `androidPermissions`, `summarize(args)` y `execute(args)`. El agente es genérico: no sabe qué es un calendario, solo llama `execute`. Regla clave: `execute` **no lanza excepciones**, devuelve `ToolResult.error(...)` (`Tool.kt:35`, `ToolResult` en `:46-54`). `Feature` (`:40`) es la capa 2.
- **`ToolSchema`** (`pr1/tools/ToolSchema.kt:28-70`): `ToolSchema.obj { string("titulo", "...", required = true) }` genera `type: object`, `properties`, `required` y `additionalProperties: false` (`:61-69`). **`Args`** (`:73-102`) lee argumentos de forma segura: devuelve `null` si falta o el formato es inválido; `Args.dateTime` (`:82-89`) tolera «2026-12-12T10:00:00Z» porque el modelo a veces añade segundos o una `Z`.
- **`ToolRegistry`** (`pr1/tools/ToolRegistry.kt:10-21`) guarda la lista y falla al arrancar si hay nombres repetidos (`:12-15`); `available(settings, isGranted)` (`:19-20`) filtra.
- **`ToolGate` y las dos capas de permisos** (diapositiva 9, `ToolRegistry.kt:23-41`):

```kotlin
fun isAllowed(tool: Tool, settings: AppSettings, isGranted: (String) -> Boolean): Boolean =
    featureEnabled(tool.feature, settings) && tool.androidPermissions.all(isGranted)
```
  Capa 2 = el interruptor de la función en **Ajustes de la app** (`featureEnabled`, `:24-29`, DataStore). Capa 1 = el permiso de **Android** (`isGranted`, que en la app es `AppContainer.isPermissionGranted`, `pr1/di/AppContainer.kt:32-33`). Si falta cualquiera, la herramienta **no se ofrece al modelo** («sin permiso, sin herramienta»). `blockedReason` (`:35-41`) da el motivo legible.

### 2.3 PR1: SettingsRepository (DataStore), arranque, navegación y FormSheet

- **DataStore**: `AppSettings` (`pr1/settings/SettingsRepository.kt:15-26`: confirmaciones, modo oscuro, tres interruptores de función, leer respuestas, nombre). El repositorio expone un `Flow<AppSettings>` (`:43-54`) y `current()` (`:56`) para una lectura puntual; cada escritura es un `edit { }` suspendido (`:58-70`). Por qué DataStore y no SharedPreferences: es asíncrono, transaccional y entrega `Flow`, así la UI reacciona sola (`MainActivity.kt:17-21` usa `collectAsStateWithLifecycle`). Valores por defecto: confirmaciones y funciones activas.
- **Arranque y DI manual**: un solo `AppContainer` creado en `AgendaApp.onCreate` (`AgendaApp.kt:19`), accesible con `Context.appContainer` (`AgendaApp.kt:24-25`). `AgendaApp.kt:15-18` activa StrictMode en debug para avisar de red en el hilo principal. Todo es `by lazy`. Por qué manual y no Hilt: proyecto chico, sin procesamiento de anotaciones extra (menos RAM al compilar) y se lee de un vistazo. Cada módulo aporta `xxxTools(context)` en su carpeta, así los PR no editan este archivo.
- **Navegación** (`pr1/core/ui/navigation/AppNavigation.kt`): `Route` (`:43-50`) tiene ruta, texto e ícono; `Scaffold` con `NavigationBar` (`:59-84`), el agente es un `FloatingActionButton` central (`:68-75`). `goTo` (`:105-111`) usa `popUpTo(startDestination){saveState}` + `launchSingleTop` + `restoreState`: cambiar de pestaña conserva el estado y no apila pantallas. `HISTORY` no está en la barra; se abre con `nav.navigate` y regresa con `popBackStack` (`:99`).
- **`FormSheet`** (`pr1/core/ui/FormSheet.kt:62-104`): hoja inferior común (`ModalBottomSheet`) de las 4 capturas manuales: título con ícono, `content()`, «Guardar» (`saveEnabled`) y «Cancelar». Usa `imePadding()` y `navigationBarsPadding()` (`:77-78`) para que el teclado no tape los botones. `DateField`, `TimeField`, `CategoryField` y `DateTimeRow` (`:109-189`) evitan repetir selectores.
- **`.env` a `BuildConfig`** (`pr1/app/build.gradle.kts`): lee `<raíz>/.env` si existe (`:13-22`; sin `.env` un clon limpio compila). `allowedModels = setOf("gpt-4o-mini")` con `require(...)` (`:24-28`): cualquier otro modelo **detiene la compilación**. La clave se toma de `OPENAI_API_KEY` o, si no, de `OPENAI_TOKEN` (`:30`); `maxTokens` se limita a 50..800 y el presupuesto a 0..12 (`:31-32`). **`llmMock = openAiKey.isBlank() || LLM_MOCK`** (`:34`): sin clave siempre es simulado, no hay forma de llamar al servicio por accidente. `buildConfigField` (`:50-54`) pasa los valores; `asBuildConfigString` (`:36`) escapa comillas.

### 2.4 PR2, notas y historial (Room)

- **Base de datos**: `pr2/data/AppDatabase.kt:19-23` declara las entidades `NoteEntity`, `AgentRunEntity`, `AgentStepEntity`, `version = 1`, `exportSchema = true` (por eso se sube `app/schemas/.../1.json`). Singleton con `@Volatile` + `synchronized` (`:28-38`): dos instancias de Room sobre el mismo archivo causarían bloqueos. `fallbackToDestructiveMigration()` (`:34`) es aceptable en un proyecto escolar, pero **borra los datos al subir de versión**; dilo si te preguntan.
- **Notas**: `NoteEntity` (`pr2/notes/NoteEntity.kt:13-21`) y `NoteDao` (`:23-46`): insertar, actualizar, borrar, `observeAll()` devuelve `Flow` (la lista se refresca sola, `:34-35`) y `search` con `LIKE` (`:38-42`). `NoteRepository` valida antes de guardar (`pr2/notes/NoteRepository.kt:20-24`: título o contenido, máx. 120 y 4 000 caracteres) y el reloj se inyecta para probar (`:13`). `NotesViewModel` combina lista + búsqueda + categoría en un `StateFlow` (`pr2/notes/NotesViewModel.kt:26-33`, `stateIn(WhileSubscribed(5000))`).
- **Herramientas de notas**: `GuardarNotaTool` (`pr2/notes/NotesTools.kt:16-42`, modifica, `requiresConfirmation = true`, sin permiso de Android: `feature = NONE`) y `BuscarNotasTool` (`:45-…`, solo lectura, sin confirmación). Se registran en `notesTools` (`pr2/notes/NotesModule.kt:11-14`), que reemplaza el stub.
- **Historial**: `AgentRunEntity` (una instrucción, `pr2/history/HistoryEntities.kt:23-31`) y `AgentStepEntity` (cada etapa, `:34-55`) con **llave foránea y `ON DELETE CASCADE`** (`:36-44`) para no dejar pasos huérfanos al limpiar. `RunWithSteps` (`:57-60`) usa `@Relation`. `HistoryRepository` (`pr2/history/HistoryRepository.kt:14-39`) crea la ejecución en estado `EN_CURSO`, agrega pasos y la cierra; ordena los pasos por hora e id porque `@Relation` no garantiza orden (`:34-37`). `AppDatabaseTest` (instrumentada, 2 pruebas) necesita celular físico.

### 2.5 PR3, permisos de 2 capas y pantalla de Ajustes

- **`AppPermissions`** (`pr3/core/permissions/AppPermissions.kt:18-32`) agrupa los permisos por función (calendario, micrófono, notificaciones). `POST_NOTIFICATIONS` solo existe desde Android 13 (`:22-24`: antes la lista es vacía y cuenta como concedida, `:29-31`). `rememberPermissionRequest` (`:39-50`) envuelve el diálogo del sistema y responde `true` solo si **todos** quedaron concedidos.
- **`PermissionFeatureRow`** (`pr3/settings/SettingsScreen.kt:277-343`) es la fila de cada función: interruptor (capa 2) y estado del permiso de Android (capa 1) debajo. Encender el interruptor sin permiso lo solicita y **solo activa la función si se concede** (`:293-298`, `:310-317`). Si Android ya no ofrece explicación (`shouldShowRequestPermissionRationale` falso, `:300-304`) se considera **negado permanentemente** y el botón cambia a «Abrir ajustes del sistema» (`:330-334`, `appDetailsIntent` en `:345-347`). Al volver a la pantalla se re-evalúa con `LifecycleEventEffect(ON_RESUME)` (`:75-76`, `:288-291`), por si el usuario cambió el permiso desde el sistema.
- El resto de Ajustes son `SwitchRow` que escriben en el `SettingsRepository` (modo oscuro `:97`, confirmaciones `:104-108`, leer respuestas `:110`).

### 2.6 PR3, alarmas: AlarmPlanner y su limitación de 7 días

- **Por qué un planificador**: la API estándar de Android (`AlarmClock.ACTION_SET_ALARM`) solo programa una **hora del día** con repetición opcional por **día de la semana**; **no acepta una fecha concreta**. `AlarmPlanner.plan` (`pr3/alarms/AlarmPlanner.kt:31-55`) es lógica pura (probable sin Android) que decide cómo aproximar la fecha:
  1. Fecha pasada: error (`:32-34`).
  2. Dentro de 24 h: alarma normal, es la próxima ocurrencia de esa hora (`:38-39`).
  3. Dentro de 7 días: alarma con el **día de la semana** de la fecha, **repetida cada semana**, con advertencia «bórrala después del evento» (`:41-48`).
  4. Más de 7 días: **error** que sugiere crear un recordatorio (`:50-53`).
  `calendarDay` (`:58`) convierte `DayOfWeek` (lunes = 1) a `Calendar.DAY_OF_WEEK` (domingo = 1). Cubierto por `AlarmPlannerTest` (6 pruebas, p. ej. `a_diez_dias_es_error_que_sugiere_recordatorio`).
- **`AndroidAlarmLauncher`** (`pr3/alarms/AlarmLauncher.kt:14-44`) arma el Intent con hora, minutos, mensaje, `EXTRA_SKIP_UI` y días (`:17-27`); si no hay app de Reloj (`resolveActivity`, `:28-30`) o falta permiso, devuelve `Result.failure` con mensaje claro, no truena. Es una interfaz (`:9-11`) para probar con un fake.
- **`PonerAlarmaTool`** (`pr3/alarms/PonerAlarmaTool.kt:13-54`): la descripción al modelo ya dice «solo funciona para los próximos 7 días; para fechas más lejanas usa `crear_recordatorio`» (`:18-20`); pide confirmación (`:25`); permiso `SET_ALARM` (`:27`); usa el planificador (`:39-49`) y añade la advertencia al mensaje.

### 2.7 PR3, recordatorios (WorkManager) y notificaciones

- **`WorkManagerReminderScheduler`** (`pr3/reminders/ReminderScheduler.kt:17-41`): calcula el retraso hasta la fecha (`:20`), rechaza pasado y más de un año (`:21-26`), y encola un `OneTimeWorkRequest` con `setInitialDelay` y los datos de título y texto (`:28-33`). Por qué WorkManager y no `AlarmManager`: **sobrevive a reinicios** del teléfono y **no exige el permiso de alarmas exactas**; a cambio, la hora no es exacta al segundo (Android puede retrasar el trabajo por ahorro de batería; dilo si te preguntan).
- **`ReminderWorker`** (`pr3/reminders/ReminderWorker.kt:8-16`) solo publica la notificación. **`ReminderNotifications`** (`pr3/reminders/ReminderNotifications.kt:16-56`): crea el canal (obligatorio desde Android 8, `:20-28`), verifica `POST_NOTIFICATIONS` (`:32`), usa `PendingIntent.FLAG_IMMUTABLE` (`:38`) y un id distinto por notificación para que no se sustituyan (`:51`).
- **`CrearRecordatorioTool`** (`pr3/reminders/CrearRecordatorioTool.kt:14-55`): `feature = NOTIFICATIONS` y permisos desde `AppPermissions.notifications` (`:28-29`), valida fecha futura (`:42`). Es la alternativa a las alarmas para fechas lejanas.

### 2.8 PR3, voz

- **Dictado** (`pr3/voice/SpeechInput.kt:21-100`): usa el `SpeechRecognizer` del sistema en `es-MX` (`:64-69`); **no pide el permiso**, quien lo use debe obtener `RECORD_AUDIO` antes (`:17-20`; lo hace `ChatScreen`). `isAvailable` (`:28`) detecta teléfonos sin servicio de voz; `errorMessage` (`:87-98`) traduce los códigos de error; el reconocedor se crea al empezar y se destruye al salir de la composición (`:111`).
- **Lectura** (`pr3/voice/TtsSpeaker.kt:12-47`): `TextToSpeech` en es-MX con respaldo a español genérico (`:21-24`); si piden hablar antes de que el motor esté listo, guarda el texto pendiente (`:27`, `:35`).

### 2.9 PR4, calendario

- **`CalendarGateway`** (`pr4/calendar/CalendarGateway.kt:39-45`) es una interfaz pequeña (leer eventos, insertar): herramientas y pantalla se prueban en la JVM con un fake. `AndroidCalendarGateway` (`:48-150`) usa `CalendarContract`.
- **Leer con `Instances`, no con `Events`** (`:56-58`): la tabla `Instances` **expande los eventos recurrentes** en el rango pedido; `Events` solo trae la regla de recurrencia. Máximo 50 resultados (`:73`). Los eventos de **todo el día** vienen en UTC y se leen en UTC para no correr el día (`:74-75`). Todo corre en `Dispatchers.IO` (`:53`, `:89`).
- **Escribir**: `insert` (`:89-108`) busca un calendario escribible y visible, prefiriendo el principal (`writableCalendarId`, `:111-124`, nivel de acceso `>= CONTRIBUTOR`). **Calendario local**: si no hay ninguno (p. ej. teléfono sin cuenta), `createLocalCalendar` (`:127-149`) crea uno con `ACCOUNT_TYPE_LOCAL` llamado «Agenda IA»; para eso la URI se marca `CALLER_IS_SYNCADAPTER` (`:141-145`), porque Android solo deja crear calendarios así. La categoría va como texto en la descripción (`:93-96`).
- **Herramientas** (`pr4/calendar/CalendarTools.kt`): `ConsultarEventosTool` (`:19-67`) es solo lectura, necesita `READ_CALENDAR` (`:30`), valida el rango (máx. 31 días, `:42-43`). `CrearEventoTool` (`:70-118`) pide confirmación (`:81`), necesita leer y escribir (`:83`), duración 5..1440 min con 60 por defecto (`:97-99`, `:117`) y captura `SecurityException` (`:110-111`). Se registran en `calendarTools` (`pr4/calendar/CalendarModule.kt:7-10`).
- **Pantalla**: `CalendarScreen` revisa el permiso (`pr4/calendar/CalendarScreen.kt:67-68`, `:77`), lo pide con el diálogo (`:80-84`) y se actualiza al volver con `LifecycleEventEffect(ON_RESUME)` (`:85-88`). `CalendarViewModel` (`pr4/calendar/CalendarViewModel.kt:44`) maneja modos Día/Semana/Mes.

### 2.10 PR5, AppContainer final y AgentLoop

`pr5/di/AppContainer.kt:29-60` reemplaza el de PR1: agrega `llmConfig` (`:43`), `usageStore` (`:45`), el modelo (`:48-51`) y `agentLoop` (`:53-55`):

```kotlin
private val llm: LlmClient by lazy {
    if (llmConfig.mock) FakeLlm()
    else OpenAiClient(llmConfig, usageStore, BudgetGuard(usageStore, llmConfig.budgetUsd))
}
```

`AgentLoop` (`pr5/agent/AgentLoop.kt`) es el corazón. Constructor con `now` y `zone` inyectables para probar con fecha fija (`:37-43`).

1. **Preparación** (`:59-65`): abre el registro en el historial, calcula `available = registry.available(settings, isGranted)` (herramientas bloqueadas ya filtradas) y arma `messages` = system prompt + últimos `MAX_PREVIOUS_MESSAGES` (12) turnos (`:63`) + la instrucción. Es el **recorte de contexto**: menos tokens, menos costo.
2. **El ciclo** (`:80-124`): `while (steps < MAX_STEPS)`. Si el modelo no pide herramientas, esa es la respuesta final (`:87-91`). `MAX_STEPS = 5` (`:191`) evita bucles que cobran; al agotarlo devuelve `STEP_LIMIT` (`:125-127`).
3. **Plan primero** (`:93-99`): `resolve` convierte cada tool call en un `Planned` (herramienta, argumentos, resumen o error) **antes de ejecutar nada**, y el plan se registra como etapa.
4. **Una sola confirmación** (`:101-110`): se filtran las acciones que modifican (`requiresConfirmation`) y, si «Confirmaciones» está activo, se llama `confirm(lista)` **una vez** para todas. Las de lectura (`consultar_eventos`, `buscar_notas`) no preguntan.
5. **Cancelar no vuelve a llamar al modelo** (`:106-109`): `finish(CANCELLED, "Cancelado. No se hizo ningún cambio.")`; no ejecuta nada y **ahorra una solicitud de pago**. Lo demuestra `cancelarNoEjecutaNadaYSoloLlamaUnaVezAlModelo` (`AgentLoopTest.kt:118`).
6. **Ejecución** (`:113-123`): si la herramienta no existe, está bloqueada o los argumentos son inválidos, el error **se devuelve al modelo** como resultado (para que lo explique), no truena. `safeExecute` (`:161-167`) convierte excepciones en `ToolResult.error` pero **relanza `CancellationException`** (si no, se rompería la cancelación de corrutinas).
7. **Herramientas bloqueadas** (`:143-151`): si el modelo pide una que no está en `available`, se busca en el registro completo y se explica el motivo con `ToolGate.blockedReason` (apagada en Ajustes o falta permiso de Android) o «no existe».
8. **Resultados al modelo** (`:169-173`): JSON `{ok, mensaje, datos}` truncado a `MAX_TOOL_RESULT_CHARS = 1500` (otra palanca de costo).
9. **Errores** (`:128-138`): `CancellationException` marca el registro como cancelado y se relanza; `LlmException` muestra su `userMessage`; cualquier otra excepción da un mensaje genérico. El historial nunca queda a medias.
10. **System prompt** (`:177-188`): inyecta fecha y hora actuales para que el modelo calcule «el viernes» o «una hora antes», pide español breve, ISO-8601, preguntar si falta un dato y no afirmar que algo se hizo si falló.

`pr5/agent/AgentModels.kt`: `PlannedAction` (`:4`), `AgentStage` (`:7`), `AgentOutcome` con estados `COMPLETED/CANCELLED/ERROR/STEP_LIMIT` (`:10-12`), la interfaz `AgentHistory` (`:20-24`). `RoomAgentHistory` (`pr5/agent/RoomAgentHistory.kt:8-25`) es el adaptador que conecta el agente con el `HistoryRepository` de PR2 (por eso PR5 depende de PR2).

### 2.11 PR5, OpenAiClient

- Ktor con motor **OkHttp** (`pr5/llm/OpenAiClient.kt:42`, `:52-59`), `ContentNegotiation` con kotlinx-serialization (`:54`), timeouts de 30 s y 10 s (`:55-58`) y `expectSuccess = false` para manejar los códigos de error nosotros.
- Cada solicitud lleva `model` (de `LlmConfig`, ya validado), `max_tokens` (`:68`) y `tool_choice = "auto"` solo si hay herramientas (`:66-67`).
- Orden de `complete` (`:61-89`): **1)** `budget.ensureAvailable()`; **2)** `send`; **3)** **un único reintento**, solo ante 429 o 5xx, tras 2 s (`:71-75`); **4)** si no es éxito lanza `LlmException` con mensaje comprensible (`errorMessage`, `:105-119`: 401 clave inválida, y si el código es `expired_secret_key`, «La clave expiró» (`:110-111`); 429 límite o saldo; 5xx servicio caído); **5)** decodifica y, si el JSON no es el esperado, `LlmException` (`:79-84`); **6)** `usage.record(...)` registra tokens y costo (`:85`).
- `send` (`:91-103`) traduce `IOException` a «Sin conexión…» y relanza `CancellationException`.
- La interfaz `LlmClient` (`pr5/llm/LlmClient.kt:8-11`) permite cambiar OpenAI por `FakeLlm` o por dobles de prueba. `OpenAiClientTest` (11 pruebas) usa el `MockEngine` de Ktor: cero llamadas reales.

### 2.12 PR5, costos: Pricing, BudgetGuard, UsageStore y Room v2

- **`Pricing`** (`pr5/llm/LlmConfig.kt:60-66`): 0.15 USD por millón de tokens de entrada y 0.60 por millón de salida (gpt-4o-mini; verifica la página de precios antes de la demo). `LlmConfig.init` (`:36-40`) repite la validación en ejecución: modelo permitido, `maxTokens` en 50..800 y clave obligatoria si no es simulado. `fromBuildConfig` (`:46-52`).
- **`UsageStore`** (`pr5/llm/usage/UsageStore.kt`): `UsageEntity` (tabla `consumo_ia`, una fila por solicitud, `:12-20`), `UsageDao` con `totals()` y `observeTotals()` (Flow, para el chip) (`:24-34`) y `RoomUsageStore`, que calcula el costo al guardar (`:43-54`). Es interfaz (`:37-41`) para probar sin Room.
- **`BudgetGuard`** (`pr5/llm/BudgetGuard.kt:9-19`): antes de cada solicitud suma lo gastado; si `spent >= limitUsd` lanza `LlmException` y **no hay llamada**. El tope es por instalación (`OPENAI_BUDGET_USD`, por defecto 2.00; tope duro de 12 en Gradle).
- **Room v2** (`pr5/data/AppDatabase.kt:21-25`): se agregó `UsageEntity` y `version = 2`; por eso se sube `schemas/.../2.json`. Sigue con `fallbackToDestructiveMigration()` (`:37`).

### 2.13 PR5, FakeLlm y LLM_MOCK

`pr5/llm/FakeLlm.kt` implementa `LlmClient` con reglas por palabras clave (normaliza acentos, `:78`): «agenda/examen» a `crear_evento` (`:48-50`), «alarma» a `poner_alarma` (una hora antes si lo dice, `:51-54`), «recuérdame» a `crear_recordatorio` (`:55-57`), «anota» a `guardar_nota` (`:58-61`), «busca…nota» a `buscar_notas` (`:62-64`), «qué tengo» a `consultar_eventos` (`:65-67`). Solo ofrece una llamada si esa herramienta está en la lista recibida (`:43-45`), así respeta permisos y ajustes. En la segunda vuelta (último mensaje = `tool`) resume resultados (`:29-37`). Devuelve `usage = null` (`:76`): **no registra consumo**. Sirve para pruebas, demo de respaldo y no gastar. No «entiende» lenguaje natural; no lo presentes como si lo hiciera.

### 2.14 PR5, AgentViewModel, ChatScreen y ConfirmationCard

- **`AgentViewModel`** (`pr5/agent/AgentViewModel.kt`): estado en `MutableStateFlow<ChatUiState>` privado expuesto como `StateFlow` de solo lectura (`:32-33`). **Confirmación con `CompletableDeferred`** (`:61-71`): el `confirm` que recibe `AgentLoop` crea un `CompletableDeferred<Boolean>`, publica el plan en el estado (la UI muestra `ConfirmationCard`) y **suspende** en `decision.await()`; los botones llaman `confirm()` / `cancelPlan()` (`:84-86`), que completan el deferred con `true`/`false`; el `finally` limpia el pendiente aunque se cancele. Evita el doble envío (`:52`), recorta la conversación a 12 (`:76`) y deriva `usage` de `observeTotals()` con `stateIn(WhileSubscribed(5000))` (`:35-36`). Al vivir en un `ViewModel`, la rotación no pierde la conversación ni el plan pendiente.
- **`ChatScreen`** (`pr5/agent/ChatScreen.kt`): dictado con `rememberSpeechInput` que escribe en el campo (`:78-81`); el micrófono, si está escuchando detiene, si hay permiso `RECORD_AUDIO` empieza y si no lo pide con `rememberPermissionRequest` (`:83-86`, `:160-167`); se deshabilita si «Micrófono» está apagado en Ajustes o no hay servicio de voz (`:154`, `:168`) y el ícono cambia a `MicOff` (`:171`). TTS solo si `settings.speakResponses` (`:88-91`). Chip de consumo (`:113-130`): «Modo simulado» si es mock y «IA: 0.0012 / 2.00 USD · n solicitudes» con `Locale.US` (`:123-124`). Auto-scroll (`:93-97`), entrada limitada a 500 caracteres y 4 líneas (`:184-187`), enviar deshabilitado si está vacío o corriendo (`:191`).
- **Accesibilidad**: cada `Icon` interactivo tiene `contentDescription` (`:106`, `:109`, `:172`, `:193`); la línea de etapas es `liveRegion = Polite` (`:232`) para que TalkBack anuncie los avances; los íconos de etapa describen «Correcto/Falló» (`:243`); el título de la tarjeta de confirmación es `heading()` (`ConfirmationCard.kt:42`); `imePadding()` (`:156`).
- **`ConfirmationCard`** (`pr5/agent/ConfirmationCard.kt:31-55`): «El agente propone N acción(es)», lista numerada, nota «Se aplican todas juntas o ninguna» y botones Cancelar / Confirmar todo.

### 2.15 Por qué OpenAI en vez de Gemini

La presentación proponía Gemini Flash. Se usa **OpenAI gpt-4o-mini** (también con *function calling*) por el **presupuesto disponible: 12 USD** para desarrollo, pruebas y demo. El diseño no depende del proveedor: `LlmClient` aísla el servicio, así que cambiarlo implica reescribir `OpenAiClient`, sus DTOs y `Pricing`, no el agente. Está documentado en el README («Cambios respecto a la presentación»). Si el profesor insiste, la respuesta honesta es esa: razón de presupuesto, misma técnica, interfaz que permite el cambio.

---

## 3. Preguntas probables del profesor

1. **¿Cómo se evita que el agente haga algo que el usuario no quiere?** Plan primero y **una** confirmación para todo lo que modifica (`AgentLoop.kt:93-110`); cancelar no ejecuta nada ni vuelve a llamar al modelo; el interruptor «Confirmaciones» de Ajustes es una elección explícita del usuario.
2. **¿Qué pasa si el modelo inventa una herramienta o manda argumentos inválidos?** `resolve` (`AgentLoop.kt:143-159`) devuelve error («no existe», JSON inválido) y ese error se le pasa al modelo; no se lanza excepción. Pruebas: `herramientaInexistenteDevuelveError`, `argumentosJsonInvalidosDanErrorSinExcepcion`.
3. **¿Cómo funcionan las dos capas de permisos?** Capa 2: interruptor de la función en Ajustes (DataStore). Capa 1: permiso de Android. `ToolGate.isAllowed` exige ambas (`ToolRegistry.kt:31-32`); si falta una, la herramienta ni se le ofrece al modelo. En la pantalla de Ajustes, encender un interruptor sin permiso lo pide y solo activa la función si se concede (`SettingsScreen.kt:293-317`).
4. **¿Por qué las alarmas solo funcionan 7 días?** Porque `AlarmClock` solo programa hora del día y, como máximo, día de la semana: no admite fecha. `AlarmPlanner` (`AlarmPlanner.kt:31-55`) usa la alarma normal hasta 24 h, repetición por día de la semana hasta 7 días (con advertencia) y rechaza lo posterior sugiriendo un recordatorio.
5. **¿Por qué los recordatorios usan WorkManager y no AlarmManager?** Sobrevive a reinicios y no exige el permiso de alarmas exactas. Limitación: Android puede retrasar unos minutos el aviso; para una hora exacta está la alarma del Reloj (`ReminderScheduler.kt:16`).
6. **¿Cómo leen el calendario y qué pasa si no hay calendario?** `CalendarContract.Instances` (expande eventos recurrentes) en `Dispatchers.IO`; para escribir se usa el calendario visible y escribible, prefiriendo el principal, y si no existe ninguno se crea uno **local** «Agenda IA» (`CalendarGateway.kt:56-58`, `:111-149`).
7. **¿Cómo evitan un bucle infinito o un gasto descontrolado?** `MAX_STEPS = 5`; `max_tokens` 400; contexto recortado a 12 mensajes y resultados a 1 500 caracteres; un solo reintento solo ante 429/5xx; `BudgetGuard` con tope por instalación; modelo único validado en Gradle (`build.gradle.kts:24-28`) y en `LlmConfig`.
8. **¿Cuánto cuesta?** gpt-4o-mini: 0.15 USD/M entrada y 0.60 USD/M salida. Una frase de 3 herramientas (2 rondas) cuesta del orden de **0.001 USD** (≈4 100 tokens de entrada y 350 de salida); el proyecto completo está muy por debajo de los 12 USD. Las pruebas automáticas cuestan 0 (`MockEngine`/`FakeLlm`). Cita las cifras de `docs/costos-openai.md` y el consumo real que mostró el chip, no las de memoria.
9. **¿Dónde queda la API key? ¿Es segura?** En `.env`, ignorado por Git, que Gradle convierte en `BuildConfig` (acepta `OPENAI_API_KEY` u `OPENAI_TOKEN`). **Dentro del APK la clave es extraíble**: el APK no se publica ni se comparte, hay un límite de gasto en el proyecto de OpenAI y `BudgetGuard` en la app, y la clave se revoca al terminar. Una versión pública necesitaría un servidor intermediario. Está dicho en el README.
10. **¿Qué pasa sin internet, con la clave mal puesta o expirada?** `send` captura `IOException` y muestra «Sin conexión…»; 401 muestra «La clave de OpenAI no es válida» o «expiró» (`OpenAiClient.kt:105-119`); el chat no se congela y el historial queda en `ERROR`. Sin clave, la app corre en modo simulado.
11. **¿Por qué una interfaz `LlmClient` y un `FakeLlm`?** Para probar el ciclo sin red ni costo, tener una demo de respaldo y poder cambiar de proveedor. `FakeLlm` no sustituye al modelo real y la UI lo avisa («Modo simulado»).
12. **¿Por qué `CompletableDeferred` para la confirmación?** `AgentLoop.run` es `suspend` y necesita esperar una decisión de la UI sin callbacks; el ViewModel publica el plan en el `StateFlow` y suspende hasta que el usuario toca Confirmar o Cancelar (`AgentViewModel.kt:61-71`).
13. **¿Qué sobrevive a una rotación o a salir y volver?** El `ViewModel` conserva conversación, etapas y plan pendiente; los ajustes están en DataStore y notas e historial en Room. Si se mata el proceso se pierde la conversación en memoria, no el historial.
14. **¿Por qué `fallbackToDestructiveMigration` y una sola base Room?** Proyecto escolar sin datos críticos; evita escribir la migración 1 a 2. Borra el contenido al subir de versión; en producción habría que migrar. Una sola base (singleton) porque varias instancias sobre el mismo archivo causan bloqueos; el esquema 1 y 2 se exportan en `schemas/`.
15. **¿Qué parte escribió la IA y qué entienden ustedes?** Se generó con asistencia de Claude a partir del diseño del equipo; yo revisé el código, lo probé en mi celular y lo subí desde mi cuenta, y Javier revisó cada PR en el suyo. Explica con tus palabras el ciclo del agente, los permisos y los controles de costo; no improvises lo que no leíste. Si preguntan por qué un solo integrante subió todo, di la verdad: el equipo quedó de dos personas; Javier revisó, probó y corrigió.

---

## 4. Antes de subir cada PR: qué revisar y probar

1. **Lee el código** del PR con su explicación de la sección 2 al lado. Marca dudas y resuélvelas antes de subir. No subas lo que no puedas explicar.
2. **Compila y prueba** (celular físico por USB, nunca emulador; `adb devices` debe listarlo):
   - PR1: `./gradlew assembleDebug` (no hay pruebas todavía).
   - PR2: `./gradlew testDebugUnitTest assembleDebug` y 10 pruebas; Javier corre `connectedDebugAndroidTest` (2 pruebas Room).
   - PR3: 28 acumuladas (18 nuevas). PR4: 39 acumuladas (11 nuevas). PR5: **95** acumuladas (56 nuevas).
   - Si una falla, no la «arregles» cambiando la prueba sin entender por qué.
3. **Recorrido en tu celular** (modo simulado: `.env` sin clave o `LLM_MOCK=true`), según el PR:
   - PR2: crear, buscar, filtrar y borrar notas; el historial vacío se muestra bien.
   - PR3: Ajustes: conceder y negar permisos de calendario, notificaciones y micrófono; negar dos veces para ver «Abrir ajustes del sistema»; modo oscuro; interruptor apagado; alarma a 3 días (advertencia de repetición) y a 10 días (error); recordatorio a 1-2 minutos (llega la notificación).
   - PR4: conceder calendario, crear evento con el botón, verlo en el calendario del teléfono; consultar un rango.
   - PR5: en Agente, «Agenda el examen de cálculo el viernes a las 10, ponme una alarma una hora antes y anota que debo repasar integrales» debe mostrar el plan con 3 acciones y **una** confirmación; confirma y revisa evento, alarma y nota. Prueba **Cancelar** (no cambia nada), una consulta («¿qué tengo hoy?», sin confirmación), rotar con plan pendiente, apagar «Calendario» en Ajustes y repetir, y el micrófono.
4. **Qué hace Javier por cada PR**: lee el diff, `gh pr checkout <n> --repo jesusGoliat/Agenda_AI`, compila **ese SHA**, instala en **su** celular, reproduce al menos un caso y comenta (*Comment*) citando archivo:línea, lo observado y la recomendación; si no lo reproduce, lo plantea como pregunta «please confirm». Tú contestas cada comentario antes de mergear.
5. **Seguridad antes de cada push** (el repo es **público**):

```bash
git status --short                                       # no deben aparecer .env ni local.properties
git check-ignore -v .env                                 # debe citar la regla de .gitignore
git ls-files | grep -E '(^|/)\.env$|local\.properties|\.pdf$'   # debe salir vacío
git grep -nE "sk-[A-Za-z0-9_-]{10,}"                     # debe salir vacío
```
   La clave vive solo en `.env`, como `OPENAI_TOKEN=` u `OPENAI_API_KEY=`, escrita desde tu editor; **nunca** pegada en un chat, terminal compartida, issue o comentario. Revisa también las capturas antes de commitearlas (sin clave ni datos personales).
6. **Autoría**: identidad propia verificada (`git config user.name` / `user.email`), `git status` y `git diff --cached --stat` antes de cada commit, **nada de `Co-Authored-By`**, y `git log --format="%H%n%an <%ae>%n%B" origin/main..HEAD` antes de cada push.
7. **Antes de PR6**: `grep -rniE "David|Luis|Alexis|luisAgt" README.md docs --exclude-dir=guias` debe salir vacío (el equipo es de 2). Los marcadores pendientes se cierran en 5d.
8. Al terminar cada sesión: `./gradlew --stop`.

---

## 5. Comandos exactos

> Variables útiles (ajusta si tus rutas cambian):
> ```bash
> ENTREGA=/home/jesus/Desktop/Materias/Moviles/Agenda_AI_entrega
> REPO=$HOME/Desktop/Materias/Moviles/Agenda_AI_repo      # carpeta NUEVA, fuera de Agenda_AI
> B=app/src/main/java/mx/ipn/escom/agendaia
> ```
> Los cuerpos de PR (`~/pr2.md` …) se escriben **fuera** del repo para no commitearlos. Completa lo que está entre `<>` con datos reales antes de crear el PR.

### 5a) Paso 1, commit inicial en `main`

```bash
# 1. Carpeta nueva y limpia. NO uses ~/Desktop/Materias/Moviles/Agenda_AI (ya existe) ni copies carpetas con .git adentro.
mkdir -p "$REPO" && cd "$REPO"
git init -b main

# 2. Verifica que de verdad es un historial nuevo (LECCIONES §1)
ls -la .git                   # debe existir (acaba de crearse), con HEAD apuntando a main
git log --oneline             # debe fallar: "does not have any commits yet"
git branch --show-current     # main

# 3. Identidad: debe ser la tuya (jesusGoliat)
git config --global user.name; git config --global user.email
git config user.name; git config user.email      # los locales, si existen, mandan sobre los globales
# Si algo está mal:
# git config user.name "Jesús Ángel González Arellano"; git config user.email "<tu correo de GitHub>"

# 4. Copia la base (la forma con /. incluye archivos ocultos como .gitignore)
cp -r "$ENTREGA"/pr1-base/. .
chmod +x gradlew
git status                    # todo en "Untracked"; NO debe haber .env ni local.properties
git status --ignored --short | head

# 5. Commit 1: .gitignore, .env.example y README
git add .gitignore .env.example README.md
git diff --cached --stat
git commit -m "Agrega .gitignore, .env.example y README inicial"

# 6. Commit 2: Gradle wrapper y versiones fijadas
git add gradle.properties settings.gradle.kts build.gradle.kts gradlew gradlew.bat gradle \
        app/build.gradle.kts app/proguard-rules.pro
git diff --cached --stat
git commit -m "Agrega Gradle wrapper y versiones fijadas"

# 7. Commit 3: contrato de herramientas, ajustes y núcleo de UI
git add app/src/main/AndroidManifest.xml app/src/main/res \
        $B/AgendaApp.kt $B/MainActivity.kt $B/di/AppContainer.kt \
        $B/tools $B/settings/SettingsRepository.kt \
        $B/core/ui/FormSheet.kt $B/core/ui/Formats.kt $B/core/ui/PlaceholderScreen.kt $B/core/ui/theme
git diff --cached --stat
git commit -m "Agrega contrato de herramientas, ajustes en DataStore y nucleo de UI"

# 8. Commit 4: pantalla de inicio, navegación y stubs de módulos
git add $B/home $B/core/ui/navigation \
        $B/calendar $B/alarms $B/reminders $B/notes $B/history $B/agent $B/settings/SettingsScreen.kt
git diff --cached --stat
git commit -m "Agrega pantalla de inicio, navegacion y stubs de modulos"

# 9. Nada debe quedar sin commitear y nada ignorado debe haberse colado
git status --short                      # vacío
git ls-files | wc -l                    # debe coincidir con los archivos de pr1-base (46)
git ls-files | grep -E '(^|/)\.env$|local\.properties|\.pdf$'   # vacío
git ls-files -s gradlew                 # debe empezar con 100755

# 10. Compila ANTES de subir (los commits 2 y 3 no compilan solos; el conjunto sí)
echo "sdk.dir=$HOME/Android/Sdk" > local.properties     # ignorado por Git
cp .env.example .env                                     # sin clave = modo simulado
./gradlew assembleDebug
./gradlew --stop
git status --short                                       # sigue vacío (local.properties y .env ignorados)

# 11. Verificación de autoría y secretos
git log --format="%H%n%an <%ae>%n%B" | less              # solo tu nombre/correo, sin Co-Authored-By
git log --format="%an <%ae>" | sort | uniq -c            # una sola línea: tú
git grep -nE "sk-[A-Za-z0-9_-]{10,}"                     # vacío
git check-ignore -v .env                                 # cita la regla de .gitignore

# 12. Remoto y push (repo vacío: no hay nada que mezclar)
git remote add origin git@github.com:jesusGoliat/Agenda_AI.git
git remote -v
git push -u origin main
```

Nota honesta: los commits 2 y 3 por separado no compilan (el 2 no tiene código, el 3 no tiene navegación ni stubs); el árbol final del commit 4 sí. Si prefieres que cada commit compile, junta 3 y 4 en uno, pero perderás el historial didáctico. Si el `git push` falla por SSH, verifica `ssh -T git@github.com` o usa la URL HTTPS con `gh auth login`.

Después del push, avisa a Javier: hace `gh repo fork jesusGoliat/Agenda_AI --clone` (su `origin` = su fork, `upstream` = jesusGoliat) y revisa el árbol de PR1 en un clon limpio.

### 5b) Pasos 2, 3, 4 y 5: PR por rama (misma receta)

Receta común, con `<rama>` y `<carpeta>` de la tabla 1.1. Repite **completa** para cada PR, uno por vez y mergeado antes del siguiente.

```bash
cd "$REPO"
git checkout main && git pull
git checkout -b <rama>
cp -r "$ENTREGA"/<carpeta>/. .
git status
```

`git status` mostrará los archivos que **reemplazan un stub (o una versión anterior) como modificados (`M`)** y los nuevos como `??`; los `M` esperados están en la tabla 1.3. **Es correcto**: el stub de PR1 es el que cede su lugar al módulo real. Si aparece algo `M` que no está en la tabla, o algo en `gradle/`, `AndroidManifest.xml` o `.env`, detente y revisa. Después:

```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties 2>/dev/null; [ -f .env ] || cp .env.example .env
./gradlew testDebugUnitTest assembleDebug     # conteo acumulado esperado en la tabla 1.1
./gradlew installDebug                        # celular físico; recorrido de la sección 4.3
./gradlew --stop
```

Al final de cada PR, **publicar y pedir revisión** (el ejemplo usa PR2; cambia rama, título y archivo de cuerpo):

```bash
git push -u origin <rama>
gh pr create --draft --base main --head <rama> --title "<título>" --body-file ~/prN.md
N=$(gh pr view --json number -q .number); echo "PR #$N"

# Javier no es colaborador todavía: no se le puede asignar como reviewer, se le menciona.
gh pr comment $N --body "@Javier-Gamez please review this PR: gh pr checkout $N --repo jesusGoliat/Agenda_AI, build that SHA, install it on your physical phone and reproduce at least one case. Leave your findings as a Comment citing file:line, what you observed and a recommendation."

# Espera su comentario, contesta lo que pregunte y corrige si hace falta (nuevo commit + git push).
gh pr view $N --comments                      # lee su revisión
gh pr ready $N                                # quita el Draft
# SOLO DESPUÉS de la revisión de Javier:
gh pr merge $N --merge --delete-branch        # --merge conserva commits y autoría; no squash
git checkout main && git pull
```

#### PR2: `feature/notas-historial` (carpeta `pr2-notas-historial`)

```bash
cd "$REPO"
git checkout main && git pull
git checkout -b feature/notas-historial
cp -r "$ENTREGA"/pr2-notas-historial/. .
git status        # M: HistoryScreen, NotesModule, NotesScreen, NuevaNotaSheet (stubs); resto "??"

# 1) Base de datos y esquema
git add $B/data app/schemas
git diff --cached --stat
git commit -m "Agrega base de datos Room v1 con esquema exportado"

# 2) Notas
git add $B/notes app/src/main/res/values/strings_notes.xml
git diff --cached --stat
git commit -m "Agrega modulo de notas: repositorio, herramientas del agente y pantalla"

# 3) Historial
git add $B/history app/src/main/res/values/strings_history.xml
git diff --cached --stat
git commit -m "Agrega historial del agente con ejecuciones y pasos en Room"

# 4) Pruebas
git add app/src/test app/src/androidTest
git diff --cached --stat
git commit -m "Agrega 10 pruebas unitarias y 2 instrumentadas de Room"

git status --short      # vacío
```

```bash
cat > ~/pr2.md <<'EOF'
## What changed?
- Adds the Room database (`AppDatabase` v1, schema exported to `app/schemas/.../1.json`) shared by notes and the agent history.
- Notes: `NoteEntity`/`NoteDao`, `NoteRepository` with validation, `NotesViewModel`, the notes screen and the new-note sheet, plus the agent tools `guardar_nota` (asks for confirmation) and `buscar_notas` (read-only).
- History: `AgentRunEntity`/`AgentStepEntity` with cascade delete, `HistoryRepository`, `HistoryViewModel` and the history screen.
- Replaces the PR1 stubs `NotesModule`, `NotesScreen`, `NuevaNotaSheet` and `HistoryScreen` (they show up as modified, not added).
- 10 JVM unit tests and 2 instrumented tests (`AppDatabaseTest`, need a physical phone).

## Why?
The agent needs to save and search notes and to keep a trace of every instruction and step. Room gives a single local store that survives restarts and exposes `Flow`, so the UI refreshes by itself.

## QA evidence
- `./gradlew testDebugUnitTest assembleDebug`: <10 tests, 0 failures> on SHA `<sha>`.
- Physical phone `<model, Android X>`: create, edit, search, filter and delete notes; history screen opens empty without crashing.
- Reviewer (`@Javier-Gamez`): <result of his run, `connectedDebugAndroidTest`>.
- No secrets: `git grep -nE "sk-[A-Za-z0-9_-]{10,}"` is empty; `.env` is ignored.

## Risk / rollback
- Risk: `fallbackToDestructiveMigration` clears local data when the schema version changes; acceptable for this coursework app (PR5 bumps to v2).
- Rollback: `git revert -m 1 <merge sha>` restores the stubs from PR1; no other module depends on these files except the agent (PR5).
EOF
```
Título: `Add Room database, notes and agent history`.

#### PR3: `feature/ajustes-alarmas-recordatorios-voz` (carpeta `pr3-ajustes-alarmas-voz`)

```bash
cd "$REPO"
git checkout main && git pull
git checkout -b feature/ajustes-alarmas-recordatorios-voz
cp -r "$ENTREGA"/pr3-ajustes-alarmas-voz/. .
git status        # M: AlarmsModule, NuevaAlarmaSheet, RemindersModule, NuevoRecordatorioSheet, SettingsScreen; resto "??"

# 1) Permisos y pantalla de Ajustes
git add $B/core/permissions $B/settings/SettingsScreen.kt app/src/main/res/values/strings_settings.xml
git diff --cached --stat
git commit -m "Agrega permisos de dos capas y pantalla de Ajustes"

# 2) Alarmas
git add $B/alarms app/src/main/res/values/strings_alarms.xml
git diff --cached --stat
git commit -m "Agrega alarmas con AlarmPlanner (limite de 7 dias) y herramienta poner_alarma"

# 3) Recordatorios y voz
git add $B/reminders $B/voice app/src/main/res/values/strings_reminders.xml app/src/main/res/values/strings_voice.xml
git diff --cached --stat
git commit -m "Agrega recordatorios con WorkManager, dictado y lectura de respuestas"

# 4) Pruebas
git add app/src/test
git diff --cached --stat
git commit -m "Agrega 18 pruebas unitarias de permisos, alarmas y recordatorios"

git status --short      # vacío
```

```bash
cat > ~/pr3.md <<'EOF'
## What changed?
- Settings screen with per-feature switches (calendar, microphone, notifications) that also request the Android permission; permanently denied permissions show an "open system settings" button.
- `AppPermissions`: the Android permissions grouped by feature (layer 1 of the two permission layers; the app switch is layer 2).
- Alarms: `AlarmPlanner` (pure logic), `AndroidAlarmLauncher` (`ACTION_SET_ALARM`) and the `poner_alarma` tool. Android alarms have no date, only time of day and weekday, so dates farther than 7 days return an error that suggests a reminder.
- Reminders: `crear_recordatorio` scheduled with WorkManager and shown as a notification (channel, `POST_NOTIFICATIONS`).
- Voice: dictation with `SpeechRecognizer` (es-MX) and read-aloud with `TextToSpeech`.
- Replaces the PR1 stubs `AlarmsModule`, `NuevaAlarmaSheet`, `RemindersModule`, `NuevoRecordatorioSheet` and `SettingsScreen` (they show up as modified).
- 18 JVM unit tests.

## Why?
The agent can only use a tool when both layers allow it, so the user must be able to see and change both. Alarms and reminders cover near and far dates; voice is the hands-free input and output.

## QA evidence
- `./gradlew testDebugUnitTest assembleDebug`: <28 tests accumulated, 0 failures> on SHA `<sha>`.
- Physical phone `<model, Android X>`: grant/deny each permission, deny twice (open system settings button), dark mode, alarm in 3 days (repeat warning) and in 10 days (error), reminder in 2 minutes (notification arrives), dictation.
- Reviewer (`@Javier-Gamez`): <result of his run>.
- No secrets: `git grep -nE "sk-[A-Za-z0-9_-]{10,}"` is empty.

## Risk / rollback
- Risk: an alarm up to 7 days away repeats weekly until deleted (Android limitation, warned to the user). WorkManager reminders may be delayed a few minutes by battery optimizations.
- Risk: phones without a speech service disable the microphone button (documented).
- Rollback: `git revert -m 1 <merge sha>` restores the PR1 stubs.
EOF
```
Título: `Add settings, permissions, alarms, reminders and voice`.

#### PR4: `feature/calendario` (carpeta `pr4-calendario`)

```bash
cd "$REPO"
git checkout main && git pull
git checkout -b feature/calendario
cp -r "$ENTREGA"/pr4-calendario/. .
git status        # M: CalendarModule, CalendarScreen, NuevoEventoSheet; resto "??"

# 1) Acceso al calendario del teléfono
git add $B/calendar/CalendarGateway.kt
git diff --cached --stat
git commit -m "Agrega CalendarGateway con CalendarContract (Instances y calendario local)"

# 2) Herramientas del agente
git add $B/calendar/CalendarTools.kt $B/calendar/CalendarModule.kt
git diff --cached --stat
git commit -m "Agrega herramientas consultar_eventos y crear_evento"

# 3) Pantalla
git add $B/calendar/CalendarViewModel.kt $B/calendar/CalendarScreen.kt $B/calendar/NuevoEventoSheet.kt app/src/main/res/values/strings_calendar.xml
git diff --cached --stat
git commit -m "Agrega pantalla de calendario y captura de nuevo evento"

# 4) Pruebas
git add app/src/test
git diff --cached --stat
git commit -m "Agrega 11 pruebas unitarias de las herramientas de calendario"

git status --short      # vacío
```

```bash
cat > ~/pr4.md <<'EOF'
## What changed?
- `CalendarGateway` interface and its `CalendarContract` implementation: events are read from the `Instances` table (recurring events are expanded; all-day events are read in UTC) and written to a visible, writable calendar; if the phone has none, a local "Agenda IA" calendar is created.
- Agent tools `consultar_eventos` (read-only, max 31 days) and `crear_evento` (asks for confirmation, 5 to 1440 minutes).
- Calendar screen (day/week/month, upcoming events, permission request) and the new-event sheet.
- Replaces the PR1 stubs `CalendarModule`, `CalendarScreen` and `NuevoEventoSheet` (they show up as modified).
- 11 JVM unit tests with a fake gateway (no Android needed).

## Why?
Calendar is the main tool of the agent ("schedule my exam on Friday at 10"). Hiding `CalendarContract` behind an interface keeps the tools testable on the JVM.

## QA evidence
- `./gradlew testDebugUnitTest assembleDebug`: <39 tests accumulated, 0 failures> on SHA `<sha>`.
- Physical phone `<model, Android X>`: grant the permission, create an event from the sheet and see it in the phone calendar app, query a range, permission denied shows the request button.
- Reviewer (`@Javier-Gamez`): <result of his run>.
- No secrets: `git grep -nE "sk-[A-Za-z0-9_-]{10,}"` is empty.

## Risk / rollback
- Risk: writes real events to the user's calendar (always behind a confirmation unless the user turns confirmations off in Settings).
- Risk: the local calendar is created only when no writable calendar exists.
- Rollback: `git revert -m 1 <merge sha>` restores the PR1 stubs.
EOF
```
Título: `Add calendar module (read and create events)`.

#### PR5: `feature/agente-openai` (carpeta `pr5-agente`; requiere PR2, PR3 y PR4 ya en `main`)

```bash
cd "$REPO"
git checkout main && git pull
git checkout -b feature/agente-openai
cp -r "$ENTREGA"/pr5-agente/. .
git status        # M: agent/ChatScreen.kt, di/AppContainer.kt, data/AppDatabase.kt; resto "??"
git diff --stat   # los 3 modificados solo agregan lo del agente (usageDao, agentLoop, chat real)

# 1) Cliente OpenAI, simulado, costos y Room v2
git add $B/llm $B/data/AppDatabase.kt app/schemas
git diff --cached --stat
git commit -m "Agrega cliente OpenAI, modo simulado, control de costos y Room v2 (consumo_ia)"

# 2) Ciclo del agente y cableado
git add $B/agent/AgentLoop.kt $B/agent/AgentModels.kt $B/agent/RoomAgentHistory.kt $B/di/AppContainer.kt
git diff --cached --stat
git commit -m "Agrega ciclo del agente con plan, una confirmacion y limite de pasos"

# 3) Pantalla del agente
git add $B/agent/AgentViewModel.kt $B/agent/ChatScreen.kt $B/agent/ConfirmationCard.kt app/src/main/res/values/strings_agent.xml
git diff --cached --stat
git commit -m "Agrega chat del agente con voz, confirmacion y consumo visible"

# 4) Pruebas
git add app/src/test
git diff --cached --stat
git commit -m "Agrega 56 pruebas unitarias del agente, cliente OpenAI y costos"

git status --short      # vacío
./gradlew testDebugUnitTest assembleDebug      # 95 pruebas en verde
```

```bash
cat > ~/pr5.md <<'EOF'
## What changed?
- Adds the AI agent: `AgentLoop` (plan -> single confirmation -> execute -> return results to the model, max 5 steps), `AgentViewModel` and `ChatScreen` with voice input, TTS and a live stage timeline.
- Adds `OpenAiClient` (Ktor + OkHttp, Chat Completions with function calling) behind an `LlmClient` interface, plus `FakeLlm` for `LLM_MOCK=true`.
- Cost controls: single allowed model (`gpt-4o-mini`, validated in Gradle and `LlmConfig`), `max_tokens`, context trimming, at most one retry on 429/5xx, `BudgetGuard` spending cap and a per-request usage log.
- Room database bumped to v2 (`consumo_ia` table, schema `2.json` exported). `AppContainer` now wires the real agent; `RoomAgentHistory` connects it to the history of PR2.
- 56 new unit tests (no network, no cost); 95 in total on top of PR2 to PR4.

## Why?
The project turns one natural-language sentence into several phone actions. The agent must act only through the tools, ask for one confirmation before modifying anything, respect both permission layers (app switch and Android permission) and keep API spending bounded.

## QA evidence
- `./gradlew testDebugUnitTest assembleDebug`: <95 tests, 0 failures> on SHA `<sha>`.
- Physical phone `<model, Android X>`, simulated mode: example sentence -> plan with 3 actions -> one confirmation -> event, alarm and note created; cancel changes nothing; rotation keeps the pending plan.
- Real mode (authorized, <n> requests): consumption chip showed `<x> USD`; matches the OpenAI usage panel.
- Reviewer (`@Javier-Gamez`): <result of his run in simulated mode>.
- No secrets: `git grep -nE "sk-[A-Za-z0-9_-]{10,}"` is empty; `.env` is ignored.

## Risk / rollback
- Risk: the API key is compiled into the debug APK; the APK is never shared. Spending is capped by `BudgetGuard` (default 2.00 USD) and by a limit set in the OpenAI project.
- Risk: Room v2 uses `fallbackToDestructiveMigration` (local data is cleared on upgrade); acceptable for this coursework app.
- Rollback: `git revert -m 1 <merge sha>` returns `AppContainer`, `AppDatabase` and `ChatScreen` to their previous versions; the tools of the other modules are unaffected.
EOF
```
Título: `Add OpenAI agent loop, cost controls and chat screen`. Después: push, `gh pr create`, comentario a Javier, `gh pr ready`, merge (receta común). Tras mergear: `git checkout main && git pull && ./gradlew testDebugUnitTest` debe dar 94 en verde; cuenta con:
```bash
grep -ho 'tests="[0-9]*"' app/build/test-results/testDebugUnitTest/*.xml | tr -dc '0-9\n' | paste -sd+ | bc
./gradlew --stop
```

### 5c) Paso 6: PR `docs/qa` (README final, plan de pruebas y QA)

El plan de pruebas se commitea **antes** de ejecutar cualquier caso (LECCIONES §7).

```bash
cd "$REPO"
git checkout main && git pull
git checkout -b docs/qa
cp -r "$ENTREGA"/pr6-docs/. .
cp /home/jesus/Desktop/Materias/Moviles/Agenda_AI/docs/guias/jesus.md docs/guias/jesus.md   # esta guía (la que está en pr6-docs puede ser anterior)
git status        # README.md modificado (reemplaza el corto de PR1); docs/ nuevo
grep -rniE "David|Luis|Alexis|luisAgt" README.md docs --exclude-dir=guias       # debe salir vacío (equipo de 2)

# 1) El plan de pruebas va SOLO y primero
git add docs/pruebas.md
git diff --cached --stat
git commit -m "docs: plan de pruebas (criterios, riesgos y casos) antes de ejecutar el QA"

# 2) Resto de documentos
git add docs/costos-openai.md docs/verificacion-lecciones.md docs/guias
git diff --cached --stat
git commit -m "docs: costos de OpenAI, verificacion de lecciones y guias del equipo"

# 3) README final
git add README.md
git diff --cached --stat
git commit -m "docs: README final con instalacion, limitaciones y uso de IA"

git grep -nE "sk-[A-Za-z0-9_-]{10,}"      # vacío
git log --format="%H%n%an <%ae>%n%B" origin/main..HEAD
git push -u origin docs/qa
```

```bash
cat > ~/pr6.md <<'EOF'
## What changed?
- Final README (installation, usage, limitations, team, honest AI-use statement), `docs/pruebas.md` (test plan with criteria, risks and cases), `docs/costos-openai.md`, `docs/verificacion-lecciones.md` and the team guides.
- The test plan is committed first, before any case is executed; results are added in later commits.

## Why?
The course requires the plan before the execution, and the README must tell how to run the project from a clean clone.

## QA evidence
- To be filled while executing the plan (SHA tested, device, results, findings and verdict in `docs/pruebas.md`; screenshots in `docs/img/`).

## Risk / rollback
- Docs only; no code changes. Rollback: `git revert -m 1 <merge sha>`.
EOF

gh pr create --draft --base main --head docs/qa \
  --title "Add final README, test plan and project docs" --body-file ~/pr6.md
N=$(gh pr view --json number -q .number)
gh pr comment $N --body "@Javier-Gamez please read the README and the test plan (docs/pruebas.md) and tell me if anything is unclear or wrong. The plan is already committed; I will run my cases next and you will run the compatibility and accessibility ones on your phone."
```

**Mantén el PR en Draft mientras ejecutas tu parte del QA**, así el historial muestra primero el plan y luego los resultados:

```bash
# Ejecutar los casos que te tocan en tu celular físico sobre el SHA de main (docs/pruebas.md)
git rev-parse HEAD                       # anota el SHA probado
mkdir -p docs/img
adb exec-out screencap -p > docs/img/01-cp01-plan.png      # una por caso, nombre NN-cpXX-descripcion.png
# Revisa cada captura: sin la API key y sin datos personales reales.

# Resultados en commits posteriores (sin alterar criterios, riesgos ni casos)
git add docs/pruebas.md docs/img
git commit -m "docs: resultados de mis casos de prueba con capturas"
git add docs/costos-openai.md && git commit -m "docs: consumo real de OpenAI"
git add README.md && git commit -m "docs: evidencias en el README"
git push

gh pr ready $N
# SOLO DESPUÉS de la revisión de Javier:
gh pr merge $N --merge --delete-branch
git checkout main && git pull
./gradlew --stop
```

**Javier (pruebas secundarias y correcciones)** trabaja desde su fork y manda PR hacia `jesusGoliat/Agenda_AI`: sus fichas del plan (casos de compatibilidad, entorno y accesibilidad: permiso denegado, negado permanentemente, modo oscuro, interruptor apagado, sin servicio de voz, texto 200 % y TalkBack) con su nombre, fecha, SHA, dispositivo y capturas, y los arreglos pequeños en ramas `fix/<tema>`. Los revisas tú: `gh pr checkout <n>`, compilar, comprobar, `gh pr comment`, `gh pr merge <n> --merge --delete-branch`. Sus resultados entran **después** de `docs/qa` para no chocar en `pruebas.md`. **Conclusiones:** la tuya va en primera persona en el README («Jesús Ángel González Arellano: …»): qué entendías antes, qué entiendes ahora y qué te sorprendió. Debe ser tuya, no generada. La de Javier la manda él por PR desde su fork.

### 5d) Cierre: invitación, fecha, boletas, ligas a SHA y autoría

```bash
cd "$REPO" && git checkout main && git pull

# 1. Fecha y boletas (si aún no están)
grep -rn "FECHA_PENDIENTE\|BOLETA_PENDIENTE\|_pendiente_" README.md docs
# sed -i 's/FECHA_PENDIENTE/<fecha de entrega>/' README.md
# sed -i '/Javier-Gamez/s/BOLETA_PENDIENTE/<boleta Javier>/' README.md
# (en una rama docs/cierre con PR, igual que los demás; no commitees directo en main)

# 2. Invitar a Javier como colaborador (al final) y comprobar que aceptó
gh api -X PUT repos/jesusGoliat/Agenda_AI/collaborators/Javier-Gamez -f permission=push
gh api repos/jesusGoliat/Agenda_AI/invitations --jq '.[].invitee.login'     # pendientes de aceptar

# 3. SHA final y ligas fijadas a SHA (evidencias y README apuntan a /blob/<sha>/, no a /blob/main/)
SHA=$(git rev-parse HEAD); echo "$SHA"
git grep -n "blob/main\|tree/main" -- README.md docs      # debe estar vacío; si no, reemplaza por $SHA
git grep -n "PENDIENTE\|_pendiente_" -- README.md docs    # vacío o justificado
git diff --stat <sha_probado> HEAD -- app | tail -1       # vacío = no cambió código desde el QA

# 4. Autoría: solo deben aparecer Jesús y Javier
git log --format="%an <%ae>" | sort | uniq -c
git log --format="%B" | grep -i "co-authored-by"          # vacío
git grep -nE "sk-[A-Za-z0-9_-]{10,}"                      # vacío
git ls-files | grep -E '(^|/)\.env$|local\.properties|\.pdf$|LECCIONES'   # vacío

# 5. Un clon limpio debe compilar (prueba final)
cd /tmp && rm -rf clon_prueba && git clone https://github.com/jesusGoliat/Agenda_AI.git clon_prueba && cd clon_prueba
echo "sdk.dir=$HOME/Android/Sdk" > local.properties && cp .env.example .env
./gradlew testDebugUnitTest assembleDebug && ./gradlew --stop
```

Si en `uniq -c` aparece un nombre o correo distinto de los dos (por ejemplo, un correo tuyo diferente por tu configuración local), corrígelo **antes** de invitar a Javier; una vez que otros clonaron, reescribir historia es doloroso.

---

## 6. Pendientes que solo tú puedes cerrar

- [ ] **Nueva API key**: la actual **expiró** (la app lo dice: «La clave de OpenAI expiró»). Genera otra en platform.openai.com, escríbela **desde tu editor** en `.env` como `OPENAI_TOKEN=` u `OPENAI_API_KEY=` (con `LLM_MOCK=false`) y fija un límite de gasto en el proyecto de OpenAI.
- [ ] **Prueba real con OpenAI** (~5 instrucciones, centavos de dólar): recompila, instala, anota el chip («IA: x / 2.00 USD · n solicitudes») para `docs/costos-openai.md`; después vuelve a `LLM_MOCK=true` si ya no la necesitas.
- [ ] **Leer y entender** todo el código (secciones 1.2 y 2) y poder contestar la sección 3 sin leer.
- [ ] Verificar la **identidad Git** global y local antes del primer commit.
- [ ] **Fecha de entrega** en el README (`FECHA_PENDIENTE`).
- [ ] **Boleta de Javier** en el README (`BOLETA_PENDIENTE`); la tuya ya está.
- [ ] **Capturas con adb** en tu celular físico para los casos que te toquen, revisadas (sin clave ni datos personales).
- [ ] **Ejecutar tu parte del QA** y llenar `docs/pruebas.md` (SHA probado, dispositivo, resultados, hallazgos, dictamen) **después** de commitear el plan.
- [ ] **Tu conclusión** en primera persona en el README (y recordarle a Javier que escriba la suya).
- [ ] **Revisar y mergear** los PR de Javier (fichas, correcciones y conclusión) y esperar su revisión antes de mergear cada uno de los tuyos.
- [ ] **Invitar a Javier** como colaborador (5d) y confirmar que aceptó.
- [ ] **Ligas fijadas a SHA** y SHA probado = SHA final; `git log` con solo Jesús y Javier y sin `Co-Authored-By`.
- [ ] Revocar o rotar la API key al terminar la entrega y `./gradlew --stop`.
