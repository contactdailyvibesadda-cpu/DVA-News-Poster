# DVA News Poster (Android)

DailyVibesAdda Android app for reading Hindi news and preparing news posters. Browse categories, search headlines, save stories, and tap a headline to read its available RSS description inside the app. No publisher page or external link is opened. RSS feeds may provide only an excerpt rather than the complete publisher article; displaying full articles requires an authorized full-text source. Members can register with email/password; verified admins use a separate role-checked login. Poster text and photos are editable before sharing; output is 9:16 (2160 × 3840) with DailyVibesAdda branding and disclaimer.

## Fact-lock

Poster text is limited to the fields shown in the app. Headlines, feed descriptions, source names and publish times come from the selected news feed; verify and edit the details before sharing.

## Member and admin accounts

The app uses Firebase Authentication for email/password accounts and Cloud Firestore for member profiles and roles. News browsing remains available without signing in. New members must verify their email before logging in; password reset and verification-email resend are available on the account screen.

1. Create a Firebase project, register an Android app with package name `com.dailyvibesadda.newsposter`, enable **Email/Password** in Authentication, set the password policy to at least 8 characters, and create a Cloud Firestore database.
2. Deploy the rules in `firestore.rules` to that project's Firestore database. They allow self-registration only as `member`; account holders cannot change their own role.
3. Configure `FIREBASE_API_KEY`, `FIREBASE_APP_ID`, and `FIREBASE_PROJECT_ID` in your local Gradle user properties (`~/.gradle/gradle.properties`) or as GitHub Actions secrets with those names. These are Firebase client configuration values, not admin credentials. The API key is included in the APK; restrict it to this Android app and the required Firebase APIs in Google Cloud.
4. Create an account in the app and verify its email. To grant the first admin, find that verified account's UID in Firebase Authentication and, as the project owner, change `members/<uid>`'s `role` field to `admin` in the Firestore console. Do not add an admin password or role-setting control to the client.
5. Build and install the app. Admin login checks the protected Firestore role and opens the admin screen; member login returns to the news dashboard.

The project has no Firebase project configuration by default, so account actions stay disabled until all three project values are supplied. If a temporary Firestore failure interrupts registration, sign in with the name entered on the account screen to retry member-profile creation. Do not commit Firebase service-account keys or other server credentials.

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

- The app requests INTERNET permission for public RSS feeds and Firebase services, uses HTTPS, and blocks cleartext traffic.
- Firebase Authentication handles credentials; Firestore rules prevent member accounts from granting themselves admin access. Only the Firebase project owner can promote an admin.
- No analytics or tracking SDKs are included.
- Photos are selected through the Android system picker; no broad storage permission is requested.
- Shared poster files use Android FileProvider.

## Local build

Open the project in Android Studio with Android SDK 34 installed, then build the `app` module's debug variant, or run `gradle assembleDebug` with Gradle 8.9 and Java 17.
