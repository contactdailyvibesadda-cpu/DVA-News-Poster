# DVA News Poster (Android)

DailyVibesAdda Android app for reading Hindi news and preparing news posters. Browse categories, search headlines, save stories, and tap a headline to view its summary, publisher and date, share the story, open the original report, or create a poster. Poster text and photos are editable before sharing; output is 9:16 (2160 × 3840) with DailyVibesAdda branding and disclaimer.

## Fact-lock

Poster text is limited to the fields shown in the app. Headlines, summaries, source names and publish times come from the selected news feed; verify and edit the details against the original article before sharing.

## Build an APK on GitHub (no private signing key required)

1. Create or open your GitHub repository.
2. Upload the **contents of this ZIP** to the repository root (so `settings.gradle.kts`, `app/` and `.github/` are at the top level, not inside an extra nested folder).
3. Open the repository's **Actions** tab and enable GitHub Actions if prompted.
4. The workflow named **Build debug APK** starts automatically after a push. You can also select it and choose **Run workflow**.
5. Open the completed workflow run, scroll to **Artifacts**, and download `DVA-News-Poster-debug-APK`.
6. Extract the downloaded artifact ZIP. Install `app-debug.apk` on your Android device. Android may ask you to allow installation from that source.

The debug APK is automatically signed with Android's debug certificate. This is suitable for testing and personal installation; it is not a Play Store release signature. A private release key is not needed for this workflow.

## Optional poster owner credit

`OWNER_NAME` in `gradle.properties` is blank by default, so no owner placeholder is printed on the poster. Set it only if you want to add a custom owner credit. Do not put signing passwords or private keys in this repository.

## Security notes

- The app requests INTERNET permission for public RSS feeds and uses HTTPS; cleartext traffic is blocked.
- No analytics or tracking SDKs are included.
- Photos are selected through the Android system picker; no broad storage permission is requested.
- Shared poster files use Android FileProvider.

## Local build

Open the project in Android Studio with Android SDK 34 installed, then build the `app` module's debug variant, or run `gradle assembleDebug` with Gradle 8.9 and Java 17.
