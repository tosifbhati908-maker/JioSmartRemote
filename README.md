# Jio Smart Remote — Bluetooth HID test build (v0.1)

This is the first compatibility milestone, not the finished all-in-one remote. It tests whether the Android handset can register as a Bluetooth HID keyboard/mouse and whether the Jio set-top box accepts it as a host.

## Important limitations
- The exact Jio AirFiber STB model is not yet known. Jio documents pairing Bluetooth accessories at **Settings → Remote and Bluetooth → Add Bluetooth Accessories**, but this does not guarantee every HID device/report layout will be accepted.
- Android exposes `BluetoothHidDevice` from API 28. Actual profile support depends on the handset's Bluetooth stack/firmware. The app log and callback are the proof; a successful `registerApp()` return value alone is not proof.
- HID registration is automatically removed when the app is no longer foreground, per Android API behavior. Keep the app open during this test.
- This prototype includes basic relative mouse movement, left click, and two keyboard test keys. It does not yet implement the full polished remote, Hindi Unicode injection, voice typing, app launching, gyroscope air-mouse, or complete navigation mappings.

## Build APK
Requires JDK 17 or 21, Android SDK Platform 35, Android Build Tools, and Gradle 8.9 (or a compatible Gradle 8.x installation).

From the project folder:

```bash
gradle --version
gradle assembleDebug
```

APK output:

`app/build/outputs/apk/debug/app-debug.apk`

Install using Android Studio, or copy the APK to the phone and install it. If using ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Test procedure
1. Turn Bluetooth ON on the Poco X6 Pro.
2. Install and open the app. Grant the Nearby devices/Bluetooth permission.
3. Wait for **HID profile available**. Tap **REGISTER HID DEVICE**.
4. Wait for the callback log **HID app registration: SUCCESS**.
5. On the Jio STB, open **Settings → Remote and Bluetooth → Add Bluetooth Accessories**.
6. Look for **Jio Smart Remote**, select it, and pair.
7. Keep this app in the foreground. Once connected, test **MOVE CURSOR RIGHT**, **MOVE CURSOR LEFT**, **SEND TEST MOUSE CLICK**, and **SEND TEST KEY: ENTER**.
8. Report the exact status/log and whether a cursor or text response appeared on TV.

## Interpret results
- **HID profile unavailable / proxy never arrives:** handset firmware/API does not expose the HID Device role to this app; investigate a different supported transport before building the full remote.
- **HID app registration failed:** capture the log and Android version/MIUI or HyperOS build; do not assume pairing will work.
- **Registered, but phone not visible on STB:** advertising/discovery/host compatibility issue.
- **Paired but no cursor or key response:** report descriptor or STB input compatibility issue.
- **Cursor and key work:** proceed to full remote UI and controls.

## Jio pairing reference
https://www.jio.com/help/faq/jiofiber/set-top-box/device-accessories/how-to-connect-bluetooth-device-with-your-jio-set-top-box/

## Android API reference
https://developer.android.com/reference/android/bluetooth/BluetoothHidDevice
