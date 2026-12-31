# Releasing

Publish only after the owner has said yes to that release. Installing on the owner's phone is a separate question.

1. Raise `versionCode` (always) and `versionName` in `app/build.gradle.kts`. The About card shows `versionName`.
2. `./gradlew :app:assembleRelease :app:testDebugUnitTest :app:lintDebug --parallel`. Without a key the result is `app/build/outputs/apk/release/app-release-unsigned.apk`.
3. On an emulator: sign copies of the last public APK and the new one with the debug key, install the old one, save a
   bookmark, install the new one with `install -r`. The bookmark and the reading place must still be there.
4. Copy the unsigned APK to `release/<version>/unsigned.apk`. The owner double-clicks `tools/sign-release.cmd`, picks the key
   file and types the password. The script refuses any key other than the one of 2.3.0, because Android would refuse the update.
5. Commit, tag `v<version>`, push, and make a GitHub release with `BhagwatGita_v<version>.apk`, like 2.2.0.

The owner chose a new key for 2.3.0 (certificate SHA-256 `d5db9e4c…a8692`). Phones with 2.2.0 or older have to uninstall the app
once, which erases bookmarks and progress. From 2.3.0 on the key must not change again.

Android Studio's Build > Generate Signed App works too and writes `app/release/app-release.apk`. Check its certificate
(`apksigner verify --print-certs`) against the one in `tools/sign-release.ps1` before it is published.

Instead of step 4 the owner can also keep `~/.keystores/bhagwatgita/signing.properties` (`storeFile`, `storePassword`, `keyAlias`,
`keyPassword`); Gradle then signs by itself. Never print, copy or commit the key or its passwords.
For the Play Store use `bundleRelease`, and first clear the rights to the Hindi texts (`app/licenses/hindi-content.md`).

| Version | Code | Date | Where |
|---|---|---|---|
| 2.2.0 | 1 | 2026-04-17 | GitHub |
| 2.3.0 | 2 | 2026-12-31 | GitHub, new key |
| 2.3.1 | 3 | 2026-12-31 | GitHub |
