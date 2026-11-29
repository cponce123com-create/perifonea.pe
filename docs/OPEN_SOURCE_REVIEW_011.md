# Revisión de dependencias
- AndroidX Media3 1.5.1 ExoPlayer/Session integrado. Verificar dependencias transitivas y actualizaciones en CI.
- Kempo 1.0.0 Apache-2.0, POM Android exige stdlib Kotlin 2.3.21. Proyecto usa Kotlin 2.0.21, por tanto no forzar metadata ni subir toda la cadena sin build. https://central.sonatype.com/artifact/io.github.numq/kempo-android/1.0.0
- Afterfade DSP: Kotlin puro, no publicado en Maven Central según README; requiere vendorización de revisión fijada, auditoría de licencia y tests. https://github.com/874wokiite/afterfade-dsp
- Sherpa-ONNX: APK de motor TTS Android con modelos españoles disponible upstream. https://k2-fsa.github.io/sherpa/onnx/tts/apk.html . HayaiTTS es ejemplo de motor Android registrable con modelos locales: https://github.com/HayaiApp/HayaiTTS . La app ofrece acceso a ajustes del motor y usa Android TTS; si el usuario instala y selecciona un motor compatible, sus voces locales españolas pueden aparecer. No se añade código nativo ni se descargan modelos automáticamente; revisar licencia por voz.
- No se ha copiado código ajeno en este lote. DSP propio basado en principios generales, no atribuir a estas bibliotecas.
