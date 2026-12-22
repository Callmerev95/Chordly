![Chordly banner](https://raw.githubusercontent.com/Callmerev95/Chordly/rebrand/chordly/chordly-banner.webp)

## Release v1.9.7

Chordly v1.9.7 is a major feature and reliability release. It adds Karaoke with on-demand stem separation, redesigns Home, Android Auto, the queue and player, full-screen playback, lyrics, and the library experience, adds Resonance scrobbling and broader audio and addon support, expands localization to 21 locales, and hardens playback against network and source failures.

## Changelog

- **Karaoke**: on-demand stem model download, vocal separation, mix slider, and karaoke playback.
- **Home**: Speed dial, custom section layout, chips, mood shuffle, and pull to refresh.
- **Android Auto**: overhauled four-tab interface with grids, search and voice, shuffle, offline support, and Listen Together in the car.
- **Resonance**: scrobbling support with connection management and retry handling.
- **Full-screen player**: Simple and Glassy themes, 4:3 cover layout, keep screen on, and hide handle.
- **Queue & player**: redesigned queue and player, AutoMix toggle, repeat and shuffle badge, and lyric gap control.
- **Lyrics**: RTL support, punctuation handling, duet tags, marquee display, and share polish.
- **Bluetooth & audio**: Bluetooth auto-play, LDAC suggestion, playback haptics, and AC-4 Dolby support.
- **Addons & sources**: addon proxy support, HTTP LAN sources, video audio, and DASH/HLS manifest support.
- **Library & history**: playlist suggestions, Download all, Top Picks, Replay ranking, and history removal.
- **Scrobbling & imports**: Last.fm browser sign-in, MusicBrainz genres, and Spotify sign-in and playlist import fixes.
- **Updates & TV**: resumable update downloads, TV updater fixes, and Explore loading fixes.
- **Localization**: Persian and Swedish support with 21-locale parity and bundled Persian fonts.
- **Performance**: lower AutoMix memory use and bounded miniplayer playback.
- **Playback resilience**: stream recovery, IPv4 fallback, hedged source selection, WEB_REMIX, fallback audio and video, addon crash fix, and LRC background vocal and syllable fixes.

## Install

**Android** (8.0 / API 26+): installs straight over v1.9.6 with the same signing key. Not sure which APK to take? Use the universal `app-prod-universal-release.apk`. The smaller ones are `arm64-v8a` (most phones), `armeabi-v7a` (older 32-bit phones), and `x86_64` (emulators, Chromebooks).
