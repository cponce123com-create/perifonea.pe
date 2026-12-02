# Sherpa's JNI looks up Java/Kotlin methods and classes by name.
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclasseswithmembernames class * { native <methods>; }
# Keep Media3 service entry point and public API used by Android session discovery.
-keep class pe.perifonea.app.BroadcastService { *; }
