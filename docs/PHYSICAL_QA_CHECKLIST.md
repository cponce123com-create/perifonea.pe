# QA física previa a distribución — PENDIENTE
No hay teléfono físico accesible desde el entorno. CI API 35 x86_64 no equivale a ARM64 físico.
Registrar modelo, Android, RAM, ABI, commit, versión, hora UTC, resultado, latencia/RTF, evidencia redactada.
| Caso | Android 8 | Android 11 | Android 13 | Android 15 |
|---|---|---|---|---|
| Foco estudio/perifoneo/grabación, pads y fonoteca | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| Bluetooth A2DP y micrófono, cambio de salida | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| Llamada entrante durante mezcla y grabación | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| Rotación durante descarga, inferencia y respaldo | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| Latencia de captura y reproducción de pads | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| RAM limitada, 32 clips, espacio insuficiente | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| Tres voces latinas offline (modo avión), escucha y WAV | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| SAF: proveedor falla al escribir, destino parcial | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| Muerte de proceso durante restauración, recuperación posterior | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| Accesibilidad: 280dp, fontScale 1.5/2, TalkBack | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
| Exportar WAV/M4A/stems y conservar fuentes | PENDIENTE | PENDIENTE | PENDIENTE | PENDIENTE |
Usar proyectos de prueba y copias, nunca audios originales del usuario. Para am kill, usar app de prueba en segundo plano y confirmar que proceso terminó (si no termina, caso no ejecutado); inspeccionar copia pendiente y catálogo al reabrir. Para SAF simular con proveedor controlado, no llenar disco real. No prometer atomicidad en proveedores genéricos.
