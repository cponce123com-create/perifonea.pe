# Auditoría 0.18.1 — 29 de noviembre de 2026
## Cambios publicados
- 0.16.0: cursor, corte en posición, imán 0.1/0.25/1 s, marcadores de sesión, cambio de pista, exportación ZIP de stems y compartir M4A por FileProvider con alcance restringido.
- 0.17.0: objetivo LUFS aproximado, estimación de picos entre muestras cúbica 4x, prioridad del techo, repetición finita de perifoneo (1–10 ciclos) y deduplicación.
- 0.18.0: grabación de tomas independientes, pausa/continuación, nivel y saturación, foco exclusivo transitorio.
- 0.18.1: alineación de stems con la misma regla de redondeo del mezclador, lectura del pico estimado en analizador, dos tests instrumentados adicionales.
## Evidencia verificada
Kotlin JVM local: 11/11 comprobaciones aprobadas. Cuatro archivos de producción copiados byte a byte y verificados con git hash-object:
- PeakEstimate.kt 8dded9e1b53e102b98b6f0a66f042aca64f06e80
- TimelinePrecision.kt 374165fddd8268f55aef2f4622f814d6212eaa1b
- ClipOperations.kt b90f2a24c82923acd4e851c530751cab9ff35be9
- Mastering.kt a91cdccfa6373dad4504b99c00af2e4969f9ef93
TrackEdit fue extraído de WaveMix.kt para el arnés; no se compiló WaveMix ni el conjunto del proyecto. Casos: ajuste magnético, libre, límite, rechazo NaN, corte en cursor y fuera del clip, sobrepico, consistencia por bloques, silencio, techo prioritario, ganancia LUFS. No se ejecutó la suite Gradle. No SDK, Gradle ni DNS GitHub en contenedor. Combined status anterior vacío; la API de workflow del conector consulta ejecuciones de PR, no permite inferir estado de push.
## Limitaciones y pruebas pendientes
P0: build y lint Android, ejecución instrumentada y APK. P1: grabación/foco/pausa en dispositivo, compartir a aplicaciones externas, stress de 32 clips, concurrencia y recuperación. Los marcadores son de sesión, no persistidos en proyecto. La edición usa fracciones y mínimo de corte 1% de la fuente; no edición a nivel de muestra. Cortar conserva fuente pero modifica envolventes de fundido. Stems: tres WAV alineados, sin DSP global ni solo; normalización protectora independiente, por lo que no garantizan recombinar exactamente el master. Los objetivos LUFS son estimados y pueden no alcanzarse por techo; el estimador cúbico no cumple el filtro de interpolación BS.1770, no se debe denominar true peak certificado. Las tomas nuevas consumen un clip adicional; no eliminan antiguas, cancelar navegación puede dejar activos huérfanos. Programación por hora real, MP3 encoder portable, TTS neuronal propio, denoise neuronal, pruebas físicas y revisión de seguridad siguen pendientes.
## Open source y referencias
AndroidX Media3 (ya integrado, Apache 2.0), AndroidX FileProvider (API de dependencia existente, no código copiado), https://developer.android.com/training/secure-file-sharing/share-file . Referencia de estándares de sonoridad: ITU-R BS.1770. Se conserva motor propio. No se introducen bibliotecas no verificadas para MP3 o voz.
## Calidad
No se acredita 9.5/10. Criterios de docs/QUALITY_95.md siguen vigentes. Las comprobaciones locales solo dan evidencia parcial de DSP y operaciones temporales.
