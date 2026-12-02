# Historial de Perifonea.pe

## Funciones acumuladas hasta 0.21.5
Estudio Android nativo Kotlin/Compose, offline.
- Seis estilos de guion, contacto y eslogan opcionales, ejemplo Marcianos Gómez, estimación de lectura y búsqueda de proyectos. Normalización de soles y teléfonos etiquetados para TTS. Teleprompter con velocidad y tamaño ajustables.
- Grabación, importación WAV PCM16 mono/estéreo, forma de onda y exportación WAV 48 kHz.
- Estudio de tres pistas con hasta 29 clips adicionales (32 en total): posición por control y arrastre, recorte no destructivo, volumen, panorama, mute/solo, fundidos, representación temporal y deshacer/rehacer de ajustes (40 estados, no de archivos). Guardado automático de ajustes por proyecto.
- Ducking por envolvente, filtro pasaaltos de voz y compresión estática 3:1, protección de pico; sin limitador true peak certificado. Duración objetivo opcional por recorte/silencio (no estiramiento).
- Limitaciones: división por la mitad y eliminación para clips adicionales; fuentes originales conservadas, sin recolección automática de archivos descartados; sin reproducción en tiempo real durante edición, sin exportación MP3, modelo neuronal propio o IA generativa todavía. Máximo 120 segundos por fuente; duración del render hasta 240 segundos. 
- Locución offline mediante Android TextToSpeech: voces españolas locales instaladas, velocidad/tono, síntesis a WAV validado. Si el motor no ofrece PCM16 compatible se muestra error. No garantiza acento peruano, género ni calidad neuronal. Dieciocho efectos originales sintetizados en Kotlin, sin recursos de terceros.
- Zoom de línea de tiempo 1–4×, selección, duplicación, edición individual, efectos originales como clips separados, importación adicional y persistencia de referencias. Los proyectos 0.4 conservan sus archivos principales. Deshacer/rehacer aplica a metadatos, no al reemplazo de fuentes principales.
- Cartuchera de 24 pads personalizables en tres bancos con SoundPool, reproducción simultánea, volumen de nuevas reproducciones y bucle. Asistente de acompañamiento con seis estilos de fondo musical sintetizado, efecto de apertura y cierre, ducking y mejora vocal. No reemplaza clips ni ajusta automáticamente la duración de locución; requiere una pista de voz existente.
- Importación WAV y audio de MP3/AAC/M4A/otros contenedores o videos locales que soporte MediaExtractor/MediaCodec. Mono/estéreo PCM16, hasta 120 s y 100 MB. Exportación WAV y AAC-LC/M4A (96–192 kbps).
- Fonoteca buscable, favoritos, 24 recursos originales, importación de hasta 100 archivos propios y uso directo en estudio. Media3 para previsualización y perifoneo.
- Perifoneo: cola persistente de archivos locales, intervalos 0–60 s, repetición, orden y volumen; servicio multimedia Media3 con reproducción en segundo plano y pantalla apagada, notificación y controles. Sin alarmas por hora ni reinicio automático. Clientes: perfiles locales, búsqueda, edición, eliminación y creación de spot.
- Asistente de spot completo: TTS local, ajuste de velocidad limitado, fondo musical y dos efectos, cuatro clips no destructivos, duración ampliada si la voz no cabe. No es IA generativa ni time stretching profesional.
- Perfiles de salida Original/Radio/WhatsApp/Perifoneo: normalización RMS limitada por pico, mono para perifoneo, atenuación de ruido en pausas, análisis pico/RMS y muestras saturadas. Conversor independiente WAV/M4A con recorte de silencios. Medición LUFS integrada experimental, no true peak ni denoise neuronal.
- Respaldo ZIP por proyecto (guion, configuración y audios referenciados), restauración como copia con validación de entradas, tamaño y WAV. Acceso a ajustes TTS Android; el build histórico de desarrollo incluye Sherpa 1.12.20 (gate de distribución activo).
- SonicAudioProcessor de Media3: velocidad 0.75–1.5× y tono ±6 semitonos independientes, conversor y copias de clips adicionales. Render offline por bloques, fuente intacta, límite 120 s de resultado. Pendiente QA acústico y Android.
- EQ de tres bandas, eco, de-esser aproximado, transporte de mezcla con pausa, búsqueda temporal y bucle; foco de audio del estudio, puntos de cancelación por bloque. LUFS estéreo K-weighted experimental con gating de 400 ms. No certificación BS.1770.
- Fonoteca con edición y eliminación de recursos propios; cartuchera con bancos persistentes y efectos de hasta 4 s, control de volumen en reproducción y foco transitorio. Las copias de clips del estudio no se eliminan con la fonoteca.
- Inicio con accesos rápidos, navegación lateral en pantallas >=700dp, conservación del brief comercial al editar/reabrir y en respaldo, vínculo local de cliente, diccionario de pronunciación para TTS. Respaldo restaurado no enlaza automáticamente a un cliente del otro dispositivo.
- JDK17, SDK35, Gradle8.9: ejecutar primero `bash scripts/fetch-voice-runtime.sh`; luego `./gradlew :app:assembleDebug :app:lintDebug :core:model:test :core:audio:test :feature:spot:test :app:testDebugUnitTest --stacktrace`. Wrapper y compilación completa de 0.21.3 (df83c22) aprobados en CI #44.
- Fuentes externas y evaluación: docs/OPEN_SOURCE.md. Media3 ExoPlayer y Session 1.5.1 incorporados; otras dependencias siguen en evaluación.

