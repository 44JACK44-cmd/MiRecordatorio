# MiRecordatorio

Aplicación Android accesible de recordatorios para adultos mayores:
alarma exacta con pantalla bloqueada, música en bucle, voz en español
(TextToSpeech + crear por voz), recurrencia, calendario, llamada rápida
familiar, recomendaciones oficiales (MINSA/INS) con respaldo offline,
asistente local con ejercicios y XP, y fondos personalizables.

**Integrantes:** Jack Amilcar Aymara Enciso · Johjan Castro Curi
**Universidad:** Universidad Nacional Micaela Bastidas de Apurímac (UNAMBA)

## Tecnologías
- Kotlin + Jetpack Compose (Material 3)
- Room (SQLite) + SharedPreferences
- AlarmManager exacto, BootReceiver, servicio foreground
- TextToSpeech / SpeechRecognizer (es-PE)
- Coil, Jsoup · Gradle · JDK 17 · compileSdk 35 · minSdk 26

## Código fuente (este repositorio)
- `android-app/` — proyecto Android completo y reproducible
  (`./gradlew assembleDebug`)
- `docs/` — informe Riqchary, prototipo HTML v4 y recursos de la presentación

## Instalación
Abrir `android-app/` en Android Studio, compilar y generar el APK, o usar
el APK del entregable (`MiRecordatorio-debug.apk`).

> Nota: la validación con adultos mayores no se realizó por falta de
> tiempo disponible; no se recolectaron datos reales de participantes.
