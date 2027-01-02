# Masroof (مصروف)

Offline Android budget tracker. It reads CIB and Banque Misr SMS on the phone, counts spending
against a budget that resets on payday, and warns you before you go over.

## Build
Open this folder in Android Studio and press Run, or use Build > Build App Bundle(s) / APK(s) > Build APK(s).
Tests: `./gradlew testDebugUnitTest`

Command line: `./gradlew assembleRelease` gives `app/build/outputs/apk/release/app-release.apk`
(signed with the debug key so it installs directly).

## Install on your phone
1. Copy the APK to the phone and open it; allow installing from that app if asked.
2. Open Masroof and tap "Allow SMS & notifications".
3. If Android greys out the SMS permission (Android 13+ blocks it for apps installed from a file):
   Settings > Apps > Masroof > ⋮ (top right) > Allow restricted settings, then try again.

## Updates on your phone (Firebase App Distribution)
Each merge to `main` sends a new build to the `testers` group, managed in the Firebase console under App Distribution > Testers & Groups. To send another branch: Actions > Build APK > Run workflow.
Firebase only delivers the APK; the app itself doesn't include Firebase.

It needs these repository secrets (Settings > Secrets and variables > Actions). Never commit them: this repository is public.

| Secret | Value |
|---|---|
| `FIREBASE_APP_ID` | App ID from Firebase project settings, for the Android app `com.masroof.app` |
| `FIREBASE_SERVICE_ACCOUNT` | JSON key of a service account with the Firebase App Distribution Admin role |
| `KEYSTORE_BASE64` | The signing keystore, base64 encoded |
| `KEYSTORE_PASSWORD` | Keystore password (the key must use the same one) |
| `KEY_ALIAS` | Key name inside the keystore |

Keep a backup of the keystore. If it's lost, phones can't update without uninstalling, which erases the app's data.

## How it counts
- Spending: purchases, withdrawals, transfers out (Arabic and English messages).
- Not counted: money in (salary, refunds), payments to your credit card (so purchases aren't counted twice),
  OTP codes, declined transactions, and adverts.
- Tap any transaction to stop counting it, change its type or delete it. Use Add expense for cash spending, with a calculator for sums like 85 × 2.
- Deleted transactions stay deleted. Settings > Re-read this period's messages brings them back.
- Settings > Test a message: paste an SMS to see how it's read.

## Budgets and categories
- Each expense gets a category from its merchant name or your note (English and Arabic).
- Tap a transaction to change it. By default your choice is remembered for that merchant.
- Settings > Category limits: set a limit per budget period; you're warned at 80% and when you go over.

## Cards
Spending per card, using the last four digits in your bank's messages. Messages without them are grouped under the bank's name.
The dot on each transaction shows its card.

## Home screen widgets
Four sizes: quick add (2×1), slim bar (4×1), today ring (2×2) and budget card (4×2). Long-press the home screen > Widgets > Masroof.
Tap the eye, or use Settings > Privacy, to hide the amounts on all of them.
They update after each message or entry, and within about half an hour of a new day.

## Lock
Settings > Privacy > Lock Masroof asks for your fingerprint, face or phone PIN when the app opens, and again after 30 seconds away.
Adding cash from a widget still works while it's locked, without showing what's left. Widgets and notifications still show amounts.

## Budget logic
- Period runs from the start date to the next payday (default 26th).
- Today's allowance = (period budget - spent before today) / days left including today.
- Alerts: at your warning level (default 80%) and 100% of today's allowance, and at 90% / 100% of the period.

No INTERNET permission: nothing leaves the phone.
