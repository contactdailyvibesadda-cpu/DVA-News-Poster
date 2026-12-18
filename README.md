# DVA News Poster (Android)

Fetches Hindi headlines (Bollywood, cricket, politics, tech, sports, business, inspiring, viral) from public
HTTPS RSS, lets you edit headline / key points / source, optionally add your own photo, and renders a
9:16 poster (2160x3840) with the DVA logo, DailyVibesAdda branding, copyright footer and your Section 52(1)(b)
disclaimer. Share straight to Instagram Edits (or any app) or save to Pictures/DailyVibesAdda.

## Fact-lock
Poster text = only what you see in the fields. Nothing is auto-added: no dates, places, numbers or quotes.
Edit the text to match the source article before sharing.

## One-time setup
1. Edit `gradle.properties` -> `OWNER_NAME=` your full legal name. Edit `LICENSE` the same way.
2. Create your private signing key (keep the .jks and passwords safe, never share them):
   keytool -genkeypair -v -keystore dva.jks -alias dva -keyalg RSA -keysize 4096 -validity 10000
3. Push this folder to a PRIVATE GitHub repo. Add repo Secrets: KEYSTORE_BASE64 (`base64 -w0 dva.jks`),
   KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD.
4. Actions -> "Build signed APK" -> Run workflow -> download the APK artifact -> install on your phone.
   (Or open the folder in Android Studio and Build > Generate Signed Bundle/APK.)

## Security built in
- Only INTERNET permission; HTTPS only (cleartext blocked); no backups; no analytics/trackers/third-party libs.
- Poster shared through a private FileProvider (cache only, old files auto-deleted); photos via system picker (no storage permission).
- Release APK is R8-obfuscated/shrunk and signed with YOUR key; secrets only via CI environment, never in code.
- Copyright: proprietary LICENSE, headers in every source file, in-app About, and © line on every poster.
Note: no app is unhackable, and copyright is automatic in India on creation; you can optionally register it with the Copyright Office.
