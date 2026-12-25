<p align="center"><img src="docs/images/icon-512.png" width="112" alt="App icon"></p>

# Kertas Gunting Batu (Rock Paper Scissors)

A friendly best-of-5 Rock Paper Scissors game for Android, playable in Indonesian, English and Mandarin.

| Start | Round result | Game over |
|---|---|---|
| ![Start screen](docs/images/start.png) | ![Round result](docs/images/round.png) | ![Game over](docs/images/game-over.png) |

![Tablet, landscape](docs/images/tablet.png)

## Features

- **Best of 5:** first to 3 wins takes the match. Draws use up a round; after 5 rounds the higher score wins.
- **Clear results:** every round explains why it was won ("Rock beats Scissors") and is tracked by a marker with both a colour and a symbol.
- **Offline:** no internet permission and no login.
- **3 languages:** Indonesia, English, 中文. Starts in the phone's language (English if it is not one of these) and remembers your choice.
- **Phones and tablets:** one APK with layouts for portrait and landscape, in light and dark themes.
- **Keeps your match:** score and rounds survive rotation and language changes, and a restart can be undone.
- **Vector artwork:** the icon and hand illustrations stay sharp on every screen.

## Install

1. Download the APK from [Releases](https://github.com/mardiansyahgunting1314/kertas-batu-gunting/releases).
2. Open it on your phone or tablet and allow installing from this source when Android asks.

Requires Android 5.0 or newer.

## Tech

- Kotlin, XML layouts, View Binding, Material Components
- Min SDK 21, target SDK 34
- JUnit and Robolectric tests for the rules and the game screen
- `GameEngine.kt` holds the rules with no Android dependencies; `MainActivity.kt` renders them

## Build and test

Requires JDK 17 and the Android SDK (set `ANDROID_HOME`, or open the project in Android Studio).

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew assembleRelease   # signed with ~/.android/debug.keystore
```

## Credits

Made by [Mardiansyah Gunting](https://github.com/mardiansyahgunting1314). Open source, [MIT license](LICENSE).

Font: [Righteous](https://fonts.google.com/specimen/Righteous) by Astigmatic, SIL Open Font License 1.1.
