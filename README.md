# Agenda IA — Asistente de agenda con un agente de IA que ejecuta acciones en el teléfono

---

## Portada

- **Institución:** Instituto Politécnico Nacional · Escuela Superior de Cómputo
- **Asignatura:** Desarrollo de aplicaciones móviles nativas
- **Grupo:** 7CV4
- **Profesor:** Gabriel Hurtado Avilés
- **Fecha de entrega:** FECHA_PENDIENTE

| Integrante | Boleta | GitHub |
|---|---|---|
| Jesús Ángel González Arellano | 2022630690 | [jesusGoliat](https://github.com/jesusGoliat) |
| Javier de Jesus Gamez Rosas | BOLETA_PENDIENTE | [Javier-Gamez](https://github.com/Javier-Gamez) |

---

## Estructura del repositorio

```text
Agenda_AI/
├── app/src/main/java/mx/ipn/escom/agendaia/
│   ├── agent/            Ciclo del agente, chat y tarjeta de confirmación
│   ├── llm/              Cliente OpenAI (Ktor), costo, tope de gasto y modo simulado
│   ├── tools/            Contrato Tool, esquemas JSON y filtro de permisos
│   ├── core/             Tema, navegación, formularios comunes y permisos
│   ├── home/  di/        Pantalla de inicio e inyección de dependencias
│   ├── settings/         Ajustes (DataStore y pantalla)
│   ├── alarms/           poner_alarma (AlarmClock) y Nueva alarma
│   ├── reminders/        crear_recordatorio (WorkManager + notificación)
│   ├── voice/            Dictado (SpeechRecognizer) y lectura (TextToSpeech)
│   ├── calendar/         consultar_eventos / crear_evento (CalendarContract)
│   ├── notes/            guardar_nota / buscar_notas (Room) y pantalla Notas
│   ├── history/          Historial del agente en Room
│   └── data/             Base de datos Room
├── app/src/test/         Pruebas unitarias JVM (sin red, sin costo)
├── app/src/androidTest/  Pruebas instrumentadas (celular físico)
├── docs/                 Plan de pruebas, costos, verificación de lecciones, guías por integrante
├── .env.example          Plantilla de configuración (sin secretos)
└── gradle/               Wrapper y versiones fijadas (libs.versions.toml)
```

---

## Resumen

Agendar un examen implica tres capturas en tres apps (Calendario, Reloj y Notas). **Agenda IA** recibe una sola frase, por ejemplo
«Agenda el examen de cálculo el viernes a las 10, ponme una alarma una hora antes y anota que debo repasar integrales»,
y un agente de IA (OpenAI **gpt-4o-mini** con *function calling*) la divide en llamadas a herramientas de Kotlin que actúan en el
teléfono. Antes de modificar algo, el agente muestra el plan y pide **una sola confirmación**. Cada paso queda en el historial.

| Herramienta | API de Android | Permiso | Confirma |
|---|---|---|---|
| `consultar_eventos` | CalendarContract · query (Instances) | READ_CALENDAR | No |
| `crear_evento` | CalendarContract · insert | WRITE_CALENDAR | Sí |
| `poner_alarma` | Intent `AlarmClock.ACTION_SET_ALARM` | SET_ALARM | Sí |
| `crear_recordatorio` | WorkManager + NotificationManager | POST_NOTIFICATIONS | Sí |
| `guardar_nota` | Room · insert | Ninguno | Sí |
| `buscar_notas` | Room · query | Ninguno | No |

| Documento | Contenido |
|---|---|
| [docs/pruebas.md](docs/pruebas.md) | Plan de pruebas (criterios, riesgos, casos) y resultados |
| [docs/costos-openai.md](docs/costos-openai.md) | Controles y estimación del costo de la API |
| [docs/verificacion-lecciones.md](docs/verificacion-lecciones.md) | Lista de verificación de las lecciones aprendidas |
| [docs/guias/](docs/guias/) | Guía de cada integrante: su módulo, explicación y comandos |

### Cambios respecto a la presentación

- **Modelo:** la presentación proponía Gemini Flash. Se usa **OpenAI gpt-4o-mini**, también con *function calling*, por el
  presupuesto disponible (12 USD para desarrollo, pruebas y demo). El modelo se define en `.env` y solo se acepta `gpt-4o-mini`.
- **Alcance:** se incluyeron también las «mejoras futuras» de voz (dictado y lectura) y los recordatorios con notificación.

---

## Instalación y ejecución

### Entorno probado

| Componente | Versión |
|---|---|
| SO | Linux (Ubuntu) |
| JDK | 21 |
| Android Studio | 2026.2.1 (opcional; todo funciona por consola) |
| Android Gradle Plugin / Gradle / Kotlin | 8.7.2 / 8.9 / 2.0.21 |
| compileSdk / targetSdk / minSdk | 35 / 35 / 26 (Android 8.0+) |
| Dispositivo | Celular Android físico por USB (no se usa emulador) |

### Pasos

```bash
# 1. Clonar
git clone https://github.com/jesusGoliat/Agenda_AI.git
cd Agenda_AI

# 2. Ruta del SDK de Android (si no usas Android Studio)
echo "sdk.dir=$HOME/Android/Sdk" > local.properties

# 3. Configuración. Sin clave, la app funciona en MODO SIMULADO (sin red ni costo).
cp .env.example .env
#    Para usar OpenAI: edita .env en tu editor (no pegues la clave en chats ni terminales compartidas)
#    y pon OPENAI_API_KEY=... y LLM_MOCK=false

# 4. Pruebas unitarias (usan respuestas simuladas: cero llamadas a la API)
./gradlew testDebugUnitTest

# 5. Instalar en el celular conectado por USB (depuración USB activada)
adb devices
./gradlew installDebug

# 6. Al terminar, liberar memoria
./gradlew --stop
```

La primera compilación descarga Gradle 8.9 y las dependencias (requiere internet y tarda varios minutos).

### Variables de `.env`

| Variable | Por defecto | Uso |
|---|---|---|
| `OPENAI_API_KEY` (o `OPENAI_TOKEN`) | vacía | Clave de OpenAI. Vacía = modo simulado. |
| `OPENAI_MODEL` | `gpt-4o-mini` | Único modelo permitido; otro valor detiene la compilación. |
| `OPENAI_MAX_TOKENS` | `400` | Tope de tokens de salida por solicitud (50–800). |
| `OPENAI_BUDGET_USD` | `2.00` | Tope de gasto acumulado por instalación; al llegar, la app deja de llamar a la API. |
| `LLM_MOCK` | `true` | `true` = respuestas simuladas sin costo. |

> **Seguridad:** `.env` está en `.gitignore`. La clave se compila dentro del APK de depuración, así que **el APK no se publica ni se
> comparte**. Se recomienda además fijar un límite de gasto en el proyecto de platform.openai.com.

### Uso rápido

1. **Ajustes → Permisos y autorizaciones:** concede Calendario, Notificaciones y Micrófono.
2. **Agente** (botón central): escribe o dicta la frase de ejemplo → revisa el plan → **Confirmar todo**.
3. Revisa el evento en tu calendario, la alarma en Reloj y la nota en **Notas**; los pasos aparecen en **Historial**.
4. Las capturas manuales (Nuevo evento, alarma, nota y recordatorio) están en **Inicio → Accesos rápidos**.

---

## Problemas conocidos y limitaciones

- **Alarmas:** `AlarmClock` solo programa una hora del día. Para fechas a 2–7 días se crea una alarma **semanal** del día
  correspondiente (la app lo avisa); a más de 7 días se rechaza y se sugiere un recordatorio.
- **Voz:** requiere un servicio de reconocimiento (Google). Si el teléfono no lo tiene, el botón de micrófono se deshabilita.
- **Modo simulado:** interpreta frases con reglas simples; no sustituye al modelo real.
- **Clave en el APK:** es aceptable para una demo escolar; una versión pública necesitaría un servidor intermediario.

---

## Equipo, módulos y uso de IA

| Integrante | Módulos | Rama / PR |
|---|---|---|
| Jesús Ángel González Arellano | Todo el código de la app: base, notas e historial, ajustes, permisos, alarmas, recordatorios, voz, calendario, agente, cliente OpenAI y control de costos; pruebas con OpenAI real | `main` (commit inicial), `feature/notas-historial`, `feature/ajustes-alarmas-recordatorios-voz`, `feature/calendario`, `feature/agente-openai`, `docs/qa` |
| Javier de Jesus Gamez Rosas | Revisión de cada PR reproduciendo casos en su celular, pruebas secundarias (Room instrumentadas, compatibilidad y accesibilidad) y correcciones finales | Revisiones en los PR · `qa/javier-secundarias` · `fix/...` |

**Uso de IA (nota veraz):** el código y la documentación se generaron con asistencia de Claude (Anthropic) a partir del diseño
del equipo en la presentación del proyecto. Cada integrante revisó su parte, la probó en su propio celular y la
subió desde su cuenta. Jesús revisó, probó en su celular y subió todos los módulos; Javier revisó cada pull request,
ejecutó las pruebas secundarias y subió las correcciones finales. Las conclusiones de cada integrante las escribió esa
persona. El historial de commits refleja quién subió cada parte.

### Colaboradores del repositorio

Las invitaciones se envían al final, desde la cuenta del dueño del repositorio:

```bash
gh api -X PUT repos/jesusGoliat/Agenda_AI/collaborators/Javier-Gamez -f permission=push
```

---

## Evidencias

Las capturas se toman en el celular físico sobre el SHA final, con
`adb exec-out screencap -p > docs/img/NN-cpXX-descripcion.png`, y se ligan a los casos de [docs/pruebas.md](docs/pruebas.md).

**Pendiente:** agregar las capturas al ejecutar el plan de pruebas.

---

## Conclusiones

> Cada integrante escribe la suya en primera persona: qué entendía antes, qué entiende ahora y qué le sorprendió.

**Jesús Ángel González Arellano:** _pendiente_

**Javier de Jesus Gamez Rosas:** _pendiente_

---

## Referencias (APA)

- Android Developers. (s.f.). *Calendar provider overview*. https://developer.android.com/identity/providers/calendar-provider
- Android Developers. (s.f.). *AlarmClock*. https://developer.android.com/reference/android/provider/AlarmClock
- Android Developers. (s.f.). *Schedule tasks with WorkManager*. https://developer.android.com/develop/background-work/background-tasks/persistent
- Android Developers. (s.f.). *Save data in a local database using Room*. https://developer.android.com/training/data-storage/room
- Android Developers. (s.f.). *DataStore*. https://developer.android.com/topic/libraries/architecture/datastore
- Android Developers. (s.f.). *Request runtime permissions*. https://developer.android.com/training/permissions/requesting
- JetBrains. (s.f.). *Ktor Client*. https://ktor.io/docs/client-create-new-application.html
- OpenAI. (s.f.). *Function calling*. https://platform.openai.com/docs/guides/function-calling
- OpenAI. (s.f.). *API pricing*. https://openai.com/api/pricing
