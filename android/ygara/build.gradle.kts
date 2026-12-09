plugins {
    id("com.android.application")
}

val versao = "1.2"
// Cada build do GitHub Actions ganha um número maior (100 + número da execução): é o que o
// atualizador automático compara. Fora do GitHub Actions fica 2.
val numeroBuild = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
// Versão do GeckoView: o workflow passa a mais recente (-PgeckoviewVersion=...)
val geckoview = (findProperty("geckoviewVersion") as String?) ?: "161.0.20261130185826"

android {
    namespace = "io.github.caneca4.ygara"
    // GeckoView 161 exige compilar com o Android SDK 37.2 (minSdk continua 26)
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.caneca4.ygara"
        minSdk = 26
        targetSdk = 36
        versionCode = if (numeroBuild != null) 100 + numeroBuild else 2
        versionName = if (numeroBuild != null) "$versao.$numeroBuild" else versao
    }

    // Um APK por arquitetura: arm64-v8a (celulares 64 bits, ex.: A32), armeabi-v7a (Android 32 bits)
    // e x86_64 (emuladores do teste)
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = false
        }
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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    packaging {
        jniLibs { useLegacyPackaging = true }
    }
}

// assets/policies.json é cópia de branding/ygara/policies.json (tools/gerar-assets.py), a mesma lista do Ygara de PC

dependencies {
    implementation("org.mozilla.geckoview:geckoview:$geckoview")
}
