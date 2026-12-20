# Build APK with GitHub Actions

1. Upload the contents of this project folder to a new GitHub repository (main branch).
2. Open the repository's Actions tab.
3. Select `Build Android APK` and press `Run workflow` (or push to `main`).
4. Open the completed workflow run and download the `manahel-istikhara-apk` artifact.
5. Extract the downloaded ZIP to get the APK.

The workflow uses Java 8, Gradle 6.1.1, Android Gradle Plugin 4.0.2 and Android SDK 30.
The generated release APK is unsigned. Signing can be added later with GitHub Secrets and the user's keystore.
