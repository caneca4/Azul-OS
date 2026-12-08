plugins {
    id("com.android.application") version "9.5.3" apply false
    // Kotlin embutido no AGP 9, na versão exigida pela biblioteca padrão que o GeckoView traz
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
}
