---
name: hardbound-android
description: Modify or verify Hardbound’s Kotlin and Compose app, manual balance logs, device storage, Android flavors, or pilot APKs.
---

# Hardbound Android

Work from `android/` using the included Gradle wrapper, JDK 17 and Android SDK 36. See the [Android guide](../../../android/README.md) for device setup and App Links.

## Pick the affected path

- Start in `connect/src/main/kotlin/proof/connect/`. Follow UI actions from `MainActivity.kt` into `ManualLog.kt` for amounts and entry replacement, or `Local.kt` for encrypted storage, deletion and scheduled readings.
- Use integer minor units and the currency’s fraction digits. For amount changes, exercise zero and fractional currencies, overprecision, negative amounts and out-of-range input. For history changes, check replacement, a UTC midnight boundary, gaps and the 31st recorded day.
- Preserve existing encrypted records across updates. Check compatibility before changing serialized fields, key aliases or preference names. Test with a disposable profile.
- Review `connect/build.gradle` and both main and demo manifests when changing permissions, dependencies or intents. The production ID is `org.balanceproof.daybook`. Demo uses `org.balanceproof.connect`. Keep the production gateway empty and the test connection UI gated by `BuildConfig.DEMO`.

## Check both flavors

```sh
./gradlew :connect:testDemoDebugUnitTest :connect:testProdDebugUnitTest
./gradlew :connect:lintDemoDebug :connect:lintProdDebug
./gradlew :connect:assembleDemoDebug :connect:assembleProdDebug
```

For permission or packaging changes, inspect the merged manifests or built APKs under `connect/build/outputs/apk/`. Confirm production has no INTERNET permission or provider deep links. Demo App Links need the sandbox DNS hostname in `-PstarlingSandboxHost`, without a scheme or path.

The smoke script changes the emulator PIN and deletes its test profile. Use the dedicated disposable emulator described in the Android guide. Unit tests run without a device.
