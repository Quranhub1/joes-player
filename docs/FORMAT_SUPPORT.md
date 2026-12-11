# Media format support strategy

## Current baseline

The initial implementation delegates decoding to Android's platform `MediaPlayer` and `VideoView`. Actual playable formats therefore vary by device and firmware. The file extension alone does not determine whether playback will succeed; container, audio codec, video codec, profile, level, bit depth, and decoder limits all matter.

## Target format families

### Containers

MP4, MKV, AVI, MOV, 3GP, WebM, MPEG/MPG, TS, M4V, FLV, WMV, OGG, WAV, AIFF, and common audio-only containers.

### Audio codecs

MP3, AAC, FLAC, WAV/PCM, Vorbis, Opus, WMA, ALAC, AMR, AC-3, E-AC-3, and DTS where legal and technically distributable.

### Video codecs

H.264/AVC, H.265/HEVC, VP8, VP9, AV1, MPEG-2, MPEG-4 Part 2, and legacy codecs where a backend and device can decode them.

These are product targets, not a claim of current support.

## Backend selection

A playback abstraction will allow backend selection by Android version, ABI, format, and device capabilities. Candidate engines must be evaluated for:

- Minimum Android API and supported CPU ABIs.
- Hardware and software decoding paths.
- Binary size, RAM, battery, and thermal behavior.
- License obligations and codec patent considerations.
- Security maintenance and upstream release health.
- Distribution rights for the required codecs.

No backend will be added solely on the basis of a broad format checklist. It must pass the project's compatibility and performance tests.
