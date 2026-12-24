# HelpMeChoose

An Android app that ranks a list for you. Add the things you can't decide between, answer "which do you like better?" for each pair, and get a ranked list with points.

[Get it on Google Play](https://play.google.com/store/apps/details?id=commanderpepper.helpmechoose)

| Your lists | New list | Sorting | Results |
|---|---|---|---|
| <img src="docs/screenshots/home.png" width="200" alt="Home screen with saved lists"> | <img src="docs/screenshots/newlist.png" width="200" alt="Creating a new list"> | <img src="docs/screenshots/sort.png" width="200" alt="Choosing between two items"> | <img src="docs/screenshots/detail.png" width="200" alt="Ranked results with trophies"> |

## How it works

1. Create a list with a name and at least two items.
2. Sort it: the app shows every pair of items once. Pick the one you prefer, or "Neither".
3. Each choice gives the preferred item +1 and the other −1; "Neither" changes nothing. Items are ranked by total points, and the top three get gold, silver and bronze trophies.

You can re-sort a list at any time; new answers replace old ones.

## Tech stack

- **Kotlin Multiplatform** 2.4 and **Compose Multiplatform** 1.13 with Material 3
- **Room** (multiplatform) for storage, with **KSP**
- **Koin** for dependency injection
- **Navigation Compose** (multiplatform) with type-safe routes
- **Coroutines and Flow**: ViewModels expose `StateFlow`, collected with `collectAsStateWithLifecycle`
- Edge-to-edge UI, targeting Android 16 (API 36); minimum Android 7.0 (API 24)
- **Tests:** JUnit, kotlinx-coroutines-test and Turbine on the JVM, including the Room DAO tests

## Modules

| Module | Contents |
|---|---|
| `:androidApp` | `MainActivity` and `HMCApplication` (Koin setup) |
| `:desktopApp` | Desktop entry point: `main()` starts Koin and shows `App()` in a window |
| `:shared` | Kotlin Multiplatform module (Android and desktop): the shared `App()` with its screens, ViewModels and navigation routes, plus Room and `HMCListDataSource` |

## Building

Requirements:

- JDK 17 or newer
- A recent Android Studio that supports AGP 9.4
- Android SDK Platform 37.2

```sh
# Android
./gradlew assembleDebug

# Desktop (Windows, macOS or Linux)
./gradlew :desktopApp:run
```

The desktop app keeps its lists in the user's app-data folder: `%APPDATA%\HelpMeChoose` on Windows, `~/Library/Application Support/HelpMeChoose` on macOS, and `~/.local/share/HelpMeChoose` on Linux.

### Release signing (optional)

Release builds are signed only if a `keystore.properties` file exists in the project root. It is gitignored. Without it, `assembleRelease` produces an unsigned APK.

```properties
storeFile=/path/to/keystore.jks
storePassword=...
keyAlias=...
keyPassword=...
```

## Tests

```sh
# ViewModel, scoring and Room DAO tests (JVM, no device needed)
./gradlew :shared:jvmTest

# End-to-end UI test of the desktop app (create, sort, reopen)
./gradlew :desktopApp:test
```

## Privacy

Lists are stored only in a local database on the device, and nothing is shared. See the [privacy policy](privacyPolicy).
