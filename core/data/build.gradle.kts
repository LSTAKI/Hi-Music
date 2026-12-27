plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())

    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xconsistent-data-class-copy-visibility"
        )
    }

    android {
        namespace = "app.himusic.core.data"
        compileSdk = 37
        minSdk = 21
    }

    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlin.datetime)
        }
        androidMain.dependencies {
            implementation(libs.core.ktx)
        }
    }
}
