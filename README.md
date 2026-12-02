# Perifonea.pe

Estudio Android para producir y reproducir spots de perifoneo. Permite escribir guiones, grabar o sintetizar una locución, mezclar voces, música y efectos, exportar WAV o M4A y reproducir una cola de anuncios en segundo plano.

## Compilar

Usa JDK 17, Android SDK 36 y Build Tools 35.0.0. Configura `ANDROID_HOME` o `sdk.dir` en `local.properties`. La primera compilación requiere internet para descargar las dependencias.

```sh
bash scripts/fetch-voice-runtime.sh
./gradlew :app:assembleDebug
```

El APK de desarrollo queda en `app/build/outputs/apk/debug/app-debug.apk`. Requiere Android 8.0 (API 26) o posterior.

## Probar

```sh
./gradlew :core:model:test :core:audio:test :feature:spot:test :app:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

El segundo comando requiere un emulador o dispositivo conectado. CI ejecuta las pruebas instrumentadas en API 36.

## Módulos

| Módulo | Responsabilidad |
|---|---|
| `:app` | Interfaz Compose, almacenamiento, integración multimedia y servicios Android |
| `:core:model` | Proyectos, pistas y clips |
| `:core:audio` | Procesamiento, mezcla y escritura de audio |
| `:feature:spot` | Plantillas de guion y preparación del texto |

## Estado

Versión de desarrollo 0.21.5. La compilación de distribución está bloqueada por la política del runtime.

[Historial](CHANGELOG.md) · [Documentación y auditorías](docs/README.md)
