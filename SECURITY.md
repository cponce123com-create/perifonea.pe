# Política de seguridad
## Versiones
Solo se investigan informes reproducibles sobre la rama main y la última versión de prueba. No hay garantía de soporte comercial.
## Reporte privado
Utiliza la opción Report a vulnerability en la pestaña Security si está habilitada. Si no aparece, solicita un canal privado al mantenedor sin publicar detalles explotables. No incluyas credenciales, guiones personales, audios, tokens ni archivos de firma.
Incluye versión/commit, Android, pasos mínimos, impacto y logs redactados. No se promete un SLA ni recompensas.
## Cadena de suministro
El Wrapper y el AAR tienen hashes fijados; las Actions se fijan por SHA. No se guardan claves de firma en Git. Las descargas de voz existentes son explícitas; no hay telemetría añadida. La distribución está bloqueada hasta aclarar el runtime GPL y las licencias de los modelos. La auditoría de dependencias transitivas y pruebas físicas sigue pendiente.

Decisión de runtime pendiente: docs/RUNTIME_LICENSE_OPTIONS.md. No se levanta el gate. El fetch restringe protocolos y redirecciones a HTTPS; el hash histórico se conserva.

Ruta A autorizada para evaluación. Se ejecuta auditoría nativa candidata separada en CI; gate release permanece cerrado. Inventario CI #51 recuperado, revisión parcial en AUDIT_0215.md; Guava requiere evaluación de actualización.
