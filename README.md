# HelpMeChoose

An app for Android and desktop that ranks a list for you. Add the things you can't decide between, answer "which do you like better?" for each pair, and get a ranked list with points.

[Get it on Google Play](https://play.google.com/store/apps/details?id=commanderpepper.helpmechoose) · Desktop: [build and run it from source](#building) (Windows, macOS, Linux)

| Your lists | New list | Sorting | Results |
|---|---|---|---|
| <img src="docs/screenshots/home.png" width="200" alt="Home screen with saved lists"> | <img src="docs/screenshots/newlist.png" width="200" alt="Creating a new list"> | <img src="docs/screenshots/sort.png" width="200" alt="Choosing between two items"> | <img src="docs/screenshots/detail.png" width="200" alt="Ranked results with trophies"> |

The desktop app shares the same screens and code:

<img src="docs/screenshots/desktop.png" width="300" alt="Ranked results in the desktop app">

## How it works

1. Create a list with a name and at least two items.
2. Sort it: the app shows every pair of items once. Pick the one you prefer, or "Neither".
3. Each choice gives the preferred item +1 and the other −1; "Neither" changes nothing. Items are ranked by total points, and the top three get gold, silver and bronze trophies.

You can re-sort a list at any time; new answers replace old ones.

## Tech stack

- **Kotlin Multiplatform** 2.4 and **Compose Multiplatform** 1.13 with Material 3
- **Theming:** follows the device's light or dark mode. On Android 12 and later it uses the device's colours (Material You); elsewhere, the app's own gold and green palette (`ui/theme`)
- **Room** (multiplatform) for storage, with **KSP**
- **Koin** for dependency injection
- **Navigation Compose** (multiplatform) with type-safe routes
- **Coroutines and Flow**: ViewModels expose `StateFlow`, collected with `collectAsStateWithLifecycle`
- **Android:** edge-to-edge UI, targeting Android 16 (API 36); minimum Android 7.0 (API 24)
- **Desktop:** Compose for Desktop on the JVM, with SQLite bundled through `sqlite-bundled`
- **Tests:** JUnit, kotlinx-coroutines-test and Turbine on the JVM, including the Room DAO tests and an end-to-end UI test of the desktop app

## Modules

| Module | Contents |
|---|---|
| `:androidApp` | `MainActivity` and `HMCApplication` (Koin setup) |
| `:desktopApp` | Desktop entry point: `main()` starts Koin and shows `App()` in a window |
| `:shared` | Kotlin Multiplatform module (Android and desktop): the shared `App()` and everything below it, in three layers (see [Architecture](#architecture)) |

## Architecture

`shared` follows Android's [recommended app architecture](https://developer.android.com/topic/architecture), with UI, domain and data layers. Each layer only knows about the one below it.

```
ui       Compose screens and ViewModels
  │      calls use cases, sees only domain models
  ▼
domain   models (ChoiceList, Comparison, RankedList), use cases, scoring,
  ▲      and the ChoiceListRepository interface. Plain Kotlin, no Room.
  │      implements the repository interface
data     Room database and DAO, ChoiceListRepositoryImpl, entity ↔ model mappers
```

- **`ui`**: each screen has a ViewModel that exposes a `StateFlow` and calls use cases. No ViewModel touches the database.
- **`domain`**: one use case class per action: observe every list ranked (for Home), observe one ranked list, create a list, get the pairs to ask, answer a pair, delete a list. Scoring (`rankItems`) and list validation live here.
- **`data`**: Room stays behind `ChoiceListRepositoryImpl`, which maps database rows to domain models. A new list and its pairs are saved in one transaction.
- **Koin**: `DataModule` (each platform supplies its database), `DomainModule` and `HMCUIModule`. Both apps load all three.

## Building

Requirements:

- JDK 17 or newer
- Android SDK Platform 37.2, also for desktop-only builds, since `shared` always builds for Android too
- For Android development: a recent Android Studio that supports AGP 9.4

```sh
# Android
./gradlew assembleDebug

# Desktop (Windows, macOS or Linux)
./gradlew :desktopApp:run
```

The desktop app keeps its lists in the user's app-data folder: `%APPDATA%\HelpMeChoose` on Windows, `~/Library/Application Support/HelpMeChoose` on macOS, and `~/.local/share/HelpMeChoose` on Linux.

To go back a screen on desktop, use the arrow or close icon in the top bar, **Esc**, **Alt+Left**, or the mouse's back button.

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
# ViewModel, use case, scoring, repository and Room DAO tests (JVM, no device needed)
./gradlew :shared:jvmTest

# End-to-end UI test of the desktop app (create, sort, reopen)
./gradlew :desktopApp:test
```

## Privacy

Lists are stored only in a local database on your phone or computer, and nothing is shared. See the [privacy policy](privacyPolicy).
