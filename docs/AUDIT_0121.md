# Auditoría técnica — 0.12.1
## Alcance y evidencia
Revisión estática focalizada del código Android, DSP, importación, respaldo, TTS, reproducción y configuración CI; no es una auditoría de seguridad exhaustiva. Compilador local Kotlin JVM 1.9.0, Java 21: se transcribieron las clases Mastering, AudioMeter y NoiseGate (lógica equivalente al código del repo) y se ejecutó un arnés aislado: 7/7 casos superados (RMS y frames, techo de pico de cuatro perfiles, mono, silencio, saturación, gate y rechazo NaN). No equivale a compilar el repositorio ni ejecutar todas las pruebas Gradle. No SDK Android/Gradle local y DNS de GitHub no disponible en contenedor. API GitHub de combined status sin estados para 872b95c. No se verificó APK.
## Cambios de auditoría
- Declaración explícita de opt-in Media3 en fonoteca y perifoneo.
- Bloqueo de grabación y preview cuando configuración de estudio no se pudo leer.
- WAV importado se reescribe como PCM16 estéreo 48kHz, elimina metadatos grandes; entradas comprimidas siguen limitadas.
- Respaldo valida activos y tamaños antes de abrir destino. Restaura UUID nuevo, no sobrescribe. 
- Normalización de decimales S/ con una cifra; evita interpretar parcialmente agrupaciones de miles ambiguas. Tests de regresión añadidos.
- Nuevo CI con cancelación de builds obsoletos y artefactos de diagnósticos.
## Hallazgos pendientes
P0: ejecutar build Android/lint/tests y resolver errores antes de distribuir; probar Sonic API, Media3 Session, MediaCodec, TTS y SAF en dispositivos. No hay evidencia de compilación ni APK.
P1: concurrencia y cancelación: operaciones largas con bloqueo de E/S no siempre cooperativas; abandonar pantalla durante restauración puede dejar carpeta huérfana; SharedPreferences aplica cambios sin confirmación física hasta guardado manual; posible actividad de perifoneo simultánea con estudio; falta foco global. QA ZIP adversarial/instrumentado, espacio insuficiente y atomicidad del catálogo; respaldo sin cifrado y destino puede quedar parcial si falla escritura. Controlar limpieza de assets huérfanos con política segura, sin borrar activos referenciados.
P1: editor de tres pistas semánticas, 32 clips; recorte por fracciones, división a la mitad, ajustes de copias no garantizan duración exacta; no DAW en tiempo real. UI extensa; requiere navegación y rendimiento en dispositivo, TalkBack y horizontal. 
P1: sin medición LUFS/true peak, denoise neuronal, MP3 encoder, programación horaria, voz neuronal integrada, pruebas acústicas. Presets RMS orientativos, no estándar radio. Sonic requiere QA, no es Kempo.
P2: fijar acciones a SHA, Gradle Wrapper, revisión CVE/SBOM de dependencias transitivas, licencia/NOTICE, firma de release y política de privacidad. Afterfade no publicado Maven; Kempo 1.0.0 Kotlin 2.3.21 frente a 2.0.21; Sherpa modelos por licencia y tamaño. No vendorizar sin comprobar. 
## Prueba de aceptación
1. Nuevo proyecto demo, generar locución local, producir acompañamiento, exportar WAV/M4A y reproducir.
2. Importar MP3/AAC/WAV, medir, recortar, Sonic velocidad y tono, verificar duración/artefactos; probar mono.
3. Arrastrar/dividir/duplicar, deshacer y cerrar/reabrir. Presets y archivos originales intactos.
4. ZIP exportar/restaurar y probar entradas duplicadas, rutas ajenas, tamaño máximo, audio truncado y falta de espacio.
5. Perifoneo con lista e intervalos, segundo plano/pantalla apagada, Bluetooth, llamada, pausa, reinicio app; micrófono denegado.
6. Android 8/11/13/15, teléfono de RAM limitada, pantalla vertical/horizontal, accesibilidad. CI verde, firma y revisión de seguridad antes de release.
