# HelpMeChoose

[![Build](https://github.com/commanderpepper/HelpMeChoose/actions/workflows/build.yml/badge.svg)](https://github.com/commanderpepper/HelpMeChoose/actions/workflows/build.yml)

An app for Android and desktop that ranks a list for you. Add the things you can't decide between, answer "which do you like better?" for each pair, and get a ranked list with points.

[Get it on Google Play](https://play.google.com/store/apps/details?id=commanderpepper.helpmechoose) · Desktop: [build and run it from source](#building) (Windows, macOS, Linux)

| Your lists | New list | Sorting | Continue or start over | Results |
|---|---|---|---|---|
| <img src="docs/screenshots/home.png" width="160" alt="Home screen with a list expanded to its top three items"> | <img src="docs/screenshots/newlist.png" width="160" alt="Creating a new list with one row per item"> | <img src="docs/screenshots/sort.png" width="160" alt="Choosing between two items, with the ranking so far below"> | <img src="docs/screenshots/continue.png" width="160" alt="Sheet offering to continue a sort left part way or start over"> | <img src="docs/screenshots/detail.png" width="160" alt="Results on a podium, with fourth place below"> |

The desktop app shares the same screens and code. Here it's in dark mode, with the app's own gold palette:

<img src="docs/screenshots/desktop.png" width="300" alt="Results on a podium in the desktop app, in dark mode">

## How it works

1. Create a list with a name and at least two different items. Saving starts sorting it.
2. Sort it: the app shows every pair of items once. Pick the one you prefer, or "Neither". The ranking so far updates below the buttons as you answer. When you finish, the results open on a podium.
3. Each choice gives the preferred item +1 and the other −1; "Neither" changes nothing. Items are ranked by total points, and the top three stand on a podium with gold, silver and bronze trophies. Tied items share a place, Olympic style: two items tied for 1st means there's no 2nd.

You can sort a list again at any time. If you left a sort part way through, Sort asks whether to continue where you stopped or start over. Starting over replaces the old answers once you answer the first pair, so opening it by mistake loses nothing.

To change a list later, tap the pencil on its results or Edit on its card on the home screen. You can rename the list, rename items, remove items and add new ones. Renamed items keep their answers, removed items take theirs with them, and new items still need sorting: Sort then offers to continue with just their pairs.

To share a list, tap the copy icon on its results: the list name and its items go on the clipboard one per line, in ranked order and numbered by place (tied items share a number), or without numbers if you turn that off in Settings. To add many items at once, tap Import on New List or Edit List and paste or type them, separated by commas or one per line. Leading bullets and numbers are removed, and the first line can become the list name, so a copied list imports straight back.

## Tech stack

- **Kotlin Multiplatform** 2.4 and **Compose Multiplatform** 1.13 with Material 3
- **Theming:** follows the device's light or dark mode. On Android 12 and later it uses the device's colours (Material You); elsewhere, the app's own gold and green palette (`ui/theme`)
- **Room** (multiplatform) for storage, with **KSP**
- **DataStore** (Preferences, multiplatform) for settings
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
  ▲      and the ChoiceListRepository and SettingsRepository interfaces. Plain Kotlin, no Room.
  │      implements the repository interface
data     Room database and DAO, ChoiceListRepositoryImpl, entity ↔ model mappers,
         DataStoreSettingsRepository
```

- **`ui`**: each screen has a ViewModel that exposes a `StateFlow` and calls use cases. No ViewModel touches the database.
- **`domain`**: one use case class per action: observe every list ranked (for Home), observe one ranked list, create a list, edit a list, start a sort (continuing or starting over), answer a pair, clear a list's answers, delete a list, read and change the export settings. Scoring (`rankItems`), podium places (`placeItems`) and list validation live here.
- **`data`**: Room stays behind `ChoiceListRepositoryImpl`, which maps database rows to domain models. A new list and its pairs are saved in one transaction, and so is an edited one. Settings are kept in a DataStore file beside the database, read through `DataStoreSettingsRepository`.
- **Koin**: `DataModule` (each platform supplies its database and settings file), `DomainModule` and `HMCUIModule`. Both apps load all three.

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

# Desktop installer for the current OS: .msi on Windows, .dmg on macOS, .deb on Linux
# (written to desktopApp/build/compose/binaries/main/)
./gradlew :desktopApp:packageDistributionForCurrentOS
```

Debug builds of the Android app install as `commanderpepper.helpmechoose.debug`, named "Help Me Choose Debug" on the launcher, so they sit beside the release app with their own lists and settings.

The desktop app keeps its lists in the user's app-data folder: `%APPDATA%\HelpMeChoose` on Windows, `~/Library/Application Support/HelpMeChoose` on macOS, and `~/.local/share/HelpMeChoose` on Linux.

To go back a screen on desktop, use the arrow or close icon in the top bar, **Esc**, **Alt+Left**, or the mouse's back button. While sorting, press **1** for the left item, **2** for the right one and **3** for Neither; hovering a button shows its key.

### Automated builds

GitHub Actions builds every pull request into `master` and every push to `master` (`.github/workflows/build.yml`). Each run compiles the Android and desktop apps, runs all the tests and Android lint, and builds a desktop installer on Windows, macOS and Linux. The debug APK and the three installers are attached to the run as downloads for 14 days. They are unsigned, so Windows and macOS warn before opening the installers.

### Release signing (optional)

Release builds are signed only if a `keystore.properties` file exists in the project root. It is gitignored. Without it, `assembleRelease` produces an unsigned APK.

```properties
storeFile=/path/to/keystore.jks
storePassword=...
keyAlias=...
keyPassword=...
```

### Signed releases

`.github/workflows/release.yml` builds a signed release APK and app bundle, and the Windows installer (`.msi`), on GitHub Actions. It recreates `keystore.properties` from four repository secrets (**Settings → Secrets and variables → Actions**):

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | The keystore file, base64 encoded. In PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("path\to\keystore.jks")) \| Set-Clipboard` |
| `KEYSTORE_PASSWORD` | The keystore's password |
| `KEY_ALIAS` | The key's alias |
| `KEY_PASSWORD` | The key's password |

The app's version comes from git tags in the form `vMAJOR.MINOR.PATCH`, so there's no version number to edit in the build files. To publish a release, push a tag:

```sh
git tag v3.0.0
git push origin v3.0.0
```

The tag sets the Android `versionName` (3.0.0), the Android `versionCode` (MAJOR × 10000 + MINOR × 100 + PATCH, so 30000) and the desktop installers' version. The minor and patch numbers can go up to 99. The workflow checks the APK is signed. Once the Android and Windows builds have both passed, it creates a GitHub Release for the tag with `HelpMeChoose-<version>.apk`, `.aab` and `.msi` attached. The installer isn't code-signed, so Windows warns before running it. To build all three without publishing, start the workflow from **Actions → Release → Run workflow**; the files are attached to that run instead.

Builds without a tag (Android Studio, `./gradlew`) use the nearest tag from `git describe`, with `-dev` added when the commit isn't the tagged one, such as `3.0.0-dev`. Before the first tag, and in the Build workflow (which checks out without tags), they're `0.0.0-dev`, with desktop installers at 1.0.0. `./gradlew -q printVersion` shows the version a build would get.

## Tests

```sh
# ViewModel, use case, scoring, repository and Room DAO tests (JVM, no device needed)
./gradlew :shared:jvmTest

# UI tests of the desktop app: the full create, sort and reopen flow, navigation,
# list cards, New List, Edit List, importing and copying, Settings, Sort's keyboard shortcuts and the continue-or-start-over sheet
./gradlew :desktopApp:test
```

## Privacy

Lists and settings are stored only on your phone or computer, and nothing is shared. See the [privacy policy](privacyPolicy).
