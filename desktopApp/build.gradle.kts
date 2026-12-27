import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.material3:material3:1.10.0-alpha05")
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")

    implementation(projects.core.data)
    implementation(projects.core.ui)
    implementation(projects.compose.persist)
    implementation(projects.compose.preferences)
    implementation(projects.compose.reordering)

    implementation(projects.providers.innertube)
    implementation(projects.providers.lrclib)
    implementation(projects.providers.kugou)
    implementation(projects.providers.piped)

    implementation(libs.kotlin.coroutines)
    implementation(libs.coil.compose)
    implementation(libs.coil.ktor)

    implementation("uk.co.caprica:vlcj:4.8.3")
}

compose.desktop {
    application {
        mainClass = "app.himusic.desktop.MainKt"

        nativeDistributions {
            targetFormats(
                TargetFormat.Dmg,
                TargetFormat.Msi,
                TargetFormat.Exe,
                TargetFormat.Deb,
                TargetFormat.AppImage
            )
            packageName = "HiMusic"
            packageVersion = project.version.toString()
            description = "HiMusic - Cross-platform music streaming application"
            vendor = "HiMusic"

            windows {
                menuGroup = "HiMusic"
                upgradeUuid = "8f3c2a7e-4b91-4d8e-9c12-6e1a5b3d7f90"
            }

            macOS {
                bundleID = "app.himusic.desktop"
            }

            linux {
                packageName = "himusic"
            }
        }
    }
}
