# AUDIT 0.21.4 — 2026-11-30
## Base verificada
Commit df83c226bdd165b9deeaffbb6ff1063b1fe5e0b2, versión 0.21.3/29. CI #44 https://github.com/cponce123com-create/perifonea.pe/actions/runs/46433831540: build 141900373627 success, instrumented 141901953481 success, release 141906217790 skipped. Se consultó la API GitHub y los logs, no gh local. Artefactos disponibles: https://github.com/cponce123com-create/perifonea.pe/actions/runs/46433831540/artifacts/15385592442 (android-test-and-lint-reports) y https://github.com/cponce123com-create/perifonea.pe/actions/runs/46433831540/artifacts/15387675325 (instrumented-test-results).
### Registro literal del build UTC
```text
2026-11-30T13:58:21.7911488Z /tmp/tmp.51Syd79Mol/actionlint_1.7.12_linux_amd64.tar.gz: OK
2026-11-30T13:58:29.8105620Z gradle/wrapper/gradle-wrapper.jar: OK
2026-11-30T13:58:35.9276225Z Gradle 8.9
2026-11-30T13:58:35.9997023Z ##[group]Run ./gradlew :app:assembleDebug --stacktrace
2026-11-30T13:59:27.8018879Z BUILD SUCCESSFUL in 51s
2026-11-30T13:59:28.1847302Z ##[group]Run ./gradlew :app:assembleDebugAndroidTest --stacktrace
2026-11-30T13:59:32.3690362Z BUILD SUCCESSFUL in 4s
2026-11-30T13:59:32.3858912Z ##[group]Run ./gradlew :core:model:test :core:audio:test :feature:spot:test :app:testDebugUnitTest --stacktrace
2026-11-30T13:59:38.7657855Z BUILD SUCCESSFUL in 6s
2026-11-30T13:59:38.7789087Z ##[group]Run ./gradlew :app:lintDebug --stacktrace
2026-11-30T14:00:25.6800252Z BUILD SUCCESSFUL in 46s
```
Todos los pasos del build reportan success, incluyendo fetch del runtime, SDK, wrapper, pruebas y upload. Comandos separados equivalentes al conjunto de tareas solicitado, no se ejecutó el comando combinado literal.
### Registro literal instrumentado UTC
```text
2026-11-30T14:01:02.5486326Z gradle/wrapper/gradle-wrapper.jar: OK
2026-11-30T14:02:36.8339097Z [command]/usr/bin/sh -c ./gradlew :app:connectedDebugAndroidTest --stacktrace || { adb logcat -d > android-emulator-logcat.txt; exit 1; }
2026-11-30T14:05:00.2531073Z > Task :app:connectedDebugAndroidTest
2026-11-30T14:05:00.2579108Z Starting 22 tests on emulator-5554 - 15
2026-11-30T14:06:36.7509798Z Finished 22 tests on emulator-5554 - 15
2026-11-30T14:06:38.2532833Z BUILD SUCCESSFUL in 4m 1s
```
KVM, emulador, ejecución y upload success. No extrapolar a 0.21.4. No se descargaron ni inspeccionaron XML individuales en esta revisión.
## Entorno local
```text
JAVA_HOME=
ANDROID_HOME=
ANDROID_SDK_ROOT=
openjdk version "21.0.12.1" 2026-08-18
fatal: unable to access 'https://github.com/cponce123com-create/perifonea.pe.git/': Could not resolve host: github.com
```
command -v gh y gradle no devolvieron ruta. No SDK ni compilación local. La revisión por nombre de archivos usa árbol Git remoto, no git ls-files local. Árbol base: 175 entradas, no truncado, 0 coincidencias con regex solicitada. Árbol de código d65e3dd22030215f542094ccea8c9cd82440f54e: 178 entradas, truncado=false, 0 coincidencias. No equivale a escaneo de secretos dentro de archivos ni historial.
## Cambios
- c1c8648: curl HTTPS y redirecciones HTTPS; mismo hash AAR 1.12.20.
- 7a2c040 y 7055e68: pruebas nuevas de migración aislada desde SharedPreferences (sin alterar el catálogo real), CRC central modificado con metadatos válidos y WAV legado de silencio comprimido; no se ejecutaron localmente. Se conserva ratio 250.
- 690a840: tarea runtimeInventory y artefacto JSON CI. Inventario de configuración debugRuntimeClasspath, dependencias transitivas y SHA256 de archivos resueltos y AAR local. No es CycloneDX/SPDX validado ni cubre el interior nativo completo; no declara ausencia de CVE. Ejecución pendiente. Sin cambios de versiones de dependencias ni permisos.
- d65e3dd: versión 0.21.4/30 y documentación de opciones de runtime, derechos, QA física, estado README. No se modifica gate ni motor ni catálogo de modelos. No se cambia licencia global ni configuración remota del repo.
## Decisión runtime
A: Sherpa 2.0.2 sin eSpeak en fuente upstream, frontend léxico o fonemas externos, candidato técnico. No hay síntesis latina, revisión de tokens ni escaneo binario ejecutados. B: motor Android TTS separado existente, no comprobado en dispositivo. C: GPL combinado requiere decisión explícita. Ninguna ruta aprobada. Solicitar al propietario aprobación A (prototipo) o B (instalación externa) o C con obligaciones. Gate actual permanece inalterado. No APK de distribución. Véase RUNTIME_LICENSE_OPTIONS.md y LATIN_VOICES.md.
## Estado de aceptación
| Acción | Estado y evidencia |
|---|---|
| P0 base debug/lint/JVM | EJECUTADO, #44 |
| Instrumentación base API35 | EJECUTADO, 22 tests, #44 |
| Corrección HTTPS | PUBLICADA; ejecución nuevo commit PENDIENTE |
| Escaneo nombres sensibles | EJECUTADO árbol Git remoto; contenido/historial PENDIENTE |
| Evaluación runtime A/B/C | EJECUTADA a nivel de fuentes; binarios y pruebas PENDIENTES |
| Ruta aprobada, gate automático, strings/readelf cero, síntesis nueva | BLOQUEADO por decisión y evidencia |
| Catálogo I/O Dispatchers.IO y restantes stores | PENDIENTE; solo test de migración existente agregado |
| CRC y ZIP legado, migración | Tests agregados; PENDIENTE ejecución |
| SAF no atómico, disco lleno simulado, am kill | PENDIENTE implementación y ejecución |
| QA física | Checklist creado; PENDIENTE todos los dispositivos |
| SBOM/inventario runtime | Tarea agregada; PENDIENTE ejecución, normalización y CVE transitivos |
| Release, R8, firma | BLOQUEADO por política GPL |
| CI último commit 0.21.4 | PENDIENTE al redactar; no se infiere verde |
## Riesgos y siguientes pasos
Sin frontend latino verificado, A puede degradar nombres y acento; B añade instalación y puede cambiar de motor silenciosamente. Los datos/licencias de modelos no prueban permisos de los pesos históricos. El catálogo aún lee/escribe síncronamente en MainActivity; migrar con cuidado para que cancelación tras commit no borre una copia restaurada catalogada. Audit de stores, SAF, espacio, muerte de proceso, CVE transitivos y ABI físicos pendientes. Las versiones Compose/Media3/coroutines/Kotlin/AGP se conservan hasta evaluar compatibilidad y probar cada bump; no realizar actualizaciones masivas. No se declara calidad 9.5 ni certificación acústica. No se tocaron archivos de audio de usuarios, no se añadió @Suppress ni se retiró prueba.
## Propuestas (NO ejecutadas)
Descripción: Estudio Android offline de producción publicitaria y edición multipista en Kotlin/Compose.
Topics: android, kotlin, jetpack-compose, audio-editor, tts, offline-first.
Con gh autenticado y autorización, consultar protección existente primero, no sobrescribirla a ciegas:
```sh
gh api repos/cponce123com-create/perifonea.pe/branches/main/protection
gh api repos/cponce123com-create/perifonea.pe/branches/main/protection/required_signatures
gh api --method PATCH repos/cponce123com-create/perifonea.pe -f description='Estudio Android offline de producción publicitaria y edición multipista en Kotlin/Compose'
gh api --method PUT repos/cponce123com-create/perifonea.pe/topics --input - <<'JSON'
{"names":["android","kotlin","jetpack-compose","audio-editor","tts","offline-first"]}
JSON
gh api --method POST repos/cponce123com-create/perifonea.pe/branches/main/protection/required_signatures
```
Para protección de rama, tras confirmar contextos reales y equipo con permisos, propuesta de payload inicial (no aplicar sobre reglas existentes sin fusionarlas):
```sh
gh api --method PUT repos/cponce123com-create/perifonea.pe/branches/main/protection --input - <<'JSON'
{"required_status_checks":{"strict":true,"contexts":["build","instrumented"]},"enforce_admins":true,"required_pull_request_reviews":{"required_approving_review_count":1},"restrictions":null,"allow_force_pushes":false,"allow_deletions":false}
JSON
```
Verificar nombres de checks, disponibilidad del plan y capacidad de aprobación por otro colaborador para evitar bloqueo del propietario. Configurar firma local (GPG/SSH) y probar commits verificados antes de exigirla. No se ejecutaron comandos de mutación.
## Hashes de blobs Git (lectura remota, no certificación ejecutada)
Código identificado por d65e3dd22030215f542094ccea8c9cd82440f54e; este informe no se incluye a sí mismo para evitar autorreferencia.
| Archivo | SHA Git blob |
|---|---|
| scripts/fetch-voice-runtime.sh | 12bb05e933dcb7519610a98a6c2ddb72805b84aa |
| app/build.gradle.kts | 232b2562162e96ad2f1d89250864f1f52d7b57b1 |
| .github/workflows/android.yml | 671908502330300f20c8d29de923e2afe229a6dd |
| app/src/androidTest/java/pe/perifonea/app/ArchiveAdversarialTest.kt | 568dcd335028b04b4019207f5a85278c6a344975 |
| app/src/androidTest/java/pe/perifonea/app/ProjectCatalogMigrationTest.kt | e66d0fb6a14d9e8d00c1dc98f2366959456759cf |
| app/src/main/java/pe/perifonea/app/ProjectStore.kt | 922b85f8d91a50ffdaa8747adc956b2c38ee54e7 |
| docs/RUNTIME_LICENSE_OPTIONS.md | 9db8963c00a3f15ea6d91e402e65b3f08c47d243 |
| docs/PHYSICAL_QA_CHECKLIST.md | 84ca93c410c769ae5a7a7df7c29a1944775fe308 |
| NOTICE | 530be476fa83c9f60fabb0e613cdd933f23376aa |
| README.md | e48af716f61b789679c013b30dbad4aeca858780 |

Nota: el encabezado de README se corrige en un commit documental posterior; su hash de la tabla corresponde al snapshot d65e3dd, no al encabezado actualizado. No altera código ni tests.
