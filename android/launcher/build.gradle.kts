plugins {
    id("com.android.application")
}

val versao = "1.0"
// Endereço fixo de onde o launcher baixa o Ygara depois de virar Device Owner
val enderecoRelease = "https://github.com/caneca4/Azul-OS/releases/download/mobile-v$versao/"

android {
    namespace = "io.github.caneca4.azulos"
    // GeckoView 161 exige compilar com o Android SDK 37.2 (minSdk continua 26)
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.caneca4.azulos"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = versao
        buildConfigField("String", "ENDERECO_RELEASE", "\"$enderecoRelease\"")
    }

    signingConfigs {
        create("azul") {
            val ks = System.getenv("AZUL_KEYSTORE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("AZUL_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("AZUL_KEY_ALIAS")
                keyPassword = System.getenv("AZUL_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (System.getenv("AZUL_KEYSTORE") != null) signingConfig = signingConfigs.getByName("azul")
        }
    }

    buildFeatures { buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}
