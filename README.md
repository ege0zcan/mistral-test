# Money Widget

A very simple Android app that converts JPY to EUR.

- Shows the current JPY → EUR rate (ECB reference rates via
  [Frankfurter](https://api.frankfurter.dev), no API key needed). The rate is cached
  locally and refreshed at most once per hour to keep API load low; a built-in
  fallback rate is used when offline. A custom rate can also be entered manually.
- Enter any amount in JPY to see the EUR conversion instantly (uses the cached rate,
  no network call per keystroke).
- Shows common presets: 1,000 / 1,500 / 2,000 / 5,000 / 10,000 / 50,000 / 100,000 JPY.

- minSdk 24, targetSdk 34, plain framework Java (no Gradle, no AndroidX)
- `INTERNET` permission is required to fetch the live rate

## Build locally

```sh
./build.sh   # needs JAVA_HOME and ANDROID_SDK_ROOT (platform android-34 + build-tools 34)
```

Output: `money-widget.apk` (debug-signed, zipaligned).

## CI

`.github/workflows/build-apk.yml` builds the APK on every push and uploads it as an
artifact. Push a tag like `v1.0.0` to also create a GitHub release with the APK
attached as a release asset. Run it manually via *Actions → Build APK → Run workflow*.
