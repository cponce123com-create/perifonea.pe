# Notas de integración continua

## Seguimiento CI #23–25

CI #23 (46265020852): build, JVM tests y lint correctos; APK 15311399370 publicado. Android 15: 7 de 8 pruebas pasan; HomeNavigationTest no encuentra el nombre del negocio. Se añadió desplazamiento explícito, reset de scroll y tags semánticos.

CI #24 (46267964169): build correcto; `:app:compileDebugAndroidTestKotlin` falla en HomeNavigationTest.kt:4:38 por importación inexistente `androidx.compose.ui.semantics.getOrElse`. Se elimina la importación y se verifica el contenido del guion con `hasText` en el nodo etiquetado, manteniendo comprobaciones exactas de nombre y oferta y botón habilitado. Se agrega `:app:assembleDebugAndroidTest` a build para detectar problemas de compilación antes de iniciar el emulador. No se omiten pruebas. Nueva ejecución pendiente de verificación.

## Android CI — corrección de infraestructura

Ejecución 22, job 141352098884: `android-actions/setup-android@v3` termina con `Warning: Failed to find package 'tools'` y código 1. No se ejecutó Gradle. Referencia upstream: https://github.com/android-actions/setup-android/issues/537 . Se cambia ambos trabajos a v4 con `packages: platform-tools` y se conserva la versión de cmdline-tools que ya llegó a ejecutar sdkmanager en la ejecución fallida. Se conserva Java 17, Gradle 8.9 y SDK 35. Se separan compilación, pruebas y lint para diagnóstico. Ninguna validación se omite; el artefacto APK solo se publica si las etapas requeridas pasan. Pendiente resultado de nueva ejecución.

## CI #33: regresión de cambio de voces
CI 46289901891: build, unit tests y lint aprobados; 13/15 instrumentadas. Ald pasa, Claude y Daniela fallan en NeuralRuntimeTest.kt:41 (outputFrames >24000), no en descarga ni en umbral de pico. El XML y logcat muestran carga del motor con ruta espeak-ng-data distinta para cada voz, en el mismo PID. El test elimina cada modelo al terminar. El código de Sherpa 1.12.20 (sherpa-onnx/csrc/piper-phonemize-lexicon.cc, InitEspeak) usa std::call_once para inicializar eSpeak con la primera ruta; al borrar ese modelo, la ruta de pronunciación deja de existir. Esta es una causa altamente plausible, aún no confirmada por una ejecución corregida. La documentación de Sherpa identifica los datos eSpeak como comunes a los modelos Piper: https://k2-fsa.github.io/sherpa/onnx/tts/piper.html .
### Fix
Se copia una vez el directorio de pronunciación del modelo verificado a una ubicación estable shared-espeak-v1/espeak-ng-data bajo la raíz privada. Todas las nuevas instancias usan esa ruta. Se publica mediante rename de staging, bajo el Mutex existente. Eliminar un modelo conserva los datos compartidos. No se modifican hashes ni se descargan modelos adicionales; los modelos existentes siguen siendo utilizables. Se valida presencia de phondata/phonindex/phontab, se rechaza audio no finito o silencioso y se registra número de muestras y frecuencia (no el guion).
### Validación
Se conservan los 15 casos y los umbrales de duración y pico; se añade comprobación de persistencia de los datos comunes después de borrar cada modelo y mensajes diagnósticos con mediciones. CI de 0.21.2 pendiente; no se declara corregida la síntesis de Claude/Daniela hasta que pase. No se requiere borrar los proyectos ni reinstalar las voces descargadas en condiciones normales. Los datos compartidos permanecen incluso si se quitan todas las voces, hasta limpiar datos de la app. Pruebas físicas ARM64 pendientes.
