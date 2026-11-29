# Perifonea.pe — 0.3.0
Estudio Android nativo Kotlin/Compose, offline.
- Guiones por plantilla y proyectos persistentes.
- Grabación, importación WAV PCM16 mono/estéreo, forma de onda y exportación WAV 48 kHz.
- Estudio de tres pistas fijas: posición por control, recorte no destructivo, volumen, panorama, mute/solo, fundidos, representación temporal y deshacer/rehacer de ajustes (40 estados, no de archivos). Guardado manual de ajustes por proyecto.
- Ducking por envolvente, filtro pasaaltos de voz y compresión estática 3:1, protección de pico; sin medición LUFS ni limitador true peak. Duración objetivo opcional por recorte/silencio (no estiramiento).
- Limitaciones: un clip por pista, sin drag directo, sin borrar/dividir clips, sin reproducción en tiempo real durante edición, sin MP3/AAC, TTS o IA todavía. Máximo 120 segundos por fuente; duración del render hasta 240 segundos. 
- JDK17, SDK35, Gradle8.9: gradle :app:assembleDebug :app:lintDebug :core:model:test :core:audio:test :feature:spot:test. CI produce APK debug si pasa. Wrapper pendiente.
- Fuentes externas y evaluación: docs/OPEN_SOURCE.md. No se incorporan dependencias open source nuevas aún.
