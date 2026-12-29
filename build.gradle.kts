// Top-level build file. Plugin versions live in gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}

// The app's version comes from git tags, in the form vMAJOR.MINOR.PATCH. The Release workflow
// passes its tag with -PappVersion=v3.1.2. Other builds use the nearest tag from git describe, with
// -dev added when the commit isn't the tagged one, or 0.0.0-dev before there are any tags.
val tagPattern = Regex("""v?(\d+)\.(\d+)\.(\d+)""")

val describedVersion: String = providers.exec {
    commandLine("git", "describe", "--tags", "--match", "v[0-9]*.[0-9]*.[0-9]*")
    isIgnoreExitValue = true
}.standardOutput.asText.get().trim().let { described ->
    // "v3.1.2" on the tag itself, "v3.1.2-4-g1a2b3c4" four commits after it, "" with no tags or git
    val nearest = Regex("""^(v\d+\.\d+\.\d+)(-\d+-g[0-9a-f]+)?$""").find(described)
    when {
        nearest == null -> "0.0.0-dev"
        nearest.groupValues[2].isEmpty() -> nearest.groupValues[1]
        else -> nearest.groupValues[1] + "-dev"
    }
}

val requestedVersion: String = providers.gradleProperty("appVersion").orNull ?: describedVersion
val (major, minor, patch) = tagPattern.matchEntire(requestedVersion.removeSuffix("-dev"))?.destructured?.toList()?.map(String::toInt)
    ?: throw GradleException("appVersion '$requestedVersion' isn't in the form vMAJOR.MINOR.PATCH")
if (minor > 99 || patch > 99) {
    throw GradleException("appVersion '$requestedVersion' has a minor or patch over 99, which versionCode can't hold")
}

/** Shown to people: 3.1.2, or 3.1.2-dev for a build after the tag. */
val appVersionName by extra(requestedVersion.removePrefix("v"))

/** Android's versionCode: 3.1.2 is 30102, so it rises with every version. Play needs it above 5, the last code before tags. */
val appVersionCode by extra(maxOf(1, major * 10_000 + minor * 100 + patch))

/** The desktop installers' version: MAJOR.MINOR.PATCH with no suffix. macOS installers need MAJOR of at least 1. */
val appPackageVersion by extra(if (major == 0) "1.0.0" else "$major.$minor.$patch")

// Prints the version, for the Release workflow's file names
tasks.register("printVersion") {
    val version = appVersionName
    doLast { println(version) }
}
