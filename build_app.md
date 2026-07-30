# Building and installing RiseUp on a phone

This app has no Play Store listing - you build it from source and install it directly
("sideload"). Two paths below: Android Studio (easiest, recommended) or command line only.

Before either path, point the app at your Pi: open
`app/src/main/java/com/loris/riseup/AlarmCenter.java` and set `ServerIP` (line ~30) to your
Raspberry Pi's LAN IP. There's no in-app settings screen, so this has to be done before building.
Your phone and the Pi must be on the same LAN when you use the app.

## Option A: Android Studio (recommended)

1. Install [Android Studio](https://developer.android.com/studio).
2. `File > Open` and select the `RiseUp2` project folder. Let it sync - Android Studio will
   prompt to install any missing SDK components (it targets `compileSdk 29`, `build-tools 29.0.3`).
3. On your phone: **Settings > About phone**, tap "Build number" 7 times to unlock Developer
   Options, then **Settings > System > Developer options** and enable **USB debugging**.
4. Connect the phone by USB. Accept the "Allow USB debugging?" prompt on the phone (tick
   "always allow from this computer" so you don't need to repeat this).
5. Your phone should now appear in Android Studio's device dropdown (top toolbar). Select it
   and click **Run ▶**. Studio builds, installs, and launches the app on the phone in one step.

## Option B: Command line only

Requirements:
- A JDK the Gradle 6.1.1 wrapper accepts - **Java 8 through 13**. A modern default JDK (17+)
  will fail with `Could not initialize class org.codehaus.groovy.reflection.ReflectionCache`.
  Point `JAVA_HOME` at a compatible JDK for every command below, e.g.:
  ```bash
  export JAVA_HOME=/path/to/jdk-11-or-8
  ```
- Android SDK platform-tools + build-tools 29.0.3 (installed automatically if you've ever run
  Android Studio once; otherwise install via `sdkmanager` from the
  [command-line tools package](https://developer.android.com/studio#command-line-tools-only)).

Steps:
1. Enable Developer Options + USB debugging on the phone (see Option A, step 3) and connect it
   by USB.
2. Confirm the phone is visible:
   ```bash
   adb devices
   ```
   It should list your device as `device` (not `unauthorized` - if so, check the phone screen
   for the debugging prompt and accept it).
3. Build the debug APK from the project root:
   ```bash
   JAVA_HOME=/path/to/jdk-11-or-8 ./gradlew assembleDebug
   ```
   The APK lands at `app/build/outputs/apk/debug/app-debug.apk`.
4. Install it:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
5. Launch "RiseUp" from the phone's app drawer.

### Reinstalling after a code change

Repeat steps 3-4 (`assembleDebug` then `adb install -r`). `-r` reinstalls over the existing
app and keeps it simple - no need to uninstall first.

### If you'd rather not use adb/USB at all

Copy `app-debug.apk` to the phone any way you like (email, cloud drive, USB file transfer) and
tap it in a file manager to install. Android will prompt to allow installs from that particular
source app the first time - approve it, then confirm the install. This skips Developer Options
entirely, but you'll need to manually re-copy and reinstall the APK after every change instead
of a single `adb install`.
