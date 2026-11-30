# Sherpa's JNI looks up Java/Kotlin methods and classes by name.
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepclasseswithmembernames class * { native <methods>; }
# Keep Media3 service entry point and public API used by Android session discovery.
-keep class pe.perifonea.app.BroadcastService { *; }
# Preserve Media3 and compression implementation while first release QA is pending.
-keep class androidx.media3.** { *; }
-keep class org.apache.commons.compress.** { *; }
# No blanket dontwarn or suppressions. Narrow rules after release QA.
