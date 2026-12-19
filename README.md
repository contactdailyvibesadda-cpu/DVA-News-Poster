# DVA News Poster (Android)

DailyVibesAdda Android app for reading Hindi news and preparing news posters. Browse categories, search headlines, save stories, and tap a headline to view its summary and the publisher's full report inside the app. Each category fetches its own headlines when selected; the refresh button reloads the selected category. Posters are available only after an authorized admin signs in.

## Fact-lock

Headlines and summaries come from public RSS feeds. Full reports are rendered from the original publisher's webpage in the in-app browser, not copied or republished; some publishers may block embedded viewing or require a subscription. Poster text is limited to the fields shown in the app. Verify and edit details against the original article before sharing.

## Admin poster access

Poster creation requires a Firebase Authentication email/password account whose email is listed in `ADMIN_EMAILS` in `gradle.properties`. Enable Email/Password sign-in in the Firebase console and create the admin account there. To sign in within the app, open **जानकारी → Admin प्रवेश**; after signing in, the poster button appears on news details. Signing out hides it again.

Set the Firebase project's Web API key as the `FIREBASE_API_KEY` Gradle property or environment variable when building. For GitHub Actions builds, add it as the repository Actions secret `FIREBASE_API_KEY`. The default admin email is `contactdailyvibesadda@gmail.com`; edit `ADMIN_EMAILS` to change it. The email allowlist is compiled into the app and is intended as an app UI gate for this local poster feature, not as server-side authorization against a modified client.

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
- Admin credentials are sent to Firebase Authentication over HTTPS and are not stored by the app.
- No analytics or tracking SDKs are included.
- Photos are selected through the Android system picker; no broad storage permission is requested.
- Shared poster files use Android FileProvider.

## Local build

Open the project in Android Studio with Android SDK 34 installed, then build the `app` module's debug variant, or run `gradle assembleDebug` with Gradle 8.9 and Java 17.