## Auditoría
Ver [docs/AUDIT_0121.md](docs/AUDIT_0121.md). No declarar listo para producción ni APK disponible sin CI verde y pruebas físicas.

Objetivo y evidencia de calidad por módulo: [docs/QUALITY_95.md](docs/QUALITY_95.md). CI #34 (0.21.2) ejecutó 15 pruebas instrumentadas con éxito; no equivale a validar 0.21.3.

Editor: cursor, división de clips principales y adicionales, imán configurable, marcadores de sesión, reasignación de pista, compartir M4A por FileProvider y ZIP de tres stems alineados sin DSP global (protección de pico independiente).
Masterización: objetivo LUFS opcional con prioridad de techo de pico, estimación cúbica 4x entre muestras (no true peak certificado). Perifoneo: 1–10 ciclos finitos o repetición indefinida, deduplicación de archivos.
Grabación de tomas independientes no destructivas, pausa y continuación, medición de pico y saturación, tiempo capturado y foco exclusivo transitorio. Sin monitorización directa ni prueba física todavía.
Auditoría del lote: [docs/AUDIT_0181.md](docs/AUDIT_0181.md). Pruebas de stems y FileProvider incorporadas; CI #44 ejecutó la suite instrumentada.
Estudio dividido en Editar/Voz/Música y FX/Mezcla/Exportar, inspector por pista, conteo real de clips, síntesis no destructiva, catálogo de voces locales con búsqueda, escucha y solicitud de instalación de datos al motor Android. Descripción histórica de 0.19; desde 0.20 los modelos se descargan en la app.
Voces latinas: catálogo de APK oficiales Sherpa-ONNX 2.0.2 con voces incluidas, selección de motor por aplicación y filtro español latino/genérico. Alternativa histórica de motor autónomo; desde 0.20 se integra Sherpa 1.12.20. No debe confundirse con separación de eSpeak GPL. Ver docs/LATIN_VOICES.md.
Motor neuronal interno (Sherpa-ONNX 1.12.20) y modelos latinos descargables. Ejecuta `bash scripts/fetch-voice-runtime.sh` antes de compilar. Ver [documentación y avisos](docs/NEURAL_VOICES_020.md).
Corrección JNI de síntesis: generación directa en Sherpa-ONNX, sin callback Kotlin incompatible. Ver docs/NEURAL_VOICES_020.md.

0.21: estudio compacto con transporte junto a timeline, etiquetas de pistas, cursor de reproducción, ajustes de tiempo plegables, subpestañas de voz, tarjetas de descarga y navegación protegida durante tareas. Pruebas nuevas para geometría y tres modelos neuronales.
0.21.1: marcadores persistentes y respaldados, exclusión mutua en operaciones de modelos, validación de espacio, limpieza de descargas temporales antiguas y logcat de CI. Auditoría: docs/AUDIT_0211.md.

0.21.2: ruta compartida persistente para eSpeak, independiente de los modelos individuales; corrección de regresión CI #33, ver docs/CI_NOTES.md.

## Estado 0.21.4 (candidato)
Base 0.21.3: CI #44 success, 22 pruebas instrumentadas ejecutadas y job build/lint success. Los cambios de 0.21.4 aún requieren su propio CI. No se publica APK mientras el runtime histórico no cumpla la política de ausencia de GPL; assembleRelease se bloquea expresamente. Evidencia, riesgos y hashes: [docs/AUDIT_0214.md](docs/AUDIT_0214.md). Alternativas TTS y decisión pendiente: [docs/RUNTIME_LICENSE_OPTIONS.md](docs/RUNTIME_LICENSE_OPTIONS.md).

## Estado 0.21.5
Ruta A autorizada como prototipo, sin sustituir runtime predeterminado. Candidato separado: `bash scripts/fetch-voice-runtime.sh --route-a` después del fetch normal, luego `./gradlew -ProuteA=true :app:assembleDebug :app:lintDebug --stacktrace`. CI #51 de 0.21.4 completó build/lint/inventario, pero se canceló antes de confirmar instrumentación. Última base completa confirmada #44 (0.21.3). Ver [AUDIT_0215.md](docs/AUDIT_0215.md). Gate release intacto. No hay APK autorizado para distribución.

CI #60: build y ambas suites instrumentadas (28 casos por motor) terminaron con éxito, auditoría nativa Sherpa 2.0.2 todavía bloqueante. Se ensaya además `-ProuteADirect=true` (ONNX Runtime Android directo), sin evidencia de ejecución aún. Gate de distribución intacto.
