import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    // Compiles with JDK 17 on every machine, so the output doesn't depend on the local JDK
    jvmToolchain(17)

    compilerOptions {
        // Room's generated database constructor is an expect/actual object
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    android {
        namespace = "commanderpepper.helpmechoose.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        androidResources {
            enable = true
        }
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.cmp.runtime)
            implementation(libs.cmp.foundation)
            implementation(libs.cmp.material3)
            implementation(libs.cmp.material3.adaptive)
            implementation(libs.cmp.ui)
            implementation(libs.cmp.resources)
            implementation(libs.cmp.uitooling.preview)

            implementation(libs.navigation.compose)
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.lifecycle.viewmodel.compose)

            implementation(libs.room.runtime)
            implementation(libs.coroutines.core)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
        jvmMain.dependencies {
            implementation(libs.sqlite.bundled)
        }
        jvmTest.dependencies {
            implementation(libs.junit)
            implementation(libs.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

room {
    // Exported so future schema changes can be checked and migrated
    schemaDirectory("$projectDir/schemas")
}

compose.resources {
    packageOfResClass = "commanderpepper.helpmechoose.resources"
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspJvm", libs.room.compiler)

    // Compose previews in Android Studio
    "androidRuntimeClasspath"(libs.cmp.uitooling)
}
