import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(project(":shared"))

    // Compose for desktop: these artifacts carry the native libraries for every desktop OS,
    // and packaging strips the ones for other systems
    implementation(libs.cmp.runtime)
    implementation(libs.cmp.ui)
    implementation(libs.cmp.foundation)
    implementation(libs.cmp.resources)
    implementation(libs.coroutines.swing)
    // Lets Alt+Left and the mouse's back button go through the same back handling as Esc
    implementation(libs.navigationevent.compose)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)

    testImplementation(libs.junit.junit)
    testImplementation(libs.cmp.uitest)
    // ThemeTest reads the colour scheme HMCTheme provides
    testImplementation(libs.cmp.material3)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.room.runtime)
    testImplementation(libs.sqlite.bundled)
}

compose.desktop {
    application {
        mainClass = "commanderpepper.helpmechoose.MainKt"

        // Installers: ./gradlew :desktopApp:packageDistributionForCurrentOS builds the one for this OS
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "HelpMeChoose"
            // Keep in step with androidApp's versionName. Installers need MAJOR.MINOR.PATCH.
            packageVersion = "2.0.0"
            description = "Rank a list by choosing between pairs of items"
            vendor = "commanderpepper"
            // From ./gradlew :desktopApp:suggestRuntimeModules: what the bundled Java runtime needs beyond the basics
            modules("java.instrument", "jdk.unsupported")

            windows {
                iconFile.set(project.file("icons/icon.ico"))
                menu = true
                shortcut = true
                // Fixed, so a newer installer upgrades an installed copy instead of adding a second one
                upgradeUuid = "2fc7946e-b23a-40a2-a10c-65bcdd5c155a"
            }
            macOS {
                iconFile.set(project.file("icons/icon.icns"))
                bundleID = "commanderpepper.helpmechoose"
            }
            linux {
                iconFile.set(project.file("src/main/resources/icon.png"))
            }
        }
    }
}
