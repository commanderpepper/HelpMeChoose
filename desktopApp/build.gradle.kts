import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    // Compiles with JDK 17 on every machine, so the output doesn't depend on the local JDK
    jvmToolchain(17)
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

    testImplementation(libs.junit)
    testImplementation(libs.cmp.uitest)
    // ThemeTest reads the colour scheme HMCTheme provides
    testImplementation(libs.cmp.material3)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.room.runtime)
    testImplementation(libs.sqlite.bundled)
    // Tests keep their settings in a temporary file, not the real one in the user's app data
    testImplementation(libs.datastore.preferences.core)
}

compose.desktop {
    application {
        mainClass = "commanderpepper.helpmechoose.MainKt"

        // Installers: ./gradlew :desktopApp:packageDistributionForCurrentOS builds the one for this OS
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "HelpMeChoose"
            // From the git tag: see the root build.gradle.kts
            packageVersion = rootProject.extra["appPackageVersion"] as String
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
