# Hardbound Android pilot

Use fictional test data during pilot testing. Both APKs are locally signed for testing. Select the environment at build time. There is no runtime switch.

| Environment | App | Package | Bank access |
| --- | --- | --- | --- |
| `demo` | Hardbound Demo | `org.balanceproof.connect` | Real bank directory plus clearly marked test connections. Upgrades existing pilot installs signed with the same key. |
| `prod` | Hardbound | `org.balanceproof.daybook` | Real bank directory and offline manual logs only. Separate app storage, no internet permission or OAuth callback. |

The country picker, directory and [bank icons](LOGOS.md) are local. No provider is called while browsing. The directory is a shortlist. You can still enter a bank manually in any country.

The pilot runs on Android 11 or newer with a screen lock enabled. It stores the profile and up to 30 daily readings per log on the device. Removing the app erases the local history.

## Store listing draft

The [English listing and artwork](fastlane/metadata/android/en-US/) describe the offline app. They are for review before publication. The demo has separate permissions and capabilities.

## Build and test

Use JDK 17 and the Android SDK with platform 36 installed. Set `ANDROID_HOME` to the SDK directory. Run these commands from `android/`.

```sh
./gradlew :connect:testDemoDebugUnitTest :connect:testProdDebugUnitTest :connect:lintDemoDebug :connect:lintProdDebug :connect:assembleDemoDebug :connect:assembleProdDebug
```

Install either or both APKs from `connect/build/outputs/apk/{demo,prod}/debug/`. Demo supports manual logs, the offline demo, SimpleFIN and bunq. To enable the gateway-backed sandbox options, supply the hostname of your configured [sandbox service](../README.md#sandbox-configuration).

```sh
./gradlew :connect:assembleDemoRelease :connect:assembleProdRelease -PstarlingSandboxHost=your-sandbox.example.org
```

The release variant uses the local debug signing identity for pilot testing. Keep provider secrets on the server. Only the gateway hostname is compiled into the app.

## App Links

Register `https://HOST/callback` for Starling and `https://HOST/truelayer/callback` for TrueLayer. Supply the same host to Gradle and the gateway. The service exposes `starling_site/assetlinks.json` at `/.well-known/assetlinks.json`. This file contains the SHA-256 signing certificate fingerprint of the distributed pilot. For your own deployment, replace the fingerprint with the one from `apksigner verify --print-certs` on your APK. Never upload a signing key. Use a dedicated release identity before distributing a production build.

In Demo choose **United Kingdom → Starling Bank**. Leave the reference blank for all authorized GBP accounts or enter a sandbox account UUID. Matching an eight-digit number requires enabling **Number and sort code**. Select **Request connection** to approve in the browser. The number is never an authorization credential. For TrueLayer choose **Mock Bank**. If Android does not open the app directly, use **Open Hardbound** in Chrome on the same phone. Unlock the app and tap **Finish connecting**. Start over if the app is recreated, the request is cancelled, or five minutes elapse. A browser denial never initiates a token exchange.

Starling requests `account-list:read` and `balance:read` by default. Enable `account-identifier:read` on the sandbox application to support the optional details switch. **Show details** reads directly from Starling after consent. History can request additional consent for the same account without replacing the log. The gateway receives a consent flag. Matching uses only approved accounts on the phone. Hardbound retains the account UUID with the encrypted connection but does not save the matching input, full account number or sort code from this lookup.

## Try a local log

1. Confirm the suggested device region or tap **Change**. The country picker uses Android’s country list and needs no GPS access.
2. Create a local profile and unlock with your device credentials.
3. On **Choose a bank**, switch the bank country independently of the profile. Search the offline shortlist or choose **Other bank**.
4. For India, try the synthetic IFSC `HDFC0ABC123`. The prefix suggests a bank. The app checks the format without verifying the branch. Other optional fields include UK sort codes, US routing numbers, Australian BSB, Canadian transit and institution digits and SWIFT/BIC.
5. Choose **Save bank → Add balance**. A second entry on the same UTC day replaces the first. **Remove bank and history** deletes the manual log.

In Demo, for simulated automatic readings, open **Test connections → Practice bank → Start demo**. The [data flow guide](../README.md#what-leaves-the-phone) explains which connections contact a backend.

## Emulator tests

The unit tests use fixtures. The optional instrumented storage tests require a fresh, disposable emulator and the `newTrial=yes` instrumentation argument. They create and erase a test profile.

The UI smoke test in `tools/connect-smoke.py` expects a dedicated fresh AVD named `AlertsTrial` under `android/.local/avd`, running on port 5584 with Hardbound installed. Build Demo with a sandbox host to exercise the request form. Run `python3 tools/connect-smoke.py` for Demo or `DAYBOOK_ENV=prod python3 tools/connect-smoke.py` for Production from this directory. It sets a temporary emulator PIN, exercises the country picker, manual logging and offline demo, deletes the test profile and clears the PIN. Never run it on a personal device.
