# Masroof (مصروف)

Offline Android budget tracker. It reads CIB and Banque Misr SMS on the phone, counts spending
against a budget that resets on payday, and warns you before you go over.

## Build
Open this folder in Android Studio and press Run, or use Build > Build App Bundle(s) / APK(s) > Build APK(s).
Command line: `./gradlew assembleRelease` gives `app/build/outputs/apk/release/app-release.apk`
(signed with the debug key so it installs directly).

## Install on your phone
1. Copy the APK to the phone and open it; allow installing from that app if asked.
2. Open Masroof and tap "Allow SMS & notifications".
3. If Android greys out the SMS permission (Android 13+ blocks it for apps installed from a file):
   Settings > Apps > Masroof > ⋮ (top right) > Allow restricted settings, then try again.

## How it counts
- Spending: purchases, withdrawals, transfers out (Arabic and English messages).
- Not counted: money in (salary, refunds), payments to your credit card (so purchases aren't counted twice),
  OTP codes, declined transactions, and adverts.
- Tap any transaction to stop counting it, change its type or delete it. Use + for cash spending.
- Settings > Test a message: paste an SMS to see how it's read.

## Budget logic
- Period runs from the start date to the next payday (default 26th).
- Today's allowance = (period budget - spent before today) / days left including today.
- Alerts: at your warning level (default 80%) and 100% of today's allowance, and at 90% / 100% of the period.

No INTERNET permission: nothing leaves the phone.
