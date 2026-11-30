# Auditoría 0.21.3 — 30 de noviembre de 2026
## Alcance
Base 0.21.2, commit 59d0f3b6c6b52288e5f34a578122239bf9b28045. Referencias revisadas: QUALITY_95.md, AUDIT_0121.md, AUDIT_0181.md, OPEN_SOURCE.md, LATIN_VOICES.md. Código de este informe identificado por commit 7269bb335b32821a85ba9dd5270fcb108549650d. Revisión estática y registros remotos reales; no certificación, no nota 9.5. No se añadieron permisos Android (INTERNET preexistente para descarga explícita de voces); no telemetría. No se alteraron fuentes de audio del usuario.
## Evidencia ejecutada
El entorno local devolvió:
```text
openjdk version "21.0.12.1" 2026-08-18
ANDROID_HOME=
fatal: unable to access 'https://github.com/cponce123com-create/perifonea.pe.git/': Could not resolve host: github.com
```
No Gradle instalado ni SDK Android; no se ejecutó localmente el conjunto de P0. Se trabajó con API GitHub. La lista recursiva de Git del commit base no estaba truncada y no devolvió rutas que coincidieran con extensiones jks/keystore/p12/pem/key/hprof/aab/apk/aar, .env, local.properties, google-services.json o credentials.json. Es revisión por nombre del árbol actual, no git ls-files local ni escaneo de contenidos/historial.
### CI #34 (0.21.2, solo línea base)
https://github.com/cponce123com-create/perifonea.pe/actions/runs/46292106318
Extractos literales del job build 141437789730:
```text
2026-11-29T17:54:51.8502102Z BUILD SUCCESSFUL in 59s
2026-11-29T17:54:56.0936691Z BUILD SUCCESSFUL in 3s
2026-11-29T17:55:01.6204462Z BUILD SUCCESSFUL in 5s
2026-11-29T17:55:46.6076756Z BUILD SUCCESSFUL in 44s
2026-11-29T17:55:58.1811737Z BUILD SUCCESSFUL in 3s
```
Job instrumented 141438543213:
```text
2026-11-29T17:59:27.4704080Z > Task :app:connectedDebugAndroidTest
2026-11-29T17:59:27.4734115Z Starting 15 tests on emulator-5554 - 15
2026-11-29T18:00:27.8689227Z Finished 15 tests on emulator-5554 - 15
2026-11-29T18:00:28.8744578Z BUILD SUCCESSFUL in 2m 36s
```
Ambos jobs success. No extrapolar a 0.21.3.
### CI #38 (cambios intermedios)
https://github.com/cponce123com-create/perifonea.pe/actions/runs/46431082793/job/141890759046
Actionlint, setup SDK, fetch AAR y wrapper: pasos success en API. Extractos reales:
```text
2026-11-30T13:42:45.7746823Z gradle/wrapper/gradle-wrapper.jar: OK
2026-11-30T13:42:50.2416053Z gradle/wrapper/gradle-wrapper.jar: OK
2026-11-30T13:42:52.8821307Z Gradle 8.9
2026-11-30T13:43:30.0610130Z e: file:///home/runner/work/perifonea.pe/perifonea.pe/app/src/main/java/pe/perifonea/app/MainActivity.kt:40:135 Unresolved reference 'context'.
2026-11-30T13:43:30.3865719Z BUILD FAILED in 37s
```
Se añadió LocalContext.current en 811e5bd. CI #39 y #40 canceladas por commits posteriores, #41 en ejecución en la última consulta. No hay éxito completo de 0.21.3 confirmado al redactar.
## P0
Wrapper recuperado del tag Gradle v8.9.0 (scripts y JAR); properties apunta a 8.9 estable, no RC. Hash SHA-256 calculado sobre los bytes recuperados del JAR: 498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17, coincide con https://gradle.org/release-checksums/ y con log sha256sum de CI #38. Hash oficial distribución bin: d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab. El workflow usa ./gradlew, conserva fetch-voice-runtime antes de compilar y diagnostica /dev/kvm, extensiones CPU y permisos. KVM de nueva versión aún pendiente; CI #34 sí ejecutó API35. P0 sigue abierto.
## P1
- Actions fijadas a 40 caracteres y comentario del tag mayor real consultado; actionlint v1.7.7 instalado como herramienta de CI. No runtime de app adicional con conectividad. .gitignore ampliado.
- ZIP: staging privado, archivo comprimido acotado a 850 MB, directorio central, CRC, tamaño declarado/real, 50 MB por audio/1 MB metadatos/800 MB total, máximo 33 entradas, ratio 250 para entradas mayores de 64 KiB, nombres permitidos y ruta canónica, WaveSource valida RIFF. Exportación usa nivel 0 para evitar rechazar silencio de nuevos respaldos, genera temporal completo antes del destino; en URI file, move ATOMIC_MOVE y sync; en SAF genérico no se garantiza atomicidad. Restauración renombra staging al UUID nuevo; marca copia pendiente. Checkpoints en E/S y limpieza NonCancellable solo si una copia no se catalogó. Limpieza al inicio de staging/pendientes >24h con catálogo leído correctamente; no toca proyectos normales. El ratio puede rechazar ZIP antiguos muy comprimidos con silencio; no borra el original. Pruebas nuevas instrumentadas: traversal, tamaño entrada, ratio, duplicado, suma acumulada, WAV truncado y cancelación. Pendientes de ejecutar, además fallos SAF/disco y recuperación por muerte de proceso.
- Catálogo migra a AtomicFile con fallback de SharedPreferences antiguo, que permanece intacto. Guardado comprobado por lectura; UI actualiza tras éxito. Ajustes usan apply inmediato, commit de confirmación tras 800 ms si sigue vigente y guardado explícito; una muerte de proceso antes de flush puede perder última edición. Otros stores aún usan apply; revisión completa pendiente. I/O de catálogo todavía síncrona en UI.
- Audio: gate de admisión por tokens, sincronizado en proceso; estudio, toma y muestra adquieren y liberan, servicio Media3 rechaza comando de play si ocupado y observa estado. Añadidos dos tests JVM (exclusión y carrera). No valida por sí solo foco Android real, Bluetooth, llamadas, pads/fonoteca, proceso múltiple ni latencia; pendiente prueba instrumentada de interacción real. La app no elimina fuentes originales.
## P2 y bloqueo explícito de GPL
Commons Compress pasa a 1.28.0: avisos Apache oficiales de 1.26.0 y 1.24.0 ya estaban cubiertos por 1.27.1; 1.28.0 actualiza Commons Lang para CVE-2025-48924. Fuentes: https://commons.apache.org/proper/commons-compress/security.html y https://github.com/apache/commons-compress/blob/master/RELEASE-NOTES.txt. No se resolvió árbol Gradle ni SBOM/CVE transitorios; actualización pendiente de validar.
R8/shrinkResources y reglas JNI/Media3/Commons Compress configuradas; reglas amplias de keep iniciales, sin suppress masivo. Configuración firma release mediante variables de entorno y job manual restringido a main; secretos se decodifican solo si todos están presentes y se limpian al final; no se crearon secretos ni firma. Android debug usa automáticamente clave de depuración, no clave release.
La regla no GPL dentro del APK entra en conflicto con dependencia histórica: se inspeccionó APK 0.21.2 disponible localmente (lib/arm64-v8a/libsherpa-onnx-c-api.so y libsherpa-onnx-jni.so contienen cadena espeak-ng); fuente upstream v1.12.20 incluye espeak-ng/speak_lib.h y llama espeak_Initialize (https://github.com/k2-fsa/sherpa-onnx/blob/v1.12.20/sherpa-onnx/csrc/piper-phonemize-lexicon.cc). El script oficial verifica integridad, no licencia. No se añadió otro motor GPL; NO se afirma que eSpeak sea externo. Se bloquea preReleaseBuild y publicación del artefacto APK debug (el build interno histórico sigue necesitando AAR para tests, por tanto regla de no GPL en cualquier APK todavía no satisfecha). Release y firma no se ejecutarán hasta resolver runtime. No se cambió arquitectura de voces ni se retiró silenciosamente funcionalidad. LICENSE Apache-2.0 para código propio, NOTICE distingue terceros y SECURITY.md define reporte privado. Derechos de pesos, fuentes correspondientes y avisos transitivos pendientes. No se modifica descripción ni topics.
## Identidades Git (lectura remota, no hashes de pruebas ejecutadas)
| Archivo | SHA de blob Git |
|---|---|
| gradle/wrapper/gradle-wrapper.jar | 2c3521197d7c4586c843d1d3e9090525f1898cde |
| gradlew | d95bf6131dc41079a1665889f84d4cfec92a2bc1 |
| gradlew.bat | 640d68685c14950470c82031e02198e220b96e62 |
| gradle/wrapper/gradle-wrapper.properties | 09c5fdda7708a965ee8d49f97e9be2465ebbd687 |
| .github/workflows/android.yml | 9d06fe30ab7be33edef91e6b430bef7b429f32fc |
| app/src/main/java/pe/perifonea/app/ProjectArchive.kt | 84fc2053b07e343839882dee08dd677fe3777658 |
| app/src/main/java/pe/perifonea/app/ArchiveControls.kt | 2d8c46d6937b3d9c177b19bbdd1ee2c4ec7a633a |
| app/src/main/java/pe/perifonea/app/ProjectStore.kt | 922b85f8d91a50ffdaa8747adc956b2c38ee54e7 |
| app/src/main/java/pe/perifonea/app/AudioOwnership.kt | 884120dab7847f2647c083ad6dc5954bee4b946c |
| app/src/main/java/pe/perifonea/app/StudioSettings.kt | 36072ba857059f3cc48ea689e294a77c2a6aaa9d |
| app/src/main/java/pe/perifonea/app/StudioScreen.kt | 835db9ad1b30826e40568556faf6afb50273f36e |
| app/src/main/java/pe/perifonea/app/BroadcastService.kt | ce809a1973e599ced6cc02d0ac8e611bf9c037ca |
| app/build.gradle.kts | 3ce55a1388fcc7f32e4b75be7eaa837327b76e15 |
| app/src/androidTest/java/pe/perifonea/app/ArchiveAdversarialTest.kt | 8bfa05ce292643554f2abacb6a1638895b480156 |
| app/src/main/AndroidManifest.xml | a47e175bb5d30ee10211644894b7806fd4c29872 |
## Estado de aceptación
| Criterio | Estado |
|---|---|
| Wrapper 8.9 e integridad | Ejecutado en CI #38 |
| actionlint y SDK 35 | Ejecutado en CI #38 |
| P0 debug, lint, tests JVM completos de 0.21.3 | Pendiente; CI #38 falló, corrección publicada |
| Instrumented API35 y reportes nuevos | Pendiente |
| ZIP adversarial, cancelación, recuperación | Pendiente |
| Audio focus real | Pendiente |
| R8 y APK release | Bloqueado por política GPL |
| Firma y SBOM | Pendiente / bloqueado por release |
## Próximos P0/P1
1. Obtener CI verde del último commit y adjuntar logs reales, sin saltar tests. Corregir fallos observados.
2. Resolver runtime libre de GPL sin perder voz latina: evaluar motor externo separado o sustitución compatible, y probar contratos de voz. No distribuir APK hasta resolver política.
3. Probar ZIP antiguo, silencio, corrupción/CRC, espacio insuficiente, muerte de proceso y SAF no atómico; validar integridad de catálogo y fuentes antes/después.
4. Validar foco físico, rotación, segundo plano, llamada y Bluetooth; completar revisión de stores y dependencias transitivas, QA R8 y firma.
5. Metadatos propuestos (sin aplicar): "Estudio Android offline de producción publicitaria y edición multipista en Kotlin/Compose". Topics android, kotlin, jetpack-compose, audio-editor, tts, offline-first.

## Seguimiento CI #41–42: descarga de actionlint
CI #41 (46431952373), job build 141893906584, falló exclusivamente en Validate workflow with actionlint; no ejecutó compilación ni instrumentación. Extracto literal:
```text
2026-11-30T13:48:41.4003322Z go: github.com/rhysd/actionlint/cmd/actionlint@v1.7.7: github.com/rhysd/actionlint@v1.7.7: verifying module: github.com/rhysd/actionlint@v1.7.7: reading https://sum.golang.org/tile/8/0/x132/895: stream error: stream ID 7; INTERNAL_ERROR; received from peer
```
CI #42 superó el paso actionlint y estaba compilando en la última consulta. Para reducir esta dependencia de red, se sustituye go install por el binario oficial 1.7.12 para Linux amd64, con SHA-256 fijo 8aca8db96f1b94770f1b0d72b6dddcb1ebb8123cb3712530b08cc387b349a3d8 publicado en https://github.com/rhysd/actionlint/releases/tag/v1.7.12 y en la API de releases. Descarga HTTPS con reintentos; no se deshabilita la comprobación de integridad ni el linter. No cambia ninguna prueba Android ni la política release. Ejecución del binario nuevo y CI completo pendientes.

## Seguimiento CI #43 — Media3 WrongConstant
CI 46432790138, job 141896766861: actionlint nuevo, Wrapper, assembleDebug, assembleDebugAndroidTest y tests JVM/unit Android aprobados. Extractos reales:
```text
2026-11-30T13:54:17.1697374Z BUILD SUCCESSFUL in 1m 27s
2026-11-30T13:54:22.9897846Z BUILD SUCCESSFUL in 5s
2026-11-30T13:54:30.4424781Z BUILD SUCCESSFUL in 7s
2026-11-30T13:55:27.1095598Z > Task :app:lintDebug FAILED
2026-11-30T13:55:27.1210195Z                   if(playerCommand==Player.COMMAND_PLAY_PAUSE && !player.playWhenReady && !AudioOwnership.gate.available(lease))return SessionResult.RESULT_ERROR_INVALID_STATE
2026-11-30T13:55:27.1579321Z BUILD FAILED in 56s
```
Lint WrongConstant en BroadcastService.kt:41 exige SessionError.ERROR_INVALID_STATE. Se sustituye la constante y se añade el import sin cambiar el gate ni suprimir lint. Instrumented omitido por fallo del job build; nueva ejecución pendiente. Release sigue bloqueado por política runtime.

## Cierre de CI #44
Run 46433831540, build 141900373627 y instrumented 141901953481 concluyeron success; 22 tests ejecutados. Ver registro UTC y estado actual en docs/AUDIT_0214.md. Release omitido por diseño; no confundir éxito de debug con autorización de distribución.
