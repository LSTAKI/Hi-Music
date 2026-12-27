plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())

    android {
        namespace = "app.himusic.compose.preferences"
        compileSdk = 37
        minSdk = 21
    }

    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.compose.foundation:foundation:${libs.versions.compose.multiplatform.get()}")
            implementation(libs.kotlin.coroutines)
            api(libs.ktor.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.core.ktx)
        }
    }
}
