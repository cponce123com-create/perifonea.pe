# Auditoría 0.21.5/31 — ruta A autorizada (30-11-2026)
## Evidencia
Base completa #44, 22 instrumentadas, ver AUDIT_0214.md. CI #51 (0.21.4) build 141970575634 success; instrumented fue cancelado por nuevos commits, no inferir resultados. Extractos reales:
```text
2026-11-30T15:45:15.2260763Z BUILD SUCCESSFUL in 1m 7s
2026-11-30T15:45:19.8098429Z BUILD SUCCESSFUL in 4s
2026-11-30T15:45:27.8428313Z BUILD SUCCESSFUL in 7s
2026-11-30T15:46:13.7730341Z BUILD SUCCESSFUL in 45s
2026-11-30T15:46:15.2376049Z Runtime inventory: /home/runner/work/perifonea.pe/perifonea.pe/app/build/reports/supply-chain/debug-runtime-inventory.json
2026-11-30T15:46:15.2425696Z BUILD SUCCESSFUL in 1s
```
Artefacto 15396615085, descargado y leído con Python zipfile. CRC zip testzip=None (sin error). JSON SHA256 72f2eea9d7ed6529c99307b162f9a3869b3cfe6a5e74aff5609fe2e8ec739868, 109 componentes (incluye proyectos/plataformas), 631 relaciones, 78 artefactos. AAR local SHA coincide e3905b1258b577d8d374db798618602ceaaff5805cbf9b356ab25267cd98144d. https://github.com/cponce123com-create/perifonea.pe/actions/runs/46453627099/artifacts/15396615085
Entorno local: command -v kotlinc devolvió /root/.sdkman/candidates/kotlin/current/bin/kotlinc; gradle/gh no devolvieron ruta, SDK vacío, Java 21.0.12.1. No compilación local Android ni escaneo real AAR candidato. 
## Implementación
- a27ed5c: backend separado de Sherpa 2.0.2, hash oficial 6420cfb86c2ef8462dadd77b2202b7430487bdfb2bc715e9ce2864871209a80e. API GenerationConfig.phonemeCodepoints; código upstream v2.0.2 OfflineTtsVitsImpl pasa codepoints a PiperPhonemesToIdsVits. Frontend propio, sin diccionario externo. Rechaza caracteres/tokens no admitidos, reglas aproximadas; no equivalencia acústica. No borra modelos históricos, usa root distinto; únicamente extrae .onnx y tokens para candidato. Conserva runtime legacy por defecto y test de sus datos compartidos.
- 8ae947d: job route-a independiente; scanner Python examina cada .so en AAR/APK con strings -a y readelf -d -Ws; registra SHA de biblioteca y líneas coincidentes. Control negativo viejo y candidato exigido limpio. Si escaneo falla, se intenta instrumentación de todos modos y el job permanece fallido. No es detector exhaustivo de licencias.
- bc66ef2: catálogo carga/guarda en Dispatchers.IO; durante cancelación de restore se consulta el catálogo durable antes de borrar copia, si lectura falla se conserva. Riesgo residual: rotación simultánea con guardado y consistencia del snapshot de UI necesita prueba. 
- ef7a040: AtomicTextStore con fallback y lectura de confirmación en clientes, cola de perifoneo, bancos pads y diccionario. Test de migración nuevo. No se migran preferencias escalares, fonoteca multi-clave ni StudioSettings aún; parte de I/O sigue en main. Candidato con applicationIdSuffix .routea para aislar datos; versión 0.21.5/31. Scanner verifica también que modo require-clean rechaza el AAR histórico.
## Revisión parcial CVE sobre inventario real #51
| Artefacto | Resolución | Evaluación |
|---|---|---|
| commons-lang3 | 3.18.0 | Fuera de rango CVE-2025-48924 (<3.18.0) según Apache/NVD |
| commons-io | 2.20.0 | Fuera de rango CVE-2024-47554 (<2.14.0) según Apache |
| commons-compress | 1.28.0 | Corrige dependencia Lang; revisión de avisos Apache históricos, no certificación |
| guava | 33.3.1-android | GHSA-xxph-c9ww-hj94 / CVE-2026-102554: deserialización Java nativa puede causar DoS; upstream indica fix >=33.7.2-android. Alcanzabilidad en app pendiente; priorizar bump aislado y CI completo |
| Media3 | 1.5.1 | Evaluar actualización y compatibilidad; no se afirma ausencia de CVE |
Fuentes https://commons.apache.org/proper/commons-lang/security.html ; https://commons.apache.org/proper/commons-io/security.html ; https://commons.apache.org/proper/commons-compress/security.html ; https://github.com/google/guava/security/advisories/GHSA-xxph-c9ww-hj94 ; https://developer.android.com/jetpack/androidx/releases/media3 . Revisión manual focalizada, no escaneo integral de 109 componentes ni NDK/ONNX. No bump de dependencias hasta validar lote actual para no confundir regresiones.
## Estado
| Criterio | Resultado |
|---|---|
| Inventario 0.21.4 | EJECUTADO #51, JSON inspeccionado |
| Ruta A | AUTORIZADA, código experimental publicado |
| Nuevo runtime y escaneo cero | PENDIENTE CI, no evidencia aún |
| Rechazo binario viejo | PENDIENTE CI; gate fijo intacto |
| Voces reales y pronunciación | PENDIENTE CI y escucha física, incluyendo modo avión |
| Migración y restauración | cambios publicados, tests PENDIENTES |
| SAF/disco lleno/am kill | PENDIENTE |
| CVE integral, bump Guava y otros | PENDIENTE |
| Release APK, R8, firma | BLOQUEADO |
| QA física | PENDIENTE |
No se añadieron permisos, telemetría, suppress ni exclusiones de tests. Release sigue bloqueado; no se modifica licencia global ni config remota. No se modifican fuentes de audio del usuario. La aprobación de ruta A no equivale a autorizar release.
## Hashes Git de código snapshot ef7a040c46629ad260bc15b4e453776fc723d2bf
| Archivo | Blob Git SHA |
|---|---|
| README.md | 12d84562131c6b9ed6311e176ffb8614e11510a3 |
| docs/RUNTIME_LICENSE_OPTIONS.md | 9db8963c00a3f15ea6d91e402e65b3f08c47d243 |
| docs/NEURAL_VOICES_020.md | 166a5951a07b3ce71b17724e40ac2ce837f73aa8 |
| docs/LATIN_VOICES.md | 6243dbda67071ea5bea42d5ddfeeb4ed1aa08866 |
| NOTICE | 530be476fa83c9f60fabb0e613cdd933f23376aa |
| SECURITY.md | e8ef63a29d6114102878a4fda45fe79aab7fe997 |
| app/build.gradle.kts | f9fd76713dc3ea73892fb2b24cffd4f4b37f82ce |
| .github/workflows/android.yml | a65c94a78a2d9a1bf16f9058dd32c50ddaf28b6f |
| scripts/fetch-voice-runtime.sh | dae0bd5c0ad4a16c69423c0b7ef7821ae730e941 |
| scripts/scan-native-runtime.py | 7e2be40c2242451feca6d59c061a9374e7e2f1cf |
| app/src/main/java/pe/perifonea/app/LatinPhonemes.kt | 16b18cf11e2c835aea8c5fc5463582a4e16b44b9 |
| app/src/main/java/pe/perifonea/app/NeuralVoices.kt | 6a146e14973c65a6559c535b593a56d8f0dde37a |
| app/src/routeARuntime/java/pe/perifonea/app/NeuralBackend.kt | 600c5897e26bdd4081b1f49facd770e752be49e6 |
| app/src/main/java/pe/perifonea/app/AtomicTextStore.kt | aed84cfd7c3a83dabf9c65318aabbe75cbcd9c85 |
Los documentos que se actualizan en este commit tienen hashes del snapshot anterior. 

