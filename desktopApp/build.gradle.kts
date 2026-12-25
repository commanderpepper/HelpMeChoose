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
    }
}
