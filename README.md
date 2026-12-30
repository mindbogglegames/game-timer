# Game Timer

A one-player turn timer for board games, for Wear OS 5 and later. Made for the Xiaomi Watch 2.

- Tap anywhere to start your turn, and tap again to stop it. The next tap starts a new turn from zero.
- The time counts up. At the target the watch buzzes three times, and the time over is shown in red.
- **Resume** carries on with a turn you stopped by mistake.
- **Target** sets the time per turn, from 0:15 to 60:00.
- The screen stays on for as long as the app is open, so close it when the game is over.

## Build

Needs JDK 21 and the Android SDK.

    ./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk
    ./gradlew testDebugUnitTest   # tests, and pictures of each screen in app/build/screenshots

The APK is signed with the test key in `app/debug.keystore`. A store release needs a private key.

## Install on the watch

1. On the watch, open Settings > System > About and tap the build number seven times.
   The menu names can differ a little on Xiaomi watches.
2. In Settings > Developer options, turn on **ADB debugging** and **Wireless debugging**.
3. With the computer on the same Wi-Fi, choose **Pair new device** on the watch, then run:

       adb pair <ip:port shown with the pairing code>
       adb connect <ip:port shown under Wireless debugging>
       adb install -r app-release.apk
