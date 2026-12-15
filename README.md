# Air Gestures — Drone Control

An unofficial Android fork of [Air Gestures by 896kb](https://gitlab.com/896kb/air-gestures-android), adapted for Android 11 and for use with [RosettaDrone — Neural Band](https://github.com/sb-forge/RosettaDrone-NeuralBand). Air Gestures connects to the Meta Neural Band, recognizes gestures, and sends input to RosettaDrone. Start with RosettaDrone’s simulator to check how your gestures are mapped.

## Download

[Download Air Gestures APK](https://github.com/sb-forge/AirGestures-DroneControl/releases/download/v0.9.33-preview.2/Air-Gestures-0.9.33-preview.2-arm64.apk) — standalone preview for Android 11 or newer on 64-bit ARM devices. It installs alongside the original app.

The preview APK is signed separately and **does not provide the protected wrist-data relay to a self-built RosettaDrone**. For that feature, build both apps locally with the same signing certificate.

## What this fork adds

- **Enable or disable individual profiles.** Open **Gestures → Profiles**, select a profile, and tap **Disable**. Disabled profiles are skipped when switching and won’t activate automatically for an assigned app. Their gestures and app assignments are kept, so you can turn them back on with **Enable**. At least one profile must stay enabled.
- **Adjust slider sensitivity.** Set a **Slider start threshold** separately for index and middle pinch sliders in each profile. A lower threshold starts the slider sooner; it doesn’t change other gestures.
- **Android 11 Bluetooth support.** The app adds discovery and reconnection paths for Android 11 alongside the newer Android paths.
- **RosettaDrone companion input.** Send swipes, held pinch slider input, and wrist pose to try in RosettaDrone’s simulator.
- **Installs separately from upstream.** The debug build has its own app ID and does not check the official Air Gestures update feed.
- **Build the native bridge from source.** The build fetches the pinned upstream `band-core` revision, applies the included patches, and compiles the Rust bridge. No prebuilt bridge or private computer handoff configuration is included.

## Android compatibility

**Android 11 (API 30), 64-bit ARM (`arm64-v8a`), is the minimum for this build.** Android 11 was our test baseline with earlier builds. The same APK is intended for newer 64-bit ARM phones; you do not need to change the SDK settings or rebuild for each Android version. The project compiles and targets Android 16 (API 36).

- **Android 11:** Allow **Location for Bluetooth scanning** in Setup and turn on system Location for initial discovery. The saved-band reconnect path can try the known band without scanning. The Android 11 setup uses an existing owner-key import; in-app claiming is not offered.
- **Android 12 and newer:** Grant **Nearby devices** when prompted. On Android 13 and newer, Setup also offers the system **Companion link** and requests notification permission.
- **Newer phones with 16 KB memory pages:** The rebuilt native bridge and debug APK passed 16 KB alignment checks. Installation, Bluetooth pairing, reconnection, and gesture delivery on newer physical phones have not been verified end to end.

## Build from source

The steps below were verified on Linux. Install Git, Bash, JDK 21, Android SDK Platform 36, Build-Tools 36.0.0, NDK `28.2.13676358` (r28c), and stable Rust (tested with `1.91.1`). Set `JAVA_HOME` and `ANDROID_HOME`; if the NDK isn’t under `$ANDROID_HOME/ndk/28.2.13676358`, set `ANDROID_NDK_HOME` to its location.

From the repository root:

```sh
rustup target add aarch64-linux-android
cargo install cargo-ndk --version 4.1.2 --locked
./build-rust.sh
./gradlew :app:assembleDebug
```

The first run needs network access to fetch the pinned `band-core` source and uncached dependencies. `build-rust.sh` uses `Cargo.lock` and puts the compiled bridge under `app/src/main/jniLibs/`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`. The debug application ID is `dev.kb896.airgestures.android11`, so it can be installed alongside the upstream app.

To run the JVM suite without building the native bridge:

```sh
./gradlew :app:testDebugUnitTest
```

The source build produced an ARM64 debug APK, and all 162 JVM tests passed. These checks do not test a real Bluetooth connection.

## Try it with RosettaDrone

1. Open **Setup** in Air Gestures and follow the Bluetooth prompts for your Android version. If you already have an owner key for your band, import it under **Setup → Owner key → Import**. Keep the key private; don’t post it in issues or logs.
2. Once the band is connected, turn **Controls** on and assign a gesture in the active profile to **Send to automation → No device**.
3. In RosettaDrone, open **Gesture preview (Neural Band)** and turn on **Receive Air Gestures**. Check the input in the simulator without connecting an aircraft. Wrist data and other protected inputs require both APKs to be signed with the same certificate; for local debug builds, use the same Android debug keystore.

## Credits and license

Based on [Air Gestures for Android](https://gitlab.com/896kb/air-gestures-android) by 896kb and contributors, with the [band-core project](https://gitlab.com/896kb/band-core) based on kinesis. See the [upstream README](UPSTREAM-README.md), [MIT license](LICENSE), [kinesis license](LICENSE-kinesis), and [third-party notices](app/src/main/assets/licenses.txt). This is not an official release from 896kb, Meta, or DJI.
