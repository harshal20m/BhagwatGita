<p align="center"><img src="metadata/screenshots/logo.png" width="120" alt="Bhagavad Gita app logo: a peacock feather and a flute"></p>

# Bhagavad Gita · भगवद गीता

All 701 verses of the Bhagavad Gita in **Hindi and English**, on your phone. Reading works fully offline. Read verse by verse with word meanings and explanations, or recite only the shlokas from a book that turns its pages.

**[⬇ Download the latest APK](https://github.com/harshal20m/BhagwatGita/releases/latest)** · Android 8.0 or newer · free, no account

---

## 📸 Screenshots

| Home | Your journey | Chapter | Verse |
| :---: | :---: | :---: | :---: |
| ![Home](metadata/screenshots/home.png) | ![Chapters as stops on a path](metadata/screenshots/path.png) | ![Chapter](metadata/screenshots/chapter.png) | ![Verse](metadata/screenshots/verse.png) |

| Recite mode | Bookmarks | Logos and widgets | Night, Krishna theme |
| :---: | :---: | :---: | :---: |
| ![Recite mode](metadata/screenshots/recite.png) | ![Bookmarks](metadata/screenshots/bookmarks.png) | ![Choosing a logo and widgets](metadata/screenshots/looks.png) | ![Home at night in English](metadata/screenshots/night.png) |

### Six widgets for the home screen

![Three verse widgets and three life widgets](metadata/screenshots/widgets.png)

### Four logos to choose from

<p align="center"><img src="metadata/screenshots/logos.png" width="540" alt="Feather, chariot, wheel and Krishna logos"></p>

---

## ✨ Features

### 📖 Reading
- **Everything in Hindi and English**: translation, word meanings, explanations and chapter summaries
- **Recite mode (श्लोक पाठ)**: only the shlokas, on paper pages that turn like a book, with the traditional opening and closing lines
- **Your journey**: the 18 chapters are stops on a path, and the app remembers where you are
- **Reading streak** and a **daily reminder** to keep going
- Bookmarks, search in all verses, adjustable text size, focus mode and automatic next verse

### 🎨 Make it yours
- **6 colour themes**, each with its own painted landscape; the sky follows the time of day
- Light and dark mode
- **4 app logos**: feather, chariot, wheel or Krishna

### 📱 Widgets
- **Verse of the day** in three looks: sunrise, book page or feather tile. Tap it to open the verse, save it with the heart, or get a new one
- **Life journey** in three looks: the path of the sun, the chariot's road or the wheel of time

Choose logo and widgets in the app under **Profile → Home screen**.

### 🧘 Profile
- **Life indicator**: your days, months and years as dots
- **Rashi** from your birth details or your name

Your bookmarks, progress and profile stay on your phone. The app uses the internet only for updates: about once a day it asks GitHub for a newer version, and it downloads one only when you tap Update.

---

## 🛠 Tech stack

- **Kotlin** and [Jetpack Compose](https://developer.android.com/jetpack/compose), with scenes, logos and widgets drawn in code
- [Hilt](https://developer.android.com/training/dependency-injection/hilt-android), [Room](https://developer.android.com/training/data-storage/room), [DataStore](https://developer.android.com/topic/libraries/architecture/datastore), [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager), Coroutines and Flow
- [Jetpack Glance](https://developer.android.com/develop/ui/compose/glance) for the widgets

## 🚀 Build it yourself

You need a recent Android Studio and a **JDK 17** (Gradle looks for it, see `gradle/gradle-daemon-jvm.properties`).

```bash
git clone https://github.com/harshal20m/BhagwatGita.git
cd BhagwatGita
./gradlew :app:assembleDebug
```

Or open the folder in Android Studio and run the `app` module.

## 🤝 Contributing

Found a mistake in a verse, or have an idea? Please open an issue or a pull request.

## 📜 License

The app is licensed under the MIT License. The Hindi explanations are based on "Bhagavad Gita with life lessons" (Apache 2.0), see [`app/licenses/hindi-content.md`](app/licenses/hindi-content.md). The font Baloo 2 is under the [SIL Open Font License](app/licenses/Baloo2-OFL.txt).

## 🙏 Acknowledgments

Inspired by the timeless wisdom of the **Bhagavad Gita**. Built with ❤️ for seekers of truth.
