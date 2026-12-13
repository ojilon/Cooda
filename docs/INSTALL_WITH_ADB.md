# Install a debug APK with ADB

This guide installs the locally built debug APK on an Android device using Android Debug Bridge (ADB).

## Requirements

- Android SDK **Platform-Tools** installed (`adb` is included).
- USB debugging enabled on the Android device, or an ADB connection over Wi-Fi.
- The device connected and authorized for debugging. When prompted on the device, accept the computer's RSA key.

## Build and install over USB

From the repository root, build the debug APK:

```powershell
gradle assembleDebug
```

This uses the installed Gradle distribution. It does not invoke `gradlew` or download the wrapper distribution.

Connect the device by USB, then check that ADB sees it:

```powershell
adb devices
```

The device should appear with the status `device`. Install or update the app:

```powershell
$apk = Get-ChildItem .\app\build\outputs\apk\debug\Cooda-*-debug.apk | Select-Object -First 1
adb install -r $apk.FullName
```

The default debug filename includes the base version and `dev` suffix (for example,
`Cooda-0.1.0-dev-debug.apk`). You can choose a different filename suffix when building with
`-PapkSuffix=staging`.

The `-r` option reinstalls the app while preserving its data. Start CodeOps Studio from the device launcher, or launch it from the command line:

```powershell
adb shell monkey -p com.eup.codeopsstudio 1
```

## Install over Wi-Fi (optional)

For Android versions that support wireless debugging, enable **Wireless debugging** in Developer options and pair/connect using the device's displayed instructions. Once paired and connected, use the same `adb install -r` command above.

## Troubleshooting

- If `adb devices` reports `unauthorized`, unlock the device and accept the USB debugging prompt. You can also revoke USB debugging authorizations in Developer options and reconnect.
- If no device appears, try another USB cable/port and confirm the device's USB mode allows data transfer.
- If installation reports `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the installed app was signed with a different key. Uninstalling first can resolve this, but removes its app data:

  ```powershell
  adb uninstall com.eup.codeopsstudio
  $apk = Get-ChildItem .\app\build\outputs\apk\debug\Cooda-*-debug.apk | Select-Object -First 1
  adb install $apk.FullName
  ```
