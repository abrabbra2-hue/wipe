# AutoWipe

A test app that factory-resets an Android phone after a set number of wrong
PIN, pattern or password attempts (5 by default).

**Only install this on a spare phone. If you test it fully, the phone will be erased.**

## Build it (Windows)

1. Install Android Studio from developer.android.com/studio.
2. Unzip this folder, then in Android Studio go to **File > Open** and pick the `AutoWipe` folder.
3. Wait for Gradle sync to finish. The first sync downloads Gradle 8.9 and the Android SDK.
   If it asks to create or upgrade the Gradle wrapper, say yes.
4. **Build > Build App Bundle(s) / APK(s) > Build APK(s)**. The APK is saved to
   `app/build/outputs/apk/debug/app-debug.apk`.

### Or build it on GitHub (no Android Studio)

Push this folder to a GitHub repo. The included workflow (`.github/workflows/build-apk.yml`)
builds the APK automatically. Open the **Actions** tab, select the latest run and download
**AutoWipe-debug-apk**.

## Install it on the test phone

- **With a USB cable (easiest):** on the phone, open Settings > About phone and tap
  *Build number* 7 times. Then go to Developer options and turn on *USB debugging*.
  Plug the phone in and press the green **Run ▶** button in Android Studio.
- **Without a cable:** copy `app-debug.apk` to the phone, open it, and allow
  "install unknown apps" when the phone asks.

## Test it safely

1. Set a PIN on the phone (Settings > Security > Screen lock).
2. Open AutoWipe, enter a limit, tap **Arm auto-wipe**, then tap **Activate** on the system screen.
3. Tap **Lock screen now**, enter a wrong PIN 1–2 times, then unlock with the right PIN.
   Reopen the app: you'll see the failed-attempt count. A successful unlock resets it to 0.
4. Full test: enter the wrong PIN until you reach the limit. The phone reboots and factory-resets.
   Android may warn you on the second-to-last attempt.

To turn it off, tap **Disarm**, or go to Settings > Security > Device admin apps and switch AutoWipe off.

## Notes

- Only PIN, pattern and password attempts count. Failed fingerprint or face attempts don't.
- After the wipe, Factory Reset Protection asks for the Google account that was on the phone.
  Know that account's password before you test.
- The wipe is done by Android itself (`DevicePolicyManager.setMaximumFailedPasswordsForWipe`),
  so it still works if the app is closed or force-stopped.
- If another device-admin app (for example a work email app) also sets a wipe limit, Android
  uses the strictest (lowest) one.
- Google Play Protect may warn about an unknown app that can erase the phone. That's expected for
  a sideloaded test build. Tap *More details > Install anyway*.
- Some brands (for example Samsung) also have a built-in auto factory reset option.
