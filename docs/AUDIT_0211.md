# Auditoría Perifonea 0.21.1 — 29-11-2026

## Evidencia y alcance
CI #31 (commit 6544728, run 46275161870) concluyó success: build, JVM/unit tests, lint y Android instrumentado, incluida descarga/instalación/síntesis de Ald. Es la línea base confirmada, no prueba de todas las voces ni de dispositivos físicos. Capturas aportadas de 0.18.1 más revisión estática de 0.20.1; no se dispone de captura del nuevo APK. No se acredita 9.5.

## Hallazgos y cambios
- Alta / geometría: el transporte estaba separado del timeline por controles de zoom e imán; se coloca inmediatamente debajo, se oculta slider inactivo, se ajusta fila y se añade playhead durante reproducción. Pistas con etiquetas fijas y separadores; memoización de clips y guarda contra picos vacíos.
- Alta / geometría: cinco pestañas podían competir por ancho; se usan restricciones reales del contenedor y escala tipográfica para elegir fila fija o desplazable. En horizontal de poca altura se usa rail; navegación compacta; mensajes acotados y descartables; controles de conversor reservan espacio para switch.
- Alta / voces: acciones de varios modelos competían en una fila, catálogo antes de acciones de síntesis y coexistencia de motores confusa. Tres subsecciones Locutor/Grabar/Catálogo; tarjetas de ancho completo, estado seleccionado, progreso arriba, opciones Android plegadas. Se conserva fallback externo, no se obliga a instalarlo.
- Alta / cancelación: cambiar pestaña principal durante tarea destruía scope del estudio. Se bloquean navegación y Back mientras trabaja el estudio; descarga dispone de cancelar. No impide finalizar proceso Android o rotar pantalla; inferencia JNI directa no interrumpible. Se serializan descarga, eliminación e inferencia con Mutex de proceso para evitar operaciones nativas simultáneas después de recreación.
- Media / datos: los marcadores eran temporales. Se guardan con StudioSettings, conservan compatibilidad con JSON antiguo y se incluyen en ZIP mediante serializador existente. Límite 20, sin duplicados, 0–240s.
- Media / almacenamiento: reserva más conservadora para descargar/descomprimir; limpieza de staging de voces >24h bajo exclusión mutua, nunca carpetas de modelos instalados.
- Media / UX: proyectos muestran acciones explícitas, búsqueda sin resultados, conteo y texto recortado; filtro de pista limpia selección previa; corte adicional se deshabilita fuera de clip.
- CI: añadir logcat de emulador en artefactos si hay éxito/fallo; mantener pruebas existentes; añadir dos pruebas reales para Claude y Daniela, caso de geometría a 280dp con fontScale 1.5, persistencia de marcadores y respaldo.

## Pendientes y riesgos
P0: ejecutar CI del commit 0.21.1, no confundir con #31. Verificar nuevos tests y APK.
P1: comprobar las tres voces en ARM64 físico, consumo de memoria/CPU, estabilidad con llamadas, rotación y poco espacio. Prueba de geometría cubre tarjetas de voz, no todos los layouts. Revisión física vertical/horizontal con texto 1.0–2.0, TalkBack, teclado, recorte de etiquetas de timeline. Rail en dispositivos de altura extrema pendiente.
P1: grabación y descargas se cancelan si se destruye Activity; bloqueo de navegación no es servicio persistente. Falta operación de voz/descarga en ViewModel o servicio de larga duración; JNI no admite cancelación de llamada directa. No hay reanudación HTTP. Evitar recomputar mezcla si no cambia; historial de sliders produce muchas entradas, y limpieza de assets de proyecto requiere proteger referencias de undo/redo y respaldo. No se realiza borrado automático de audios del usuario.
P1: falta MP3 portable, edición por muestra, mezcla en tiempo real, medición true peak conforme a estándar, reducción neuronal de ruido, programación horaria, auditoría de dependencias, cumplimiento de licencias y firma release. No se amplía alcance a esos módulos en este lote.
## Aceptación
Revisar docs/QUALITY_95.md. Criterio para 9.5: CI verde + casos funcionales, UX/accesibilidad, integridad, estrés, compatibilidad verificados por módulo. Sin puntuación inventada.
