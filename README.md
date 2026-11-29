# Perifonea.pe — 0.12.1
Estudio Android nativo Kotlin/Compose, offline.
- Seis estilos de guion, contacto y eslogan opcionales, ejemplo Marcianos Gómez, estimación de lectura y búsqueda de proyectos. Normalización de soles y teléfonos etiquetados para TTS. Teleprompter con velocidad y tamaño ajustables.
- Grabación, importación WAV PCM16 mono/estéreo, forma de onda y exportación WAV 48 kHz.
- Estudio de tres pistas con hasta 29 clips adicionales (32 en total): posición por control y arrastre, recorte no destructivo, volumen, panorama, mute/solo, fundidos, representación temporal y deshacer/rehacer de ajustes (40 estados, no de archivos). Guardado automático de ajustes por proyecto.
- Ducking por envolvente, filtro pasaaltos de voz y compresión estática 3:1, protección de pico; sin medición LUFS ni limitador true peak. Duración objetivo opcional por recorte/silencio (no estiramiento).
- Limitaciones: división por la mitad y eliminación para clips adicionales; fuentes originales conservadas, sin recolección automática de archivos descartados; sin reproducción en tiempo real durante edición, sin exportación MP3, modelo neuronal propio o IA generativa todavía. Máximo 120 segundos por fuente; duración del render hasta 240 segundos. 
- Locución offline mediante Android TextToSpeech: voces españolas locales instaladas, velocidad/tono, síntesis a WAV validado. Si el motor no ofrece PCM16 compatible se muestra error. No garantiza acento peruano, género ni calidad neuronal. Seis efectos originales sintetizados en Kotlin, sin recursos de terceros.
- Zoom de línea de tiempo 1–4×, selección, duplicación, edición individual, efectos originales como clips separados, importación adicional y persistencia de referencias. Los proyectos 0.4 conservan sus archivos principales. Deshacer/rehacer aplica a metadatos, no al reemplazo de fuentes principales.
- Cartuchera de seis efectos originales con SoundPool, reproducción simultánea, volumen de nuevas reproducciones y bucle. Asistente de acompañamiento con tres estilos de fondo musical sintetizado, efecto de apertura y cierre, ducking y mejora vocal. No reemplaza clips ni ajusta automáticamente la duración de locución; requiere una pista de voz existente.
- Importación WAV y audio de MP3/AAC/M4A/otros contenedores o videos locales que soporte MediaExtractor/MediaCodec. Mono/estéreo PCM16, hasta 120 s y 100 MB. Exportación WAV y AAC-LC/M4A (96–192 kbps).
- Fonoteca buscable, favoritos, nueve recursos originales, importación de hasta 100 archivos propios y uso directo en estudio. Media3 para previsualización y perifoneo.
- Perifoneo: cola persistente de archivos locales, intervalos 0–60 s, repetición, orden y volumen; servicio multimedia Media3 con reproducción en segundo plano y pantalla apagada, notificación y controles. Sin alarmas por hora ni reinicio automático. Clientes: perfiles locales, búsqueda, edición, eliminación y creación de spot.
- Asistente de spot completo: TTS local, ajuste de velocidad limitado, fondo musical y dos efectos, cuatro clips no destructivos, duración ampliada si la voz no cabe. No es IA generativa ni time stretching profesional.
- Perfiles de salida Original/Radio/WhatsApp/Perifoneo: normalización RMS limitada por pico, mono para perifoneo, atenuación de ruido en pausas, análisis pico/RMS y muestras saturadas. Conversor independiente WAV/M4A con recorte de silencios. No LUFS, true peak ni denoise neuronal.
- Respaldo ZIP por proyecto (guion, configuración y audios referenciados), restauración como copia con validación de entradas, tamaño y WAV. Acceso a ajustes de motores TTS compatibles con Android; no se empaqueta motor neuronal propio.
- SonicAudioProcessor de Media3: velocidad 0.75–1.5× y tono ±6 semitonos independientes, conversor y copias de clips adicionales. Render offline por bloques, fuente intacta, límite 120 s de resultado. Pendiente QA acústico y Android.
- JDK17, SDK35, Gradle8.9: gradle :app:assembleDebug :app:lintDebug :core:model:test :core:audio:test :feature:spot:test. CI produce APK debug si pasa. Wrapper pendiente.
- Fuentes externas y evaluación: docs/OPEN_SOURCE.md. Media3 ExoPlayer y Session 1.5.1 incorporados; otras dependencias siguen en evaluación.

## Auditoría
Ver [docs/AUDIT_0121.md](docs/AUDIT_0121.md). No declarar listo para producción ni APK disponible sin CI verde y pruebas físicas.
