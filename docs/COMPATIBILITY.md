# Android compatibility policy

## Minimum SDK

The application currently declares `minSdk = 14` (Android 4.0).

The first UI and basic playback foundation intentionally uses platform APIs available on the declared baseline. A low minSdk does not imply that every file format can be decoded on every device: codec availability is a combination of Android release, OEM firmware, hardware decoder, and installed software components.

## Permission strategy

- API 14–15: legacy external-storage permission model.
- API 16–22: install-time external-storage read permission.
- API 23–32: runtime `READ_EXTERNAL_STORAGE`.
- API 33+: runtime `READ_MEDIA_AUDIO` and `READ_MEDIA_VIDEO`.

Permission behavior must be verified on physical devices and emulators across the supported API range.

## Release gates

A release must not claim support for an Android version until installation, library discovery, audio playback, video playback, pause/resume, rotation, and lifecycle behavior have been tested on that version.

The Vivo Y93 is the first physical-device smoke-test target, not the only compatibility target.
