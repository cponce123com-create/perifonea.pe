# Perifonea.pe
Estudio de publicidad móvil, Android nativo y Kotlin. Local-first, sin servidor obligatorio.

## Estado 0.1.0
Base inicial: creación de proyectos persistentes, guiones por plantilla, pantalla de inicio/proyectos, modelo temporal en muestras, mezcla PCM y escritura WAV (motor puro Kotlin, aún no conectado al editor). No es una DAW terminada ni utiliza IA real todavía.

## Compilar
JDK 17, Android SDK 35, Gradle 8.9. Desde la raíz: `gradle :app:assembleDebug :app:lintDebug :core:model:test :core:audio:test :feature:spot:test`.
El workflow Android compila y publica el APK debug como artefacto si pasan las pruebas. Gradle Wrapper aún no incorporado; generar con `gradle wrapper --gradle-version 8.9` y versionar sus cuatro archivos.
Min SDK 26. Application ID provisional: pe.perifonea.app.
## Módulos
- app: Compose, navegación inicial y almacenamiento local JSON.
- core:model: proyecto, pistas y clips con precisión de muestras.
- core:audio: mezcla PCM estéreo y exportación WAV.
- feature:spot: generador de texto por plantillas, sin llamadas de red.
- docs: arquitectura, alcance y fases.
## Privacidad
Sin permiso de Internet ni micrófono en esta versión. Los proyectos se guardan en el dispositivo. No incluir música comercial sin licencia.
