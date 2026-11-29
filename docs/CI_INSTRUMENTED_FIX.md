# Seguimiento CI #23–25

CI #23 (46265020852): build, JVM tests y lint correctos; APK 15311399370 publicado. Android 15: 7 de 8 pruebas pasan; HomeNavigationTest no encuentra el nombre del negocio. Se añadió desplazamiento explícito, reset de scroll y tags semánticos.

CI #24 (46267964169): build correcto; `:app:compileDebugAndroidTestKotlin` falla en HomeNavigationTest.kt:4:38 por importación inexistente `androidx.compose.ui.semantics.getOrElse`. Se elimina la importación y se verifica el contenido del guion con `hasText` en el nodo etiquetado, manteniendo comprobaciones exactas de nombre y oferta y botón habilitado. Se agrega `:app:assembleDebugAndroidTest` a build para detectar problemas de compilación antes de iniciar el emulador. No se omiten pruebas. Nueva ejecución pendiente de verificación.
