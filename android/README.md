# DayBook Android pilot

Use fictional test data only. The pilot runs on Android 11 or newer with a screen lock enabled. It stores the profile and up to 30 daily readings per log on the device. Removing the app erases the local history.

## Build and test

Use JDK 17 and the Android SDK with platform 36 installed. Set `ANDROID_HOME` to the SDK directory. Run these commands from `android/`.

```sh
./gradlew :connect:testDebugUnitTest :connect:lintDebug :connect:assembleDebug
```

Install `connect/build/outputs/apk/debug/connect-debug.apk` on a test device. The default build supports manual logs, the offline demo, SimpleFIN and bunq. To enable the gateway-backed sandbox options, supply the hostname of your configured [sandbox service](../README.md#sandbox-configuration).

```sh
./gradlew :connect:assembleRelease -PstarlingSandboxHost=your-sandbox.example.org
```

The release variant uses the local debug signing identity for pilot testing. Keep provider secrets on the server. Only the gateway hostname is compiled into the app.

## Try a local log

1. Confirm the suggested device region or tap **Change**. The country picker uses Android’s country list and needs no GPS access.
2. Create a local profile and unlock with your device credentials.
3. On **Choose a bank**, switch the bank country independently of the profile. Search the offline shortlist or choose **Other bank**.
4. For India, try the synthetic IFSC `HDFC0ABC123`. The prefix suggests a bank. The app checks the format without verifying the branch. Other optional fields include UK sort codes, US routing numbers, Australian BSB, Canadian transit and institution digits and SWIFT/BIC.
5. Choose **Save bank → Add balance**. A second entry on the same UTC day replaces the first. **Remove bank and history** deletes the manual log.

For simulated automatic readings, open **Test connections → Practice bank → Start demo**. The [data flow guide](../README.md#what-leaves-the-phone) explains which connections contact a backend.

## Emulator tests

The unit tests use fixtures. The optional instrumented storage tests require a fresh, disposable emulator and the `newTrial=yes` instrumentation argument. They create and erase a test profile.

The UI smoke test in `tools/connect-smoke.py` expects a dedicated fresh AVD named `AlertsTrial` under `android/.local/avd`, running on port 5584 with DayBook installed. Run `python3 tools/connect-smoke.py` from this directory. It sets a temporary emulator PIN, exercises the country picker, manual logging and offline demo, deletes the test profile and clears the PIN. Never run it on a personal device.
