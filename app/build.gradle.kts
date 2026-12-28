plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Version unique de l'application : le versionCode en est déduit automatiquement.
val versionNom = "1.0.0"
val versionCodeCalcule = versionNom.split(".").map { it.toInt() }.let { it[0] * 10000 + it[1] * 100 + it[2] }

// Moteur Gecko : branche « release » de Firefox (versions de sécurité suivies automatiquement).
val versionGecko = "162.+"

android {
    namespace = "com.thousandlabs.uranus"
    // GeckoView exige Android 37.2 pour la compilation (aucun effet sur les téléphones compatibles).
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.thousandlabs.uranus"
        minSdk = 29
        targetSdk = 36
        versionCode = versionCodeCalcule
        versionName = versionNom
        // Journal de diagnostic : actif uniquement dans les versions d'essai automatique, jamais publiées.
        buildConfigField("boolean", "ESSAI", if (project.hasProperty("essai")) "true" else "false")
        buildConfigField("boolean", "ESSAI_TOR", if (project.hasProperty("essaiTor")) "true" else "false")
        // Téléphones actuels (64 bits) : APK deux fois plus léger.
        // L'essai automatique sur émulateur compile une variante x86_64 (-Pabi=x86_64).
        ndk { abiFilters += listOf((project.findProperty("abi") as String?) ?: "arm64-v8a") }
    }

    val cheminCle = System.getenv("KEYSTORE_FILE")
    signingConfigs {
        if (cheminCle != null && file(cheminCle).exists()) {
            create("release") {
                storeFile = file(cheminCle)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // Essai automatique : version optimisée signée avec la clé de débogage (jamais publiée).
            if (project.hasProperty("essai")) signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation("org.mozilla.geckoview:geckoview:$versionGecko")

    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.fragment:fragment-ktx:1.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.media:media:1.7.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    // Réseau Tor intégré (Guardian Project, mêmes binaires qu'Orbot)
    implementation("info.guardianproject:tor-android:0.4.+")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
}