## Seguimiento CI #56 y control negativo local
Run 46455910364, build 141978938751: compilación, APK de pruebas y tests unitarios success. Extractos UTC reales:
```text
2026-11-30T15:57:48.1542433Z BUILD SUCCESSFUL in 1m 22s
2026-11-30T15:57:54.6343571Z BUILD SUCCESSFUL in 6s
2026-11-30T15:58:01.8911118Z BUILD SUCCESSFUL in 7s
2026-11-30T15:59:01.8091205Z > Task :app:lintDebug FAILED
2026-11-30T15:59:01.8093222Z Lint found 1 errors, 13 warnings. First failure:
```
MainActivity.kt:43 ProduceStateDoesNotAssignValue. Commit 116948d usa remember + LaunchedEffect con I/O en Dispatchers.IO, sin suprimir lint. Instrumented y route-a omitidos por fallo de build; no hay resultado candidato. 
Control local sobre APK 0.21.2 (no AAR ni candidato), ejecutado con Python zipfile y strings -a/readelf -d -Ws, patrón espeak|piper[-_]phonemize:
```text
ARCHIVE /mnt/data/Perifonea_v0.21.2.apk native libraries: 20
TOTAL matching lines: 432
SCAN_EXIT=1
43328df4dc875beede56479fc6cb8c6ca38a2ed393dd0a7556139f3dcc769331  /mnt/data/Perifonea_v0.21.2.apk
5a828c031e302b77c28d9b3dbf7bfbe9f3c6f402129ff5bae8c78eefcffa8dc5  /mnt/data/perifonea-legacy-native-scan.txt
```
432 líneas coincidentes (pueden duplicarse entre herramientas y ABI), no 432 vulnerabilidades. El archivo de salida completo se entrega aparte. No se pudo descargar AAR candidato localmente (curl: (6) Could not resolve host: github.com). El gate permanece intacto.
Añadidos dos casos instrumentados: IOException ENOSPC inyectada en checkpoint de copia (no llena disco real ni simula controlador físico), y recuperación de carpetas antiguas con ContextWrapper aislado (no es adb am kill real). Pendiente ejecutar ambos. SAF no atómico y muerte real de proceso todavía pendientes.

