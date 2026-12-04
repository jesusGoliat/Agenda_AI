# Costos de la API de OpenAI

Presupuesto total del proyecto: **12 USD** (desarrollo, pruebas y demostración). Modelo único: **gpt-4o-mini**.

## Controles implementados

| Control | Dónde | Valor |
|---|---|---|
| Modelo fijo (lista permitida) | `app/build.gradle.kts` y `llm/LlmConfig.kt` | solo `gpt-4o-mini` |
| Tokens de salida por solicitud | `OPENAI_MAX_TOKENS` → `max_tokens` | 400 (rango 50–800) |
| Pasos máximos del agente | `AgentLoop.MAX_STEPS` | 5 |
| Contexto recortado | `AgentLoop.MAX_PREVIOUS_MESSAGES`, `MAX_TOOL_RESULT_CHARS` | 12 mensajes, 1 500 caracteres |
| Reintentos | `OpenAiClient` | máximo 1, solo ante 429/5xx |
| Cancelar el plan no vuelve a llamar al modelo | `AgentLoop` | — |
| Registro de consumo | Room, tabla `consumo_ia` (`llm/usage/UsageStore.kt`) | tokens y costo por solicitud |
| Consumo visible | Chip en la pantalla del agente | USD gastados / tope · solicitudes |
| Tope de gasto por instalación | `BudgetGuard` + `OPENAI_BUDGET_USD` | 2.00 USD por defecto |
| Pruebas automáticas sin costo | Ktor `MockEngine` y `FakeLlm` | 0 llamadas reales |
| Demo de respaldo sin costo | `LLM_MOCK=true` | — |

## Estimación

Precios usados (verificarlos en https://openai.com/api/pricing antes de la demo): 0.15 USD por millón de tokens de entrada y
0.60 USD por millón de tokens de salida.

| Escenario | Tokens aprox. | Costo aprox. |
|---|---|---|
| Instrucción de 3 herramientas (2 rondas) | 4 100 entrada + 350 salida | 0.0008 USD |
| Peor caso (5 pasos, historial largo) | 15 000 entrada + 1 500 salida | 0.003 USD |

| Uso | Instrucciones | Costo |
|---|---|---|
| Prueba de humo en desarrollo | 30 | ~0.03 USD |
| QA en celular (4 integrantes × ~60) | 240 | ~0.25 USD |
| Ensayos y demo | 100 | ~0.10 USD |
| **Total esperado** | ~370 | **≈ 0.4 USD** (≈ 1.2 USD en el peor caso) |

## Consumo real

Se toma del chip de consumo de cada celular y del panel de uso de platform.openai.com.

| Fecha | Quién | Solicitudes | USD | Nota |
|---|---|---|---|---|
| 2026-12-03 | Jesús (Xiaomi 25062PC34G, Android 16) | 12 | 0.0019 | Prueba de humo con gpt-4o-mini real: frase de ejemplo (plan de 3 acciones, confirmado), consulta del viernes, búsqueda de notas (2 veces), recordatorio a +2 min (la notificación llegó a tiempo), calendario apagado (el modelo recibió 4 herramientas y propuso un recordatorio; se canceló) e instrucción ambigua (pidió aclaración). Unos 0.0003 USD por instrucción. |

La prueba de humo no sustituye al QA formal de `docs/pruebas.md`, que se ejecuta sobre el SHA final después de commitear el plan.
