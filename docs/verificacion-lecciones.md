# Verificación de LECCIONES_APRENDIDAS.md

Estado: **Cumple** · **Pendiente** (lo cierra el equipo) · **No aplica** (con motivo).
Fecha de esta revisión: 2026-12-03, sobre el código preparado antes del primer commit.

## §0 y §0.1 — Portada y formato del README

| Punto | Estado | Evidencia |
|---|---|---|
| Datos de la portada (nombre, boleta, grupo, asignatura, profesor, fecha) | **Pendiente** | `README.md` → Portada. Faltan la fecha (`FECHA_PENDIENTE`) y la boleta de Javier (`BOLETA_PENDIENTE`). |
| Orden: título, Portada, Estructura, Resumen + tabla, secciones propias, Evidencias, Conclusiones, Referencias APA | Cumple | `README.md` |
| Secciones separadas con `---` | Cumple | `README.md` |
| Instalación reproducible con versiones del entorno | Cumple | `README.md` → Instalación. Se simuló un clon limpio con esos pasos: compila y pasa las pruebas. |
| Evidencias `**descripción**` + `![...](img/NN-nombre.png)` | **Pendiente** | Se agregan al ejecutar `docs/pruebas.md`. |
| Conclusiones en primera persona | **Pendiente** | Cada integrante escribe la suya; no las redactó la IA. |
| Referencias en formato APA | Cumple | `README.md` → Referencias |

## §1 — Control de versiones

| Punto | Estado | Evidencia |
|---|---|---|
| Ningún `Co-Authored-By` ajeno; autor = el integrante | Cumple (por proceso) | Claude no hizo ningún commit. Cada guía (`docs/guias/*.md`) incluye la revisión `git log --format="%H%n%an <%ae>%n%B"` antes del push. |
| Verificar identidad (`git config user.name/email`) | Cumple (por proceso) | Paso 2 de cada guía |
| `.gitignore` desde el primer commit (`.env`, PDFs, apuntes, LECCIONES) | Cumple | `.gitignore` va en el primer commit del PR base |
| Historial nuevo de verdad (`rm -rf .git`, `git log` vacío) | Cumple (por proceso) | Guía de Jesús, PR base. El repo de GitHub se creó vacío. |
| `git status` + `git diff --cached` antes de cada commit | Cumple (por proceso) | Todas las guías |

## §2 y §6 — Dispositivo físico

| Punto | Estado | Evidencia |
|---|---|---|
| Probar en celular físico por USB, nunca emulador | **Pendiente** | Plan en `docs/pruebas.md`. Durante el desarrollo no había un celular conectado. |
| IP de la laptop en lugar de `localhost` | No aplica | La app no usa un backend local; llama directo a api.openai.com. |
| `./gradlew --stop` al terminar | Cumple | README y guías |

## §3 y §5 — Versiones

| Punto | Estado | Evidencia |
|---|---|---|
| Versiones fijadas al entorno real (AGP 8.7.2, Gradle 8.9, Kotlin 2.0.21, JDK 21) | Cumple | `gradle/libs.versions.toml`, `gradle/wrapper/gradle-wrapper.properties` |
| No asumir «lo más nuevo» | Cumple | Lint avisa de versiones nuevas (`GradleDependency`). Se ignoran a propósito. |
| `gradle-wrapper.jar` en el repo; no regenerar `gradlew` en los PR | Cumple | Lo sube solo el PR base. Las guías lo prohíben en los demás PR. |

## §4 — Otras buenas prácticas

| Punto | Estado | Evidencia |
|---|---|---|
| No pegar claves ni tokens en el chat ni en terminales compartidas | Cumple (por proceso) | README y guías: la clave se escribe en `.env` desde un editor |
| No hay secretos en el repo | Cumple | `.env` ignorado, `.env.example` sin clave. Búsqueda `sk-…` sin resultados en el árbol. |
| Capturas con nombre significativo (`NN-cpXX-desc.png`) vía `adb` | **Pendiente** | Convención en README y en `docs/pruebas.md` |
| Bug conocido documentado antes que un arreglo apresurado | Cumple | README → Problemas conocidos |

## §5 — Lecciones de la Tarea 2

| Punto | Estado | Evidencia |
|---|---|---|
| Revisar la fecha límite en todo el enunciado | **Pendiente** | Falta la fecha de entrega |
| Un solo origen para los textos, en español | Cumple | `res/values/strings*.xml` (es-MX) y `core/ui/Formats.kt` |
| Pruebas automáticas baratas | Cumple | 95 pruebas JVM sin red (`./gradlew testDebugUnitTest`) |
| `applicationId` propio | Cumple | `mx.ipn.escom.agendaia` |
| Archivos de ejemplo y apuntes fuera del repo | Cumple | `.gitignore` |
| No cambiar la UI después de las capturas | **Pendiente** | Las capturas se toman al final, sobre el SHA final |

## §6 y §7 — QA y entrega

| Punto | Estado | Evidencia |
|---|---|---|
| Criterios (≥ 2), riesgos (≥ 3) y matriz escritos y commiteados **antes** de ejecutar | Cumple / **Pendiente** | `docs/pruebas.md`: 18 requisitos, 10 riesgos y 27 casos. Falta commitearlo en el PR docs/qa antes de ejecutar. |
| ≥ 6 casos en las 6 categorías, accesibilidad con texto ampliado **y** TalkBack | Cumple (plan) / **Pendiente** (ejecución) | CP17, CP18 y demás en `docs/pruebas.md` |
| Ficha completa por caso, con SHA, dispositivo y evidencia | **Pendiente** | Se llena al ejecutar |
| Rama por propósito, commits pequeños, Draft PR en inglés (What/Why/QA/Risk) | Cumple (por proceso) | Guías, sección de comandos |
| Nadie aprueba su propio PR; el revisor reproduce un caso | Cumple (por proceso) | Javier revisa cada PR de Jesús reproduciendo un caso en su celular; Jesús revisa las correcciones de Javier |
| Hallazgos con severidad y dictamen | **Pendiente** | Secciones 8 y 9 de `docs/pruebas.md` |
| Ligas fijadas a SHA; SHA probado = SHA final | **Pendiente** | Al cerrar la entrega |
| Boleta en README | Cumple (por decisión del equipo) | Se pidió incluirla, aunque §6 sugiere omitirla si se entrega por Classroom. El repo es público. |
| Nunca desactivar checks para que pasen | Cumple | No hay checks desactivados |

## §8 — iOS / Codemagic

| Punto | Estado | Evidencia |
|---|---|---|
| Flujo de iOS con Codemagic | No aplica | La app es Android nativa (Kotlin + Compose). No hay versión iOS. |
