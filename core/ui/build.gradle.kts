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
        namespace = "app.himusic.core.ui"
        compileSdk = 37
        minSdk = 21
        androidResources {
            enable = true
        }
    }

    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.data)
            implementation("org.jetbrains.compose.animation:animation:${libs.versions.compose.multiplatform.get()}")
            implementation("org.jetbrains.compose.foundation:foundation:${libs.versions.compose.multiplatform.get()}")
            implementation("org.jetbrains.compose.ui:ui:${libs.versions.compose.multiplatform.get()}")
            implementation("org.jetbrains.compose.ui:ui-util:${libs.versions.compose.multiplatform.get()}")
            implementation("org.jetbrains.compose.material3:material3:1.10.0-alpha05")
            api("org.jetbrains.compose.components:components-resources:${libs.versions.compose.multiplatform.get()}")
        }
        androidMain.dependencies {
            implementation(libs.core.ktx)
            implementation(libs.compose.shimmer)
            implementation(libs.compose.ui.fonts)
            implementation(libs.palette)
        }
    }
}
