# JOES PLAYER

**JOES PLAYER** is an Android audio and video player by **AKRAM JOES TECHNOLOGIES**.

The product direction is a local-first multimedia application with a black-and-emerald identity, a unified media library, broad practical format support, and a deliberate legacy-device compatibility strategy.

## Current implementation

The first Android foundation includes:

- A native Android application module and reproducible Gradle build.
- Black-and-emerald JOES PLAYER branding.
- Separate video and music library views backed by Android MediaStore.
- Basic audio playback through Android MediaPlayer.
- Basic video playback through Android VideoView, with an immersive full-screen mode and playback-position restoration when returning to the library view.
- Runtime media-permission handling for Android 6+ and install-time permission declarations for older releases.
- A GitHub Actions workflow that builds and publishes a debug APK artifact.

This is an initial working foundation, not the finished VLC-class player. Playback formats at this stage depend on the codecs exposed by the device. The advanced codec engine, subtitles, background audio service, playlists, equalizer, folder browser, and comprehensive format tests remain planned work.

## Compatibility policy

The initial manifest declares **API 14 (Android 4.0) as the minimum SDK**. This is a compatibility target, not a claim that every codec or feature works on every device. Android 4.x hardware decoders vary substantially. Every release must be tested on representative legacy and current Android versions.

The project uses platform Views and platform playback APIs in this first foundation to avoid imposing a modern AndroidX minimum SDK on the legacy baseline. Advanced playback backends will be evaluated separately and isolated behind a playback abstraction.

## Build

Requirements:

- JDK 17
- Android SDK Platform 35
- Android Build Tools 35.0.0
- Gradle 8.9

From the repository root:

```bash
gradle assembleDebug
```

The debug APK is written to:

```
app/build/outputs/apk/debug/app-debug.apk
```

Install on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Product roadmap

1. Foundation and first installable build.
2. Playback abstraction and codec/backend evaluation.
3. Video gestures, orientation handling, and picture-in-picture where supported.
4. Music playback service, notification controls, playlists, and queue management.
5. Subtitle formats and synchronization.
6. Equalizer and audio effects where supported by the device.
7. Folder browser, removable storage, USB/OTG, and library indexing.
8. Compatibility matrix, format test corpus, performance profiling, and release signing.

## Licensing

The repository is currently licensed under the Mozilla Public License 2.0. Third-party playback engines and codec libraries will be reviewed for license, patent, ABI, and distribution implications before integration.
