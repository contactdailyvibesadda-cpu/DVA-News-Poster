# DVA News Poster (Android)

DailyVibesAdda Android app for preparing Hindi news posters. It fetches headlines, summaries, publish times and sources from public HTTPS RSS feeds, adds available article metadata as extra detail, lets you edit the headline and key points, optionally add your own photo, and renders a 9:16 poster (2160 × 3840) with DailyVibesAdda branding, copyright footer and disclaimer. You can open the original report, share the poster to another app or save it to Pictures/DailyVibesAdda.

## Fact-lock

Poster text is limited to the fields shown in the app. No dates, places, numbers or quotes are automatically added. Verify and edit all text against the source article before sharing.

## Build an APK on GitHub (no private signing key required)

1. Create or open your GitHub repository.
2. Upload the **contents of this ZIP** to the repository root (so `settings.gradle.kts`, `app/` and `.github/` are at the top level, not inside an extra nested folder).
3. Open the repository's **Actions** tab and enable GitHub Actions if prompted.
4. The workflow named **Build debug APK** starts automatically after a push. You can also select it and choose **Run workflow**.
5. Open the completed workflow run, scroll to **Artifacts**, and download `DVA-News-Poster-debug-APK`.
6. Extract the downloaded artifact ZIP. Install `app-debug.apk` on your Android device. Android may ask you to allow installation from that source.

The debug APK is automatically signed with Android's debug certificate. This is suitable for testing and personal installation; it is not a Play Store release signature. A private release key is not needed for this workflow.

## Optional app owner setting

Edit `gradle.properties` and replace `OWNER_NAME=YOUR NAME HERE` with the legal owner name you want displayed in the app. Do not put signing passwords or private keys in this repository.

## Security notes

- The app requests INTERNET permission for public RSS feeds and uses HTTPS; cleartext traffic is blocked.
- No analytics or tracking SDKs are included.
- Photos are selected through the Android system picker; no broad storage permission is requested.
- Shared poster files use Android FileProvider.

## Local build

Open the project in Android Studio with Android SDK 34 installed, then build the `app` module's debug variant, or run `gradle assembleDebug` with Gradle 8.9 and Java 17.
