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

- **Kotlin** 2.4 and **Jetpack Compose** with Material 3
- **Room** for storage, with **KSP**
- **Koin** for dependency injection
- **Navigation Compose** with type-safe routes
- **Coroutines and Flow**: ViewModels expose `StateFlow`, collected with `collectAsStateWithLifecycle`
- Edge-to-edge UI, targeting Android 16 (API 36); minimum Android 7.0 (API 24)
- **Tests:** JUnit, kotlinx-coroutines-test, Robolectric, Turbine, and instrumented Room tests

## Modules

| Module | Contents |
|---|---|
| `:androidApp` | `MainActivity`, the navigation graph, and Koin setup |
| `:shared` | Kotlin Multiplatform module (Android and desktop) that the other modules are moving into |
| `:ui` | Compose screens, ViewModels, and the navigation routes |
| `:database` | Room entities, DAO, database, and `HMCListDataSource` |
| `:uimodel` | Plain models shared between `:database` and `:ui` |

## Building

Requirements:

- JDK 17 or newer
- A recent Android Studio that supports AGP 9.4
- Android SDK Platform 37

```sh
./gradlew assembleDebug
```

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
# ViewModel and scoring tests (JVM, no device needed)
./gradlew :ui:testDebugUnitTest

# Room DAO tests (needs a device or emulator)
./gradlew :database:connectedDebugAndroidTest
```

## Privacy

Lists are stored only in a local database on the device, and nothing is shared. See the [privacy policy](privacyPolicy).
