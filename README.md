# BoxProxy Android App

BoxProxy Android App is the companion application for the [Box module](https://github.com/boxproxy/box). It provides a native Android interface for configuring and operating the module on a rooted device.

## Features

- Start, stop, restart, reload, and monitor the Box service.
- Configure proxy cores, runtime options, DNS, ports, and active configuration files.
- Inspect traffic, connections, service logs, IP information, and latency.
- Manage proxy groups, rules, subscriptions, WebUI panels, and Sub-Store.
- Browse and edit module files, configuration files, and shell scripts.
- Configure app policies, bypass rules, Wi-Fi matching, hotspot settings, and CNIP data.
- Use Quick Settings controls, persistent notifications, and boot auto-start.
- Choose between Material 3 and Miuix interfaces.

## Requirements

- Android 10 or later (API 29+).
- A rooted device with root access granted to the app.
- An arm64-v8a device.

## Build

The project uses Gradle, JDK 21, and Android SDK 37. Build the debug APK with the included Gradle wrapper:

```sh
./gradlew :app:assembleBoxDebug
```

On Windows, run `./gradlew.bat :app:assembleBoxDebug` in PowerShell. The APK is copied to `app/build/outputs/apkRenamed/box/debug/`.

Miuix dependencies are hosted on GitHub Packages. If the package requires authentication, provide a GitHub username and a token with package read access in your user-level Gradle properties file, usually `~/.gradle/gradle.properties`:

```properties
gpr.user=YOUR_GITHUB_USERNAME
gpr.key=YOUR_GITHUB_TOKEN
```

Do not commit package credentials or signing keys. To configure local release signing, copy `app/keystore.properties.example` to `app/keystore.properties` and update it with your own keystore details.

## Project Layout

- `app/src/main/java` contains the Android application and Compose UI.
- `app/src/main/assets/boxctl` contains the bundled arm64 `boxctl` and `boxbpf` tools.
- `app/src/main/assets/box` contains default runtime assets.
- `app/src/main/res` contains app resources and launcher icons.

The app is licensed under GNU GPL v3.0. See [LICENSE](LICENSE).
