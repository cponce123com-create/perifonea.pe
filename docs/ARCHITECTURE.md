# Arquitectura y fases
## Decisiones
Kotlin propio, UI Compose, Android 8+, PCM flotante intercalado estéreo a 48 kHz por defecto, tiempos internos en muestras, separación UI / dominio / DSP. No backend para edición. El motor no depende de Android. Las futuras dependencias nativas (TTS neuronal, codecs) requieren evaluación de licencia y rendimiento.
## Fase 1: base
Proyectos de guion persistentes, generador determinista, modelos, mezcla por bloques y WAV con pruebas. CI. No se declara IA ni editor terminado.
## Fase 2: audio
AudioRecord con permiso solicitado al grabar, importación SAF, MediaCodec para decodificar, conversión de formatos a PCM, caché de forma de onda, AudioTrack y control de transporte. Room y migración de metadatos, persistencia completa de clips, deshacer/rehacer, autosave atómico.
## Fase 3: estudio
Timeline táctil con zoom, selección, mover/recortar/dividir, ganancia, mute/solo, fades, editor horizontal y vertical. Motor por bloques en hilo dedicado, evitar asignaciones en callback; benchmark de latencia y memoria. Exportación WAV/AAC, MP3 solo tras validar codec/licencia.
## Fase 4: producción de spots
Teleprompter, TTS Android con voces disponibles y proveedores opt-in, duración real medida, ducking, compresor, EQ, limitador, reverberación. Plantillas, efectos originales/licenciados, cartuchera y preset perifoneo.
## Fase 5: calidad
Pruebas Android en dispositivos, accesibilidad, restauración de proyectos, permisos, fallos de almacenamiento, QA acústico, licencias, release firmado y Play Console. Nunca guardar secretos en Git.
