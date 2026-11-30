![Chordly banner](https://raw.githubusercontent.com/Callmerev95/Chordly/rebrand/chordly/chordly-banner.webp)

## Release v1.9.6

Chordly v1.9.6 is a hardening and reliability release. It tightens security and privacy around sources, addons, modules, updates, and party sessions; makes playback, audio output, downloads, and scrobbling survive interruptions; refreshes lyrics handling after two third-party lyric integrations were removed following a legal notice; and adds translation parity across 19 locales.

## Changelog

- **Security & privacy**: isolated transport per source, redacted logs, and stricter backup rules.
- **Addons**: encrypted credentials, cross-host redirect checks, cleartext blocking, and hardened XML parsing for WebDAV.
- **Modules**: sandboxed network access, bounded execution, and safer argument escaping.
- **Updates**: verified update metadata and downloads, guarded web-view origins, and bounded native calls.
- **Playback**: stable session facade, standby queue transfer, guarded crossfade, and tighter media-session control.
- **Audio & USB**: honest output telemetry, dither controls, isochronous USB transport, and DAC volume handling.
- **Downloads**: durable queue that survives process death, with recovery, drain, and storage guards.
- **Scrobbling**: durable offline outbox with network-aware retry.
- **Party**: encrypted rejoin tokens, per-server pseudonyms, and invites through the app's own server.
- **Lyrics**: two third-party lyric integrations removed after a legal notice; lyric preview naming clarified.
- **Translations**: parity across 19 locales.
- **Stability**: account transition journaling, scoped cache listeners, and general reliability fixes.

## Install

**Android** (8.0 / API 26+): installs straight over v1.9.5 with the same signing key. Not sure which APK to take? Use the universal `app-prod-universal-release.apk`. The smaller ones are `arm64-v8a` (most phones), `armeabi-v7a` (older 32-bit phones), and `x86_64` (emulators, Chromebooks).
