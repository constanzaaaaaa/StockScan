// Configura el módulo Android: Kotlin/Compose, KSP y generación del esquema Room.
import java.util.Properties
import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

val stockscanSdk = providers.gradleProperty("stockscanSdk").orElse("36").get().toInt()
val stockscanHost = providers.gradleProperty("stockscanHost").orElse("10.0.2.2").get()
val stockscanLocalProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { stream -> this.load(stream) }
    }
}
// Las URLs HTTPS de nube se configuran por servicio; sin ellas se mantiene el emulador local.
fun backendUrl(variable: String, fallback: String): String {
    val value = providers.gradleProperty(variable)
        .orElse(providers.environmentVariable(variable))
        .orElse(stockscanLocalProperties.getProperty(variable, ""))
        .get().trim()
    if (value.isEmpty()) return fallback
    val uri = URI(value)
    require(uri.scheme == "https" && uri.host != null && uri.userInfo == null &&
        uri.query == null && uri.fragment == null && (uri.path.isNullOrEmpty() || uri.path == "/")) {
        "$variable debe ser una URL HTTPS de un servicio, sin credenciales ni rutas"
    }
    return value.trimEnd('/') + "/"
}
val inventarioUrl = backendUrl("STOCKSCAN_INVENTARIO_URL", "http://$stockscanHost:8081/")
val reportesUrl = backendUrl("STOCKSCAN_REPORTES_URL", "http://$stockscanHost:8082/")
val cloudBackend = inventarioUrl.startsWith("https://") && reportesUrl.startsWith("https://")
require(inventarioUrl.startsWith("https://") == reportesUrl.startsWith("https://")) {
    "Configura las dos URLs HTTPS juntas para mantener inventario y reportes en el mismo entorno"
}
val openWeatherApiKey = providers.gradleProperty("OPENWEATHER_API_KEY")
    .orElse(providers.environmentVariable("OPENWEATHER_API_KEY"))
    .orElse(stockscanLocalProperties.getProperty("OPENWEATHER_API_KEY", ""))
    .get()

// Identidad, SDK, opciones de compilación y características de la app.
android {
    namespace = "com.example.stockscan"
    compileSdk {
        version = release(stockscanSdk)
    }

    defaultConfig {
        applicationId = "com.example.stockscan"
        minSdk = 24
        targetSdk = stockscanSdk
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "INVENTARIO_URL", "\"$inventarioUrl\"")
        buildConfigField("String", "REPORTES_URL", "\"$reportesUrl\"")
        buildConfigField("boolean", "CLOUD_BACKEND", cloudBackend.toString())
        buildConfigField("String", "OPENWEATHER_API_KEY", "\"$openWeatherApiKey\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("academica") {
            storeFile = rootProject.file("firma/stockscan-academica.jks")
            storePassword = providers.environmentVariable("STOCKSCAN_SIGNING_PASSWORD").orNull
            keyAlias = "stockscan"
            keyPassword = providers.environmentVariable("STOCKSCAN_SIGNING_PASSWORD").orNull
        }
    }
    buildTypes {
        debug { enableUnitTestCoverage = true }
        release {
            // Una APK de distribución nunca debe depender del host del emulador.
            // Si se configuró otro entorno HTTPS, conserva las dos URLs explícitas.
            if (!cloudBackend) {
                buildConfigField("String", "INVENTARIO_URL", "\"https://ms-inventario-production.up.railway.app/\"")
                buildConfigField("String", "REPORTES_URL", "\"https://ms-reportes-production-0235a40a.up.railway.app/\"")
                buildConfigField("boolean", "CLOUD_BACKEND", "true")
            }
            signingConfig = signingConfigs.getByName("academica")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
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

// Indica dónde Room exporta el esquema de la base de datos.
room {
    schemaDirectory("$projectDir/schemas")
}

// Dependencias de navegación, ciclo de vida, persistencia, cámara y componentes Compose.
dependencies {
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")

    // Navigation Compose conecta las rutas declaradas en Destinos.kt.
    val nav_version = "2.9.5"
    implementation("androidx.navigation:navigation-compose:$nav_version")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")

    // Persistencia local Room; el DAO queda encapsulado dentro de RoomStockScanRepository.
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Splash Screen nativa compatible con Android anteriores a 12.
    implementation(libs.androidx.core.splashscreen)

    // Camara real: CameraX + lectura ML Kit.
    implementation("androidx.camera:camera-core:1.4.2")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    // Componentes visuales y runtime de Jetpack Compose.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
