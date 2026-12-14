import java.util.concurrent.TimeUnit

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.trifhop"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.trifhop"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        multiDexEnabled = true

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Mode koneksi: LAN | USB | EMULATOR | TUNNEL
        buildConfigField("String", "API_MODE", "\"TUNNEL\"")
        // IP LAN laptop (dipakai mode LAN). Disinkron oleh update-server-ip.ps1 & tunnel.ps1
        buildConfigField("String", "LAN_IP", "\"192.168.1.10\"")
        // URL ngrok publik (dipakai mode TUNNEL). Disinkron oleh tunnel.ps1
        buildConfigField("String", "TUNNEL_URL", "\"https://shortness-envy-disrupt.ngrok-free.dev\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.coil.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    
    // Google Sign-In
    implementation(libs.gms.play.services.auth)

    // Retrofit untuk networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// ============================================================
// Jembatan USB: HP 127.0.0.1:8000 -> laptop 127.0.0.1:8000
// ------------------------------------------------------------
// ApiConfig.kt memakai Mode.USB, jadi alamat backend tidak bergantung pada
// IP laptop maupun WiFi. Task "adbReverse" dijalankan otomatis setiap build
// agar tidak perlu mengetik perintah adb secara manual.
// Jika tidak ada HP terhubung, task dilewati tanpa menggagalkan build.
// ============================================================
fun androidSdkDir(): File? {
    val localProps = rootProject.file("local.properties")
    if (localProps.exists()) {
        localProps.readLines()
            .firstOrNull { it.trim().startsWith("sdk.dir=") }
            ?.let { line ->
                val value = line.substringAfter("sdk.dir=").trim()
                if (value.isNotEmpty()) return File(value)
            }
    }
    val env = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
    return if (env.isNullOrBlank()) null else File(env)
}

fun adbExecutable(): File? {
    val sdk = androidSdkDir() ?: return null
    val tools = File(sdk, "platform-tools")
    return listOf("adb.exe", "adb").map { File(tools, it) }.firstOrNull { it.exists() }
}

fun adbHasDevice(adb: File): Boolean {
    return try {
        val process = ProcessBuilder(adb.absolutePath, "devices")
            .redirectErrorStream(true)
            .start()
        if (!process.waitFor(3, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            return false
        }
        val output = process.inputStream.bufferedReader().use { it.readText() }
        output.lineSequence().any { line ->
            line.contains("\tdevice") && !line.contains("unauthorized") && !line.contains("offline")
        }
    } catch (e: Exception) {
        false
    }
}

val adbReverse = tasks.register<Exec>("adbReverse") {
    group = "install"
    description = "Teruskan port 8000 HP ke laptop lewat USB agar aplikasi jalan di WiFi mana pun."

    val adb = adbExecutable()
    onlyIf {
        val connected = adb != null && adbHasDevice(adb)
        if (!connected) {
            logger.lifecycle("adbReverse dilewati: tidak ada HP/emulator yang terhubung lewat adb.")
        }
        connected
    }
    if (adb != null) {
        commandLine(adb.absolutePath, "reverse", "tcp:8000", "tcp:8000")
    }
    isIgnoreExitValue = true
    doLast {
        logger.lifecycle("adb reverse aktif: HP http://127.0.0.1:8000 -> laptop")
    }
}

tasks.matching { it.name == "preBuild" || it.name == "installDebug" }.configureEach {
    dependsOn(adbReverse)
}