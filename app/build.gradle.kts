import java.io.File
import java.security.MessageDigest
import groovy.json.JsonOutput

plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.compose")
}
val routeA = providers.gradleProperty("routeA").orNull == "true"
val directRuntime = providers.gradleProperty("routeADirect").orNull == "true"
require(!(routeA && directRuntime)) { "Choose one experimental runtime" }
val voiceRuntime = if(routeA) "sherpa-onnx-2.0.2.aar" else "sherpa-onnx-1.12.20.aar"
android {
    sourceSets.getByName("main").java.srcDir(when { directRuntime -> "src/directRuntime/java"; routeA -> "src/routeARuntime/java"; else -> "src/legacyRuntime/java" })
    namespace = "pe.perifonea.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "pe.perifonea.app"
        if(directRuntime)applicationIdSuffix = ".routeadirect" else if(routeA)applicationIdSuffix = ".routea"
        minSdk = 26
        targetSdk = 36
        versionCode = 31
        versionName = "0.21.5"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    val signingVars=listOf("PERIFONEA_KEYSTORE","PERIFONEA_STORE_PASSWORD","PERIFONEA_KEY_ALIAS","PERIFONEA_KEY_PASSWORD")
    val signingValues=signingVars.associateWith{System.getenv(it).orEmpty()}
    val hasReleaseSigning=signingValues.values.all{it.isNotBlank()}
    signingConfigs {
        if(hasReleaseSigning)create("environmentRelease"){
            storeFile=file(signingValues.getValue("PERIFONEA_KEYSTORE"))
            storePassword=signingValues.getValue("PERIFONEA_STORE_PASSWORD")
            keyAlias=signingValues.getValue("PERIFONEA_KEY_ALIAS")
            keyPassword=signingValues.getValue("PERIFONEA_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            isMinifyEnabled=true
            isShrinkResources=true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),"proguard-rules.pro")
            if(hasReleaseSigning)signingConfig=signingConfigs.getByName("environmentRelease")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true }
}
kotlin { jvmToolchain(17) }
dependencies {
    if(directRuntime) implementation("com.microsoft.onnxruntime:onnxruntime-android:1.28.0")
    else implementation(files("libs/$voiceRuntime"))
    implementation("org.apache.commons:commons-compress:1.28.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("androidx.media3:media3-common:1.11.1")
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation(project(":core:model"))
    implementation(project(":core:audio"))
    implementation(project(":feature:spot"))
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.06.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Deliberate policy gate: upstream 1.12.20 includes eSpeak/Piper phonemization.
// A checksum proves integrity, not absence of GPL. Do not distribute this as a release.
val verifyReleaseRuntimePolicy by tasks.registering {
    doLast {
        val variant=when { directRuntime -> "routeADirect"; routeA -> "routeA"; else -> "legacy" }
        // TODO(owner): incorporar aquí la condición de desbloqueo aprobada para cada variante.
        throw GradleException("Release bloqueado para "+variant+": política de runtime pendiente.")
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(verifyReleaseRuntimePolicy) }

// Build-time inventory only: no new app dependency, no network at runtime.
tasks.register("runtimeInventory") {
    group = "verification"
    description = "Records resolved debug runtime components, dependency edges and artifact SHA-256 values."
    dependsOn("assembleDebug")
    val report = layout.buildDirectory.file("reports/supply-chain/debug-runtime-inventory.json")
    outputs.file(report)
    outputs.upToDateWhen { false }
    doLast {
        val runtime = configurations.getByName("debugRuntimeClasspath")
        val resolved = runtime.incoming.resolutionResult
        val edges = resolved.allDependencies.map { dependency ->
            when (dependency) {
                is org.gradle.api.artifacts.result.ResolvedDependencyResult -> mapOf(
                    "from" to dependency.from.id.displayName,
                    "requested" to dependency.requested.displayName,
                    "selected" to dependency.selected.id.displayName
                )
                is org.gradle.api.artifacts.result.UnresolvedDependencyResult ->
                    throw GradleException("Unresolved runtime dependency: " + dependency.attempted.displayName, dependency.failure)
                else -> throw GradleException("Unexpected dependency result")
            }
        }.sortedBy { it.toString() }
        fun sha256(file: File): String {
            val hash = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(65536)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    hash.update(buffer, 0, n)
                }
            }
            return hash.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
        }
        val artifacts = runtime.resolvedConfiguration.resolvedArtifacts.map {
            val id = it.moduleVersion.id
            mapOf("component" to "${id.group}:${id.name}:${id.version}", "file" to it.file.name, "sha256" to sha256(it.file))
        }.sortedBy { it.toString() }
        val aar = file("libs/$voiceRuntime")
        if(!directRuntime)check(aar.isFile) { "Run scripts/fetch-voice-runtime.sh first" }
        val payload = mapOf(
            "format" to "perifonea-runtime-inventory-v1",
            "configuration" to runtime.name,
            "components" to resolved.allComponents.map { it.id.displayName }.sorted(),
            "dependencies" to edges,
            "artifacts" to artifacts,
            "localArtifacts" to if(directRuntime)emptyList<Map<String,String>>() else listOf(mapOf("name" to aar.name, "sha256" to sha256(aar))),
            "limitations" to listOf("Debug only; not a complete CycloneDX/SPDX BOM.", "AAR internals and native transitive dependencies require separate inventory.", "No vulnerability assessment implied.")
        )
        val out = report.get().asFile
        out.parentFile.mkdirs()
        out.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(payload)))
        logger.lifecycle("Runtime inventory: " + out.path)
    }
}
