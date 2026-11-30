plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "pe.perifonea.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "pe.perifonea.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 29
        versionName = "0.21.3"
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
    implementation(files("libs/sherpa-onnx-1.12.20.aar"))
    implementation("org.apache.commons:commons-compress:1.28.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.media3:media3-common:1.5.1")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    implementation(project(":core:model"))
    implementation(project(":core:audio"))
    implementation(project(":feature:spot"))
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Deliberate policy gate: upstream 1.12.20 includes eSpeak/Piper phonemization.
// A checksum proves integrity, not absence of GPL. Do not distribute this as a release.
val verifyReleaseRuntimePolicy by tasks.registering {
    doLast {
        throw GradleException("Release bloqueado: el runtime Sherpa 1.12.20 puede incluir eSpeak GPL. Sustituirlo por un runtime verificado sin GPL antes de distribuir.")
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(verifyReleaseRuntimePolicy) }
