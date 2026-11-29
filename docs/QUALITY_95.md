# Objetivo de calidad: 9.5/10 por módulo
No se asigna 9.5 por cantidad de funcionalidades. Cada módulo se evalúa en 100 puntos: 35 funcionamiento (pruebas de aceptación), 25 estabilidad y rendimiento (pruebas de estrés), 15 integridad/privacidad, 15 experiencia y accesibilidad, 10 compatibilidad y documentación. Nota = puntos verificados / 10. Una prueba no ejecutada no cuenta; no se presenta una nota si falta evidencia de una dimensión. Fallos P0/P1 bloquean el objetivo aunque el resto sume 95.
## Matriz de aceptación
| Módulo | Criterios mínimos de aceptación | Evidencia actual |
|---|---|---|
| Arquitectura | build reproducible, lint, tests JVM, CI verde, dependencia auditada | P0: build Android no verificado |
| Motor de audio | mezcla 32 clips, WAV válido, cancelación, rendimiento y ausencia de clipping | corrección de referencia meter; tests JVM pendientes de ejecución integral |
| Estudio | arrastre, zoom, corte, duplicación, restauración, transporte, foco, pantalla pequeña y horizontal | nuevas funciones; QA físico pendiente |
| DSP | respuesta de EQ, eco, de-esser, sonoridad integrada, comparación con referencias y true peak | 10 comprobaciones JVM aisladas de tres archivos exactos; falta validación de estándares |
| Locutor | offline, varias voces, pronunciación, cancelación y errores | diccionario y TTS; modelo neuronal propio y prueba física pendientes |
| Generador | guion y spot completo, duración, sin cortar voz, mezcla y exportación | QA de extremo a extremo pendiente |
| Fonoteca | búsqueda, favoritos, edición, borrado, importación, 24 recursos | QA almacenamiento y codecs pendiente |
| Cartuchera | 24 pads, bancos persistentes, latencia, foco y Bluetooth | implementado; QA pendiente |
| Perifoneo | segundo plano, pausa, intervalos, Bluetooth, permisos, recuperación | Media3; programación horaria y QA físico pendientes |
| Clientes | CRUD, vínculo con proyectos, datos conservados, no perder datos | persistencia del brief mejorada; QA pendiente |
| Herramientas | WAV/M4A, importación, Sonic y límites, calidad | nuevas pruebas instrumentadas, no ejecutadas |
| Respaldo | restaurar copia, ZIP hostil, límite de tamaño, fallos de disco, corrupción | nuevas pruebas instrumentadas, no ejecutadas |
| Interfaz | tareas principales sin obstáculos, accesibilidad, rotación, navegación adaptativa | navegación adaptativa; prueba de inicio agregada, QA pendiente |
| Producción | CI verde, APK, dispositivos, seguridad, licencia, firma, privacidad | no lista para producción |
## Prioridades restantes
P0: compilar Android y ejecutar todas las pruebas, reparar errores; confirmar APK. P1: pruebas físicas de latencia, grabación, Bluetooth, codecs y ciclo de vida, memoria de 32 clips; foco de grabación y concurrencia entre reproducción y grabación; copias y operaciones de disco con cancelación/limpieza. P1: validar LUFS con señales de referencia y true peak, MP3, voces neuronales, timeline de precisión y reproducción interactiva. P2: programación por hora, seguridad de dependencias, Gradle wrapper, firma y accesibilidad.
## Resultados
El 29-11-2026 se ejecutó un arnés Kotlin JVM local sobre tres archivos con hashes de blob Git coincidentes: VoiceProcessing.kt 8a44d90d57bbb6069c59876ff42886050bf91bf2; Loudness.kt f6ae046e409da062c6e078c9ceb43494a6dc10d4; Mastering.kt 02dbfcf20b5b12b5425058d9bdad06f635d4fe00. 10/10: EQ neutra, +6dB a 1800Hz, eco 180ms, de-esser de señal de 9kHz, incremento relativo LUFS, silencio, fragmento corto, invariancia por bloques, techo de pico y rechazo de parámetro inválido. No se ejecutó Gradle, lint ni Android. No es certificación de BS.1770 o EBU. 
Se corrigió además la referencia meter no declarada de WaveMix. Se añaden cinco casos Android de integración y una prueba de navegación; deben ejecutarse antes de calificar. No se afirma una nota 9.5 alcanzada.
