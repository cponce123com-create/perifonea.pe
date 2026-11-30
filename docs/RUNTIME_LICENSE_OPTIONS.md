# Decisión pendiente: runtime TTS sin GPL dentro de Perifonea
Fecha 2026-11-30. Gate actual intacto. Propietario autorizó evaluación e implementación de A el 30-11-2026, manteniendo el gate hasta evidencia suficiente.

## A — Runtime interno Sherpa 2.x + fonemización permisiva (preferida para UX)
Inspección directa de CMakeLists.txt en v1.12.20 (blob 1c34ad6698a2504415e14ea3fbb3c96033d3a4c4): línea 56 define SHERPA_ONNX_ENABLE_TTS (ON); líneas 498–502 incluyen espeak-ng-for-piper y piper-phonemize bajo esa opción. OFF desactiva TTS: no sirve como sustituto funcional. No se encontró opción independiente para excluir eSpeak conservando TTS en ese archivo.
En v2.0.2 (blob 9f045396b83f424be8fea875c2955d56d92618da) SHERPA_ONNX_ENABLE_TTS sigue disponible; ya no incluye esos dos componentes. Upstream confirma eliminación en PR 4055 y documenta lexicon integrado o phoneme_codepoints externos; data_dir antiguo se ignora. Kotlin Tts.kt de v2.0.2 (blob f0bb673c007434e5d9232067f9ae77cfbaf4dfc9) expone lexicon y phonemeCodepoints. AAR candidato: sherpa-onnx-2.0.2.aar, 52,321,252 bytes, SHA256 publicado en API de release 6420cfb86c2ef8462dadd77b2202b7430487bdfb2bc715e9ce2864871209a80e. NO descargado ni escaneado en este entorno.
Los tres modelos latinos son Piper VITS; los pesos no reemplazan el frontend. El catálogo tts-models consultado (646 assets) no devolvió un lexicon español bajo patrón lexicon.*(es|spanish). voicegarden-lexicons publica diccionario español permisivo derivado de gruut es-ES y formato sherpa, con cobertura incompleta; no prueba compatibilidad de tokenización/acento mexicano o argentino. Se necesita G2P permisivo de respaldo para palabras desconocidas, estrés, seseo, marcas, teléfonos y números; evaluar mapeo con tokens reales de cada modelo. No usar un léxico peninsular como sustituto silencioso. No empaquetar piper-phonemize GPL separado dentro de Perifonea.
Fuentes:
- https://github.com/k2-fsa/sherpa-onnx/blob/v1.12.20/CMakeLists.txt
- https://github.com/k2-fsa/sherpa-onnx/blob/v2.0.2/CMakeLists.txt
- https://github.com/k2-fsa/sherpa-onnx/pull/4055
- https://k2-fsa.github.io/sherpa/onnx/faqs/update-v1.x-to-v2.x-espeak-ng.html
- https://github.com/k2-fsa/sherpa-onnx/releases/tag/v2.0.2
- https://github.com/AACTools/voicegarden-lexicons
- https://github.com/AACTools/voicegarden-lexicons/blob/main/build.py
Beneficio: interfaz actual, modelos descargables, offline, sin app extra. Riesgos: pronunciación y cobertura, derechos del léxico, diferencias API/JNI, tamaño y memoria, GPL residual en otros .so. Estado: candidato técnico documentado; síntesis latina y binario NO verificados.

## B — Motor realmente externo vía Android TTS
Sherpa 2.0.2 publica APK de motor de voz independientes. TtsService.kt upstream extiende TextToSpeechService y usa onSynthesizeText/SynthesisCallback. Perifonea ya usa TextToSpeech(context, listener, enginePackage) y WAV por synthesizeToFile; se podría retirar AAR, código JNI y descarga interna, conservar audios originales, informar usuario y usar motor instalado explícitamente. Android puede caer al motor por defecto: se debe verificar motor y disponibilidad de voz offline sin ocultar la caída. Los APK oficiales pueden compartir applicationId: riesgo de sustituir una voz por otra. La experiencia anterior con Hayai fue mala. Medir arranque, latencia, RTF, calidad y cambio de voces en ARM64; verificar que ninguna biblioteca GPL se empaqueta en Perifonea. No incluir APK externo dentro del propio ni instalación silenciosa.
Fuentes: https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html ; https://github.com/k2-fsa/sherpa-onnx/blob/v2.0.2/android/SherpaOnnxTtsEngine/app/src/main/java/com/k2fsa/sherpa/onnx/tts/engine/TtsService.kt
Beneficio: frontera de procesos, APK Perifonea menor. Desventaja: instalación adicional y cambio de experiencia; necesita QA y revisión jurídica de independencia. Estado: interfaz upstream confirmada, instalación/síntesis y latencia no verificadas.

