# DVA News Poster (Android)

DailyVibesAdda Android app for reading news and preparing news posters. Browse topics, search headlines, save stories, and read full articles inside the app. It includes English Wikinews and Hindi Press Information Bureau (PIB) releases. The app does not open Google News or publisher websites. Poster creation is available only in an admin session; poster text and photos are editable before sharing.

Wikinews coverage may be sparse. The Hindi सरकारी category contains government press releases, not general news reporting. DVA displays the article text available from each public API/feed; the available length varies by item.

## Fact-lock

Posters include full available article text, headline, source, attribution and reuse terms; Wikinews items also include the CC BY 2.5 license URL. Poster height grows to fit the complete text. PIB items are credited to the Press Information Bureau, Government of India.

## Admin-only poster access

Set a local admin passcode when building the app, for example `gradle assembleDebug -PADMIN_PASSCODE=your-passcode`. The passcode is not configured in the checked-in Gradle properties. Open **एडमिन** in the app header and enter the passcode to enable poster creation; logging out or restarting the app disables it. This local passcode is a basic app-level gate, not server-side authentication, and should not be treated as secure against someone who can inspect or modify the APK.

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

- The app requests INTERNET permission for Wikinews and PIB over HTTPS; cleartext traffic is blocked.
- No analytics or tracking SDKs are included.
- Photos are selected through the Android system picker; no broad storage permission is requested.
- Shared poster files use Android FileProvider.

## Local build

Open the project in Android Studio with Android SDK 34 installed, then build the `app` module's debug variant, or run `gradle assembleDebug` with Gradle 8.9 and Java 17.
