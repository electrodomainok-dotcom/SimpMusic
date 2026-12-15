import java.util.Properties

// Vybra Go: misma base que Vybra Music (fuentes de androidApp), paquete e identidad propios.
// Gate: validar_codigo_app p_app='go' (ver ActivationGate.kt y BuildConfig VYBRA_*).

val isFullBuild: Boolean =
    try {
        extra["isFullBuild"] == "true"
    } catch (e: Exception) {
        false
    }

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.sentry.gradle)
    alias(libs.plugins.compose.compiler)
}

val androidAppDir = rootProject.file("androidApp")

android {
    namespace = "com.maxrave.simpmusic"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.vybra.go"
        minSdk = 26
        targetSdk = 36
        versionCode =
            libs.versions.version.code
                .get()
                .toInt()
        versionName =
            libs.versions.version.name
                .get()
        vectorDrawables.useSupportLibrary = true
        // VYBRA: identidad de la variante (ver ActivationGate.kt).
        buildConfigField("boolean", "VYBRA_ES_GO", "true")
        buildConfigField("String", "VYBRA_RPC", "\"validar_codigo_app\"")
        buildConfigField("String", "VYBRA_P_APP", "\"go\"")
        buildConfigField("String", "VYBRA_NOMBRE", "\"Vybra Go\"")
        buildConfigField("String", "VYBRA_TAGLINE", "\"Tu música sin internet.\"")

        multiDexEnabled = true

        @Suppress("UnstableApiUsage")
        androidResources {
            localeFilters +=
                listOf(
                    "en",
                    "vi",
                    "it",
                    "de",
                    "ru",
                    "tr",
                    "fi",
                    "pl",
                    "pt",
                    "fr",
                    "es",
                    "zh-rCN",
                    "id",
                    "in",
                    "ar",
                    "ja",
                    "zh-rTW",
                    "uk",
                    "iw",
                    "az",
                    "hi",
                    "th",
                    "nl",
                    "ko",
                    "ca",
                    "fa",
                    "bg",
                    "sv",
                    "hr",
                )
        }

        ndk {
            abiFilters.add("x86_64")
            abiFilters.add("armeabi-v7a")
            abiFilters.add("arm64-v8a")
        }
    }

    sourceSets {
        getByName("main") {
            manifest.srcFile(File(androidAppDir, "src/main/AndroidManifest.xml"))
            // androidApp keeps its Kotlin under src/main/java; both sets point there so built-in Kotlin
            // compiles it whichever directory set it reads.
            java.srcDirs(File(androidAppDir, "src/main/java"))
            kotlin.srcDirs(File(androidAppDir, "src/main/java"))
            res.srcDirs(File(androidAppDir, "src/main/res")) // iconos/nombre Go en src/release+debug/res (overlay)
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                File(androidAppDir, "proguard-rules.pro"),
            )
        }
        debug {
            // No ".dev" suffix: vivo matches the exact package, and a debug build is how this is tried on a vivo phone.
            isMinifyEnabled = false
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        viewBinding = true
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs.useLegacyPackaging = true
        jniLibs.excludes +=
            listOf(
                "META-INF/META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/license.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/notice.txt",
                "META-INF/ASL2.0",
                "META-INF/asm-license.txt",
                "META-INF/notice",
                "META-INF/*.kotlin_module",
            )
        resources {
            excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
            // Same reasons as androidApp: kuromoji's duplicate META-INF docs, and its dictionary is
            // downloaded on demand instead of shipped.
            excludes += "META-INF/*.md"
            excludes += "com/atilika/kuromoji/ipadic/*.bin"
        }
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugaring)
    val debugImplementation = "debugImplementation"
    debugImplementation(libs.ui.tooling)
    implementation(libs.activity.compose)
    implementation(libs.compose.material3.lib)
    implementation(libs.customactivityoncrash)
    implementation(libs.easypermissions)
    implementation(libs.legacy.support.v4)
    implementation(libs.coroutines.android)
    implementation(libs.glance)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)

    implementation(projects.composeApp)
    implementation(projects.data)

    if (isFullBuild) {
        implementation(projects.crashlytics)
    } else {
        implementation(projects.crashlyticsEmpty)
    }
}

// Solo se publica el build Full de Vybra Go.
sentry {
    org.set("simpmusic")
    projectName.set("android")
    ignoredBuildTypes.set(setOf("debug"))
    autoInstallation.enabled = false
    if (isFullBuild) {
        val token =
            try {
                val properties = Properties()
                properties.load(rootProject.file("local.properties").inputStream())
                properties.getProperty("SENTRY_AUTH_TOKEN")
            } catch (e: Exception) {
                println("Failed to load SENTRY_AUTH_TOKEN from local.properties: ${e.message}")
                null
            }
        authToken.set(token ?: "")
        includeProguardMapping.set(true)
        // Pull requests from forks get no secrets: build without uploading instead of failing on a 401.
        autoUploadProguardMapping.set(!token.isNullOrBlank())
    } else {
        includeProguardMapping.set(false)
        autoUploadProguardMapping.set(false)
        uploadNativeSymbols.set(false)
        includeDependenciesReport.set(false)
        includeSourceContext.set(false)
        includeNativeSources.set(false)
    }
    telemetry.set(false)
}
