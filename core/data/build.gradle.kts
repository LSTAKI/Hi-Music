plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.serialization)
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
            api(libs.kotlin.coroutines)
        }
        val desktopMain by getting {
            dependencies {
                implementation(libs.ktor.serialization.json)
            }
        }
        androidMain.dependencies {
            implementation(libs.core.ktx)
        }
    }
}
