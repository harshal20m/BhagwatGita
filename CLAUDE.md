# Bhagavad Gita app

Offline Android app with all 701 verses in Hindi and English. Kotlin, Jetpack Compose, Hilt, Room, DataStore,
WorkManager and Glance widgets; one module, `app`, package `com.gitaapp` (debug builds: `com.gitaapp.debug`).

## Build

Runs on JDK 17: Kotlin 2.0 and KSP fail on the Java 25 inside Android Studio ("IllegalArgumentException: 25.0.4.1").
`gradle/gradle-daemon-jvm.properties` makes Gradle use 17 in the terminal and in Android Studio, also for "Generate Signed
App"; it has to be installed (here `~/.jdks/jbr-17.0.14`). Keep that file until Kotlin is updated.

```
export JAVA_HOME="$HOME/.jdks/jbr-17.0.14"
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

On the owner's phone only update the app: never uninstall it or clear its data. Tests and automated taps belong on an
emulator.

## Look

The owner found a plain Material 3 list layout "too basic", then asked for all three proposed directions at once, and
for the animated pill navigation bar. Keep these together:

- **Journey**: the painted battlefield on Home and the 18 chapters as stops on a path. `ui/components/SceneArt.kt`,
  colours in `ui/theme/Scene.kt`. Every theme has its own landscape. The sky follows the time of day; dark mode is night.
- **Daily challenge**: reading streak, and raised buttons that sink when pressed. `ui/components/Chunky.kt`.
- **Colour tiles**: `TileCard` with `tileColor(i)`. Text on tiles and on `Scene.vivid` is always `Ink`, also in dark mode.
- **Recite mode**: only the shlokas, on paper pages that turn like a book. `ui/screens/recite/`, page filling and the
  traditional opening and closing lines in `data/model/Recitation.kt`. It keeps its own place (`recite_place`), counts for
  the streak and never moves the reading progress. The screen stays on.
- **Pill bar**: `ui/components/PillNavBar.kt`. It floats, so a main tab ends its scrolling content with `pillNavSpace()`.

- **Logos and widget looks**: the owner liked every proposal, so people choose: 4 logos, 3 looks for the verse widget, 3 for
  the life widget (Profile > Home screen, `ui/screens/profile/LooksCard.kt`). Start: Feather, Sunrise, Sun path.

Baloo 2 is for titles, shlokas and buttons, Noto Sans for longer text, Noto Serif italic only for transliteration.
Chapter and Verse have a dark top in every theme; `GitaApp` in `GitaActivity.kt` sets the status bar icons to match.

## Logos and widgets

- Every logo is an `activity-alias` of `GitaActivity`, see `ui/components/AppLogo.kt`. The first one must keep the name
  `.MainActivity`: it's the entry of all versions so far, and with another name the icon leaves people's home screens.
- Android closes an app when the alias it was opened with is switched off. So the switch waits for `onStop`.
- `widget/WidgetArt.kt` draws the widgets as one picture; Glance only adds the buttons. Text there shrinks before it is cut.
  Look at every look with long verses (11.26, 11.15), small sizes, night and `font_scale 1.5` after a change.
- `GitaApplication` redraws the widgets whenever `widgetSettings` in DataStore changes. The names of the enums in
  `data/model/Looks.kt` are stored there, so don't rename them.
- `drawable*-nodpi/widget_preview_*.webp` are what the phone's widget list shows: the two starting looks, in both languages.

## Updates

- `update/`: `UpdateWorker` asks GitHub once a day, `AppUpdater` downloads and opens Android's installer, `UpdateCard` shows it on
  Home and Profile. This is the only use of the internet; keep the README's privacy text true.
- Versions before 2.3.2 have no update check, so their users install 2.3.2 by hand.

## Data

- The verse texts carry leftovers from their source. Always show them through the functions in `data/model/VerseText.kt`;
  `VerseTextTest` checks all 701 verses.
- `word_meanings` holds the word list and then the English commentary. The field called `commentary` is the Hindi translation.
- Everything else in Hindi (explanations, word meanings, chapter summaries and name meanings) is in `assets/hindi/<chapter>.json`,
  read by `HindiContent`. It stays out of the database, so fixing a text needs no migration. `HindiChapterTest` checks that all
  701 verses have it without English in between. Sources and licence: `app/licenses/hindi-content.md`.
- Don't add the Hindi commentaries of Mukundananda, Chinmayananda or Ramsukhdas found on Kaggle: their use is not cleared.
- The streak counts days on which a verse was opened (`reading_days` in DataStore). Rules and tests: `ReadingStreak.kt`.
- The splash screen stays until language and theme have loaded, so the app never opens in the wrong ones.

## Conventions

- Every text goes into `values/strings.xml` and `values-hi/strings.xml`. Hindi is the default language.
- Sheets and dialogs take their language from the activity, not from `LocalContext`; `useLanguage` in `GitaActivity.kt` sets it.
- Bookmarks and progress belong to the user. `core/di/AppModules.kt` still has `fallbackToDestructiveMigration()`, which
  would erase them: before raising the database version, write a real migration and remove that line.
- Releases: `docs/RELEASING.md`. The owner signs with the key of 2.3.0, never the older one of 2.2.0 (`tools/sign-release.cmd`); Claude never handles the password.
- `settings.gradle.kts` pins R8 8.5.51, because the one in Android Gradle plugin 8.5.2 fails release builds at random.
