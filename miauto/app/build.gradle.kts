import java.net.URI
import java.util.zip.ZipInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.miauto.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.miauto.app"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.datastore.preferences)

    // Reconocimiento de voz sin internet (Vosk, código abierto, Apache 2.0).
    // "@aar" = solo el paquete Android, sin la versión de escritorio de JNA.
    implementation("com.alphacephei:vosk-android:${libs.versions.vosk.get()}@aar")
    implementation("net.java.dev.jna:jna:${libs.versions.jna.get()}@aar")

    testImplementation(libs.junit)

    debugImplementation(libs.androidx.compose.ui.tooling)
}

// ---------------------------------------------------------------------------
// Modelo de voz en español para Vosk (~40 MB). Se descarga una sola vez al compilar
// y se incluye dentro del APK (carpeta assets/modelo-es). No se guarda en git.
// ---------------------------------------------------------------------------
val versionModeloVoz = "vosk-model-small-es-0.42"
val carpetaModeloVoz = layout.projectDirectory.dir("src/main/assets/modelo-es")

val descargarModeloVoz by tasks.registering {
    description = "Descarga el modelo de voz en español de Vosk si aún no está en assets/."
    val destino = carpetaModeloVoz.asFile
    val version = versionModeloVoz
    outputs.dir(destino)
    onlyIf { !File(destino, "uuid").exists() }
    doLast {
        val zip = File(temporaryDir, "$version.zip")
        logger.lifecycle("Descargando modelo de voz $version…")
        URI("https://alphacephei.com/vosk/models/$version.zip").toURL().openStream().use { entrada ->
            zip.outputStream().use { entrada.copyTo(it) }
        }
        destino.deleteRecursively()
        ZipInputStream(zip.inputStream()).use { zis ->
            var entrada = zis.nextEntry
            while (entrada != null) {
                // Quita la carpeta raíz del zip (vosk-model-small-es-0.42/…).
                val relativa = entrada.name.substringAfter('/', "")
                if (relativa.isNotEmpty()) {
                    val archivo = File(destino, relativa)
                    if (entrada.isDirectory) archivo.mkdirs() else {
                        archivo.parentFile.mkdirs()
                        archivo.outputStream().use { zis.copyTo(it) }
                    }
                }
                entrada = zis.nextEntry
            }
        }
        // Vosk usa este archivo para saber si ya copió el modelo al almacenamiento del teléfono.
        File(destino, "uuid").writeText(version)
        zip.delete()
    }
}

tasks.named("preBuild") { dependsOn(descargarModeloVoz) }
