# ISO Game Launcher

A small, unbranded Android launcher for ISO files you provide. It does not include game files, firmware, or an emulator. A compatible emulator must already be installed and support opening ISO files from another app.

## Use

1. Build and install the Android app.
2. Tap **Choose ISO** and select an `.iso` file from device storage.
3. Tap **Open with emulator** and select an installed compatible emulator.

The app requests access to the selected document through Android's system file picker and passes its URI to the selected app. Emulator support for this handoff varies; this app does not emulate or convert ISO files.

## DroidSX2

DroidSX2's current Android manifest does not advertise an external ISO-open intent, so it will not appear in this app's **Open with emulator** chooser. To use it, place the ISO somewhere DroidSX2 can access and open the file from within DroidSX2.

## Build

Open the project in Android Studio with Android SDK 35 installed, then build the `app` module. The app uses the Android Gradle Plugin and Kotlin.

The release build is unsigned by default. To install or distribute it, sign it in Android Studio using your own keystore. Keep the keystore and its passwords private; do not commit them to this repository.
