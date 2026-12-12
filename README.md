# DevPulse

DevPulse is a local-first RSS and Atom reader built with Kotlin Multiplatform and Compose Multiplatform. Follow the sources you care about, search across articles, and save what you want to read later. No account required.

**[Get DevPulse for Android on Google Play](https://play.google.com/store/apps/details?id=dev.shounakmulay.devpulse)**

## Available on Android

- Discover feeds, add them by URL, or import subscriptions from an OPML file.
- Read articles in a focused reader, track unread items, and save bookmarks.
- Search your articles and get new posts through periodic background refresh.
- Browse in a single pane on phones or side by side on larger screens.

## Roadmap

Android is the released platform. iOS and desktop are planned, along with tools for capturing notes and snippets.

## Build locally

Use JDK 21 and install the Android SDK and NDK versions declared in [`gradle/libs.versions.toml`](gradle/libs.versions.toml). The default build uses the staging flavor.

1. Register `dev.shounakmulay.devpulse.staging` in your Firebase project.
2. Save its `google-services.json` to `androidApp/src/staging/`. Keep the file out of version control.
3. Build the debug APK:

   ```sh
   ./gradlew :androidApp:assembleStagingDebug \
     -Pdevpulse.firebase.staging.projectId=YOUR_FIREBASE_PROJECT_ID
   ```

Run `./gradlew qualityQuick` for formatting checks and static analysis. See [CONTRIBUTING.md](CONTRIBUTING.md) for more on Firebase, CI, and choosing the right checks.

## License

[Apache License 2.0](LICENSE)