## CI #58 — síntesis funcional y política binaria
Run 46457888875, build 141985836558 success, instrumented 141988175465 success, route-a 141988175619 failure únicamente en Native runtime negative control and candidate scan. El emulador del candidato success. Release skipped.
```text
2026-11-30T16:08:50.8835888Z BUILD SUCCESSFUL in 57s
2026-11-30T16:13:10.5718050Z Starting 28 tests on emulator-5554 - 15
2026-11-30T16:14:26.3657623Z Finished 28 tests on emulator-5554 - 15
2026-11-30T16:14:27.3643140Z BUILD SUCCESSFUL in 3m 7s
2026-11-30T16:11:32.8609310Z TOTAL matching lines: 432
2026-11-30T16:11:35.8944366Z TOTAL matching lines: 565
2026-11-30T16:11:37.2121919Z TOTAL matching lines: 565
2026-11-30T16:13:32.2725346Z Starting 28 tests on emulator-5554 - 15
2026-11-30T16:15:15.9713735Z Finished 28 tests on emulator-5554 - 15
2026-11-30T16:15:16.5848012Z BUILD SUCCESSFUL in 2m 12s
```
Artefacto route-a-evidence 15398940178: descargado, ZIP CRC sin errores. XML: tests=28 failures=0 errors=0 skipped=0. Logcat de las tres pruebas:
```text
11-30 16:14:23.622  3480  3663 I PerifoneaTTS: Modelo ALD: 47850 muestras a 22050 Hz
11-30 16:14:42.504  3480  3663 I PerifoneaTTS: Modelo CLAUDE: 50688 muestras a 22050 Hz
11-30 16:15:13.224  3480  3663 I PerifoneaTTS: Modelo DANIELA: 35840 muestras a 22050 Hz
```
No acredita pronunciación natural ni ausencia de conexión en modo avión. Los nuevos casos ENOSPC simulado, CRC y recuperación pasaron en el candidato; muerte real y SAF pendientes. 
El patrón anterior espeak coincide con eSpeaker, incluidos símbolos normales de diarización. Relectura local de los reportes originales (no nuevo escaneo de binarios):
| Archivo | Brutas | Colisiones Speaker | Restantes |
|---|---:|---:|---:|
| legacy-aar |432|292|140|
| candidate-aar |565|496|69|
| candidate-apk |565|496|69|
Las 69 restantes del candidato comprenden 48 mensajes de obsolescencia, 16 nombres de metadatos has_espeak/use_espeak y 5 fragmentos wespeakeH3 sin clasificar. No se observaron referencias ELF relevantes en las líneas del reporte tras separar colisiones. No es prueba exhaustiva de ausencia de GPL. En upstream v2.0.2 offline-tts-kokoro-model.cc, has_espeak se lee como metadato legado no utilizado; mensajes de obsolescencia en offline-tts-vits-model-config.cc y otros config. No se ha revisado todo el enlace nativo ni build reproducible desde fuentes.
5e7bd98: escáner conserva recuento bruto, corrige colisiones Speaker y clasifica resultados; mantiene cualquier referencia restante como bloqueante, incluso mensajes y fragmentos. Tres grupos de aserciones del clasificador se reprodujeron localmente contra casos sintéticos y los reportes; tests del script en CI pendientes. Se distingue error de herramienta (exit 2) de indicadores (exit 1). No se eliminó el gate fijo ni se publicará APK. El CI seguirá fallando la condición estricta si persisten estas cadenas. La condición de cero ocurrencias reales no se satisface con el binario oficial. Siguiente: investigar compilación desde fuente y retirar únicamente rutas de compatibilidad obsoletas comprobadas, sin alterar símbolos para ocultar dependencia, o solicitar decisión explícita sobre criterio semántico de licencia con evidencia adicional; no aplicar unilateralmente excepciones. 

