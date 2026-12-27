plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.parcelize)
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())

    android {
        namespace = "app.himusic.compose.routing"
        compileSdk = 37
        minSdk = 21
    }

    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.compose.foundation:foundation:${libs.versions.compose.multiplatform.get()}")
            implementation("org.jetbrains.compose.animation:animation:${libs.versions.compose.multiplatform.get()}")
        }
        androidMain.dependencies {
            implementation(libs.compose.activity)
        }
    }
}
