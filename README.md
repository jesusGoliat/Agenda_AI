# Agenda IA — Asistente de agenda con un agente de IA

Proyecto de Desarrollo de aplicaciones móviles nativas (ESCOM-IPN, grupo 7CV4).

> **En construcción.** Este commit trae la base del proyecto: Gradle con versiones fijadas, tema, navegación,
> el contrato `Tool` de las herramientas del agente y ajustes en DataStore. Cada módulo llega en su propio PR.
> El README completo se publica al final, junto con la documentación.

```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
cp .env.example .env          # sin clave = modo simulado, sin costo
./gradlew assembleDebug
```