## CI #60 — control de licencia sigue bloqueando (30-11-2026)
Run 46464318348: build 142008903325 success, instrumented 142010801198 success, route-a 142010801373 failure únicamente en Native runtime negative control and candidate scan. Release skipped. Extractos reales UTC:
```text
2026-11-30T16:41:34.7308005Z BUILD SUCCESSFUL in 44s
2026-11-30T16:44:21.1753777Z Ran 3 tests in 0.000s
2026-11-30T16:44:22.5620588Z TOTAL matching lines: 140
2026-11-30T16:44:25.6065421Z CATEGORY deprecation-message 48
2026-11-30T16:44:25.6065696Z CATEGORY legacy-metadata-name 16
2026-11-30T16:44:25.6066016Z CATEGORY speaker-name-collision 496
2026-11-30T16:44:25.6066549Z TOTAL matching lines: 69
2026-11-30T16:44:26.8673451Z TOTAL matching lines: 69
2026-11-30T16:46:10.5676376Z Starting 28 tests on emulator-5554 - 15
2026-11-30T16:47:54.3681233Z Finished 28 tests on emulator-5554 - 15
2026-11-30T16:47:55.5715038Z BUILD SUCCESSFUL in 3m 57s
2026-11-30T16:46:10.6957681Z Starting 28 tests on emulator-5554 - 15
2026-11-30T16:47:42.0917434Z Finished 28 tests on emulator-5554 - 15
2026-11-30T16:47:42.6035279Z BUILD SUCCESSFUL in 1m 53s
```
El control negativo legacy sigue rechazado; tanto AAR como APK Sherpa 2.0.2 tienen 69 líneas relevantes. No se modifican ni eliminan cadenas de un binario para pasar el control. No se hizo aún rebuild upstream desde fuentes. La auditoría de fuentes de v2.0.2 confirma que scripts Android admiten SHERPA_ONNX_ENABLE_C_API=OFF, SHERPA_ONNX_ENABLE_SPEAKER_DIARIZATION=OFF, SHERPA_ONNX_ENABLE_JNI=ON y SHERPA_ONNX_ENABLE_TTS=ON; no garantiza eliminar metadatos antiguos o mensajes de obsolescencia. Por eso se implementa una alternativa experimental dentro del objetivo A: inferencia VITS directa con ONNX Runtime Android 1.28.0 (Maven Central, MIT upstream), sin empaquetar Sherpa, conservando modelos, fonemizador original y pipeline WAV. No se sustituye el backend estable ni se adopta definitivamente esta variante. No se cambia el criterio de licencias.
Commit d8551f3: propiedad -ProuteADirect=true, package pe.perifonea.app.routeadirect, almacenamiento aislado; NeuralAudio desacopla PCM del runtime; mapeo de tokens Piper con límites, entradas VITS conocidas y comprobación de frecuencia desde metadata. Prueba de carga comprueba que clase Sherpa no exista en candidato directo; todas las pruebas de síntesis existentes se mantienen. No se descarta texto desconocido, fragmentos >300 fonemas fallan expresamente; chunking, naturalidad y latencia pendientes. Dependencia fijada por versión para prototipo, no por SHA confiable aún: el inventario de Gradle registrará su SHA, que deberá contrastarse con fuente independiente antes de adoptarla. No se añade conectividad durante inferencia. Fuente API: https://onnxruntime.ai/docs/get-started/with-java.html ; https://central.sonatype.com/artifact/com.microsoft.onnxruntime/onnxruntime-android/1.28.0 ; https://github.com/k2-fsa/sherpa-onnx/blob/v2.0.2/sherpa-onnx/csrc/offline-tts-vits-model.cc .
Nuevo job route-a-direct: compila, lint, tests unitarios, inventario, control negativo histórico, inspección de ausencia de Sherpa nativo, escaneo estricto APK y suite instrumentada; informes únicamente, sin APK distribuible. Se conserva job route-a anterior y el gate fijo. El workflow general puede seguir rojo por candidato anterior. No hay resultado del nuevo candidato aún. No se cambió versión 0.21.5 (variante experimental aislada). No se modifica ninguna fuente de usuario.