## C — GPL-3.0 combinado
Solo decisión explícita del propietario, inventario de derechos del código y modelos, licencia compatible, avisos y código fuente correspondiente y scripts reproducibles. No aprobada; no se modifica LICENSE ni se publica APK.

## Criterios obligatorios antes de liberar
1. Aprobación escrita del propietario para A o B. Prueba de candidato en entorno separado; no degradar silenciosamente voces existentes.
2. Fijar hash de nuevo runtime (si aplica), guardar provenance, revisar licencias de todos los componentes y pesos.
3. Desempaquetar AAR y APK final de todas las ABI; escanear cada .so con strings -a y readelf -d/-Ws, buscando eSpeak/Piper-phonemize. Reportar número de coincidencias y lista de .so/hashes. Cero ocurrencias de espeak es condición necesaria, no prueba suficiente de licencia; corroborar fuente, dependencias enlazadas y avisos. Si el APK no tiene .so, registrar recuento cero explícitamente y la ausencia del AAR.
4. Gate automático debe rechazar AAR histórico y hashes no autorizados, runtime o .so con indicadores GPL; mantener bloqueo por defecto si falta aprobación o evidencia. Si B, fallar si se incluye el AAR viejo o bibliotecas JNI de ese motor. Ejecutar y guardar prueba negativa y positiva.
5. Ensayar Ald, Claude y Daniela (o sustitutos aprobados) con WAV no silencioso, acento, duración, palabras OOV, sin red tras instalación y latencia/RTF. QA física antes de publicación. No confundir CI #44 del runtime viejo con el nuevo.
DECISIÓN: ruta A autorizada para evaluación e implementación aislada, no para distribución. Recomendación A con prototipo primero, B como contingencia explícita. Ninguna ruta tiene evidencia funcional y binaria suficiente para sustituir hoy el runtime; verifyReleaseRuntimePolicy queda exactamente igual.

## Prototipo 0.21.5
Compilación alternativa `-ProuteA=true`, applicationId pe.perifonea.app.routea, almacenamiento de modelos separado. Usa Sherpa 2.0.2 y reglas propias Kotlin (sin eSpeak/gruut/lexicon copiado), GenerationConfig.phonemeCodepoints. Se extraen solo tokens/modelo del paquete histórico para el candidato. No se omiten fonemas desconocidos: se rechazan explícitamente. Limitaciones: estrés/silabificación aproximados, números dígito por dígito salvo normalización previa, marcas y acentos requieren escucha y validación. No se garantiza equivalencia acústica. CI route-a compila, ejecuta lint/tests y comprueba AAR y APK con strings/readelf, incluye control negativo del AAR viejo. Release permanece bloqueado por la excepción original; scanner es verificación candidata, no autorización legal ni gate release nuevo. No se distribuyen APK de prueba. Ver AUDIT_0215.md.

## Evidencia CI #58
El candidato aprobó 28 pruebas instrumentadas (XML cero fallos/errores/omitidas), incluidas Ald, Claude y Daniela. El escaneo estricto falló; tras separar falsos positivos Speaker, permanecen 69 líneas por AAR/APK. No se autorizó cambio de criterio ni release. Ver AUDIT_0215.md.

## Variante experimental de inferencia directa
CI #60 mantiene 69 referencias del candidato Sherpa, aunque su síntesis pasa. Se agrega -ProuteADirect=true con ONNX Runtime Android 1.28.0, sin enlazar Sherpa, con la misma fonemización latina y modelos VITS. Es una evaluación alternativa del objetivo A, no una aprobación de distribución ni reemplazo del backend estable. Pruebas, SHA independiente y revisión de licencias pendientes. No se cambia gate ni se ocultan cadenas. Ver AUDIT_0215.md.
