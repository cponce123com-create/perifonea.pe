# Perifonea.pe
Estudio de publicidad móvil Android nativo, Kotlin y Compose, sin servidor obligatorio.

## 0.2.0 — audio inicial
- Proyectos de guion persistentes y borradores por plantilla (sin IA).
- Estudio por proyecto: grabación PCM 48 kHz, importación WAV PCM16 mono/estéreo 8–96 kHz, formas de onda reales, tres pistas de voz/música/efectos, volumen, escucha y exportación WAV vía selector Android.
- Mezcla por bloques a 48 kHz estéreo, interpolación lineal, reducción global de pico si supera 0.98. No es masterización ni ducking.
- Archivos de pista privados persistentes. Volúmenes conservados durante la navegación/configuración cuando Compose restaura estado, no guardados en disco. Máximo 120 segundos por pista. Las pistas comienzan en cero; el render conserva su duración real, no fuerza duración objetivo.
- Pendientes: MP3/AAC import/export, timeline editable, múltiples clips, offsets UI, ganancia persistente, Room, recuperación avanzada, TTS, efectos, pruebas de dispositivo.

## Compilar
JDK 17, SDK 35, Gradle 8.9: `gradle :app:assembleDebug :app:lintDebug :core:model:test :core:audio:test :feature:spot:test`.
GitHub Actions publica APK debug si las pruebas pasan. Wrapper aún pendiente.
Min SDK 26, application ID pe.perifonea.app.
Permiso micrófono solo al grabar; sin Internet. Importación y exportación mediante SAF. No incorpora música comercial.
