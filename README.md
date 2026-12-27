<div align="center">

<img src="Chordly_logo.png" alt="Chordly: music, lyrics, and you" width="100%" />

<br/>


### Feel every lyric. Enjoy every note.
**A modern music player for YouTube Music on Android, Android TV, Wear OS, the web, and Desktop: beautiful to look at, light to use, and made for true listeners.**

<br/>

[![Version](https://img.shields.io/github/v/release/Callmerev95/Chordly-release?style=for-the-badge&color=FF2D55&label=version)](https://github.com/Callmerev95/Chordly-release/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Callmerev95/Chordly-release/total?style=for-the-badge&color=FF6B35&label=downloads)](https://github.com/Callmerev95/Chordly-release/releases)
[![Android](https://img.shields.io/badge/Android-Stable-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#-platform-status)
[![Stars](https://img.shields.io/github/stars/Callmerev95/Chordly?style=for-the-badge&color=FFD60A&label=stars)](https://github.com/Callmerev95/Chordly/stargazers)
[![License](https://img.shields.io/github/license/Callmerev95/Chordly?style=for-the-badge&color=7B5CFF&label=license)](LICENSE)

<br/>

[**⬇️ Download**](#-download) &nbsp;·&nbsp;
[**✨ Features**](#-features) &nbsp;·&nbsp;
[**🎬 Showcase**](#-showcase) &nbsp;·&nbsp;
[**🗺️ Roadmap**](#%EF%B8%8F-roadmap) &nbsp;·&nbsp;
[**❓ FAQ**](#-faq) &nbsp;·&nbsp;
[**🤝 Contributing**](#-contributing)

</div>

<br/>

---

## 🎧 About Chordly

**Chordly** is an open-source music player for **YouTube Music**, designed around one simple belief: listening to music should feel good, not just work.

With an elegant dark interface, **synced lyrics** that appear large and clear, background colors that adapt to the album art, and bit-perfect output for USB DACs, every song you play feels like it has its own stage.

> Developed with heart by **Callmerev**.

<br/>

## 📡 Platform Status

Chordly runs on phones, TVs, watches, in the browser, and on Desktop. The Android app is the primary release; the TV and Wear OS builds ship in the same GitHub release, the web player lives at [web-player.chordly.my.id](https://web-player.chordly.my.id), and Chordly Desktop is available as a separate app in [Callmerev95/Chordly-Desktop](https://github.com/Callmerev95/Chordly-Desktop).

| Platform | Status | Notes |
| :--- | :---: | :--- |
| 📱 **Android** | ✅ **Stable** | Android 8.0+ (API 26+); universal and ABI-split APKs |
| 📺 **Android TV** | ✅ **Available** | v1.9.8; Android TV 8.0+; D-pad interface |
| ⌚ **Wear OS** | ✅ **Available** | v1.9.8; Wear OS 3+ (API 30+); needs the phone app with the same signing key |
| 🌐 **Web Player** | ✅ **Available** | Browser extension bridge for Chrome, Edge, Brave, and Firefox |
| 🖥️ **Desktop** | ✅ **Available** | v1.9.8; Windows, macOS (arm64/x64), and Linux (AppImage/deb); [repo](https://github.com/Callmerev95/Chordly-Desktop) · [release](https://github.com/Callmerev95/Chordly-Desktop/releases/latest) |
| 🍎 **iOS** | 🔜 **Planned** | Not part of this repository yet |

<br/>

## 🎬 Showcase

<div align="center">
<img src="chordly-banner-showcase.webp" alt="Chordly showcase: synced lyrics, now playing, and album library" width="100%" />
</div>

<br/>

<div align="center">

| 🎤 Synced Lyrics | 🎵 Now Playing | 💿 Album & Library |
| :---: | :---: | :---: |
| Full-screen lyrics with the active line front and center | Artwork, progress, and playback controls for the current track | Album details, track list, and quick access to Home, Explore, and Library |

</div>

<br/>

## ✨ Features

<table>
<tr>
<td width="50%" valign="top">

### 🎤 Synced Lyrics
Follow every line in real time, with multi-provider lyrics, RTL and punctuation handling, duet tags, background vocals, instrumental break markers, lyric marquee, and share polish.

</td>
<td width="50%" valign="top">

### 🎨 Living Colors
The gradient background and frosted-glass surfaces adapt to the album art, so every song gets its own visual mood.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🔒 Lock Screen Player
Show cover art, playback controls, and synced lyrics over the lock screen, with a dedicated setting and lock screen security protections.

</td>
<td width="50%" valign="top">

### ⚡ Smart Track Buffering
Buffer full tracks with DASH support, seek and handover handling, and a dedicated setting for smoother playback.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🎛️ Automix & Crossfade
A phrase-aligned Automix planner with 10 styles, beat matching and tempo stretching, plus adjustable gapless crossfade and an AutoMix toggle.

</td>
<td width="50%" valign="top">

### 🎙️ Karaoke & Stem Separation
Separate vocals and stems on demand with a downloadable stem model, vocals-only fallback and timing retry, then shape the mix with the Karaoke slider while lyrics stay in sync.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🚗 Android Auto & In-Car Party
A redesigned four-tab car interface with grids, search and voice, shuffle, offline support, and Listen Together in the car.

</td>
<td width="50%" valign="top">

### 🔊 Bit-Perfect USB DAC
Send lossless tracks to a USB DAC unchanged, at each track's own rate and bit depth, bypassing the Android mixer.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🎧 Bluetooth, LDAC & Dolby
Bluetooth auto-play, LDAC suggestions, playback haptics, and AC-4 Dolby support for modern wireless devices.

</td>
<td width="50%" valign="top">

### 💎 Lossless & Addon Sources
Play FLAC/ALAC from configured sources, use addon proxies and HTTP LAN sources, prefer video audio, and read DASH/HLS manifests.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### ⬇️ Offline & Local Library
Download all, save tracks with embedded metadata for offline listening, get playlist suggestions, Top Picks, and history removal, and bring your own local library.

</td>
<td width="50%" valign="top">

### 🏠 Home & Personalization
Speed dial, custom section layout, chips, library search and list view, mood shuffle, and pull to refresh. The player adds Simple and Glassy full-screen themes, a 4:3 cover layout, live artwork mesh, tablet and landscape controls, keep screen on, hide handle, a redesigned queue, repeat and shuffle badges, and lyric gap control. Seasonal touches add a Santa cap, snowfall, and a Christmas playlist.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🎉 Listen Together
Create a room code, invite friends, and keep playback in sync across devices with sub-second accuracy, including Listen Together in Android Auto.

</td>
<td width="50%" valign="top">

### 📊 Replay Year & Top Picks
Yearly Replay recaps, Replay ranking, Best Part listening highlights, Top Picks, and Google Drive backup to sync Replay across devices.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 📈 Scrobbling & Resonance
Keep your listening history in sync with Last.fm, ListenBrainz, Resonance, and MusicBrainz genres, with a durable offline outbox and network-aware retry.

</td>
<td width="50%" valign="top">

### 🎚️ Queue, Playback & EQ
Swipe to remove, undo, and multi-select in the queue; set a fading sleep timer; shape the sound with the equalizer; and rely on stream recovery, IPv4 fallback, hedged sources, and fallback audio and video when a source fails.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🌍 21 Locales
Full localization across 21 locales, including Persian with RTL support and bundled Vazirmatn fonts, plus Swedish, with expanded lock screen, Library, and holiday strings.

</td>
<td width="50%" valign="top">

### 🔄 Updates & TV
Resumable update downloads, a TV updater that picks TV APKs, Explore loading fixes, Discord Rich Presence fixes, addon rate-limit handling and manifest preloading, and playback resilience across phone and TV.

</td>
</tr>
<tr>
<td colspan="2" valign="top">

### 🔐 Sign in with Google
Log in with your Google account right from the **Home** page, then back up your library and sync Replay across devices.

</td>
</tr>
</table>

<br/>

## ⬇️ Download

Get the latest **v1.9.8** build from the **Releases** page. Every file below installs over v1.9.7 with the same signing key.

<div align="center">

[![Download Chordly](https://img.shields.io/badge/⬇️_Download_Chordly_for_Android-FF2D55?style=for-the-badge&logoColor=white)](https://github.com/Callmerev95/Chordly-release/releases/latest)

</div>

| File | Size | Best for |
| :--- | :---: | :--- |
| [`app-prod-universal-release.apk`](https://github.com/Callmerev95/Chordly-release/releases/latest/download/app-prod-universal-release.apk) | ~ 88.2 MB | Any phone (ARM64 · ARM32 · x86_64) |
| [`app-prod-arm64-v8a-release.apk`](https://github.com/Callmerev95/Chordly-release/releases/latest/download/app-prod-arm64-v8a-release.apk) | ~ 49.9 MB | Most modern phones |
| [`app-prod-armeabi-v7a-release.apk`](https://github.com/Callmerev95/Chordly-release/releases/latest/download/app-prod-armeabi-v7a-release.apk) | ~ 43.7 MB | Older 32-bit phones |
| [`app-prod-x86_64-release.apk`](https://github.com/Callmerev95/Chordly-release/releases/latest/download/app-prod-x86_64-release.apk) | ~ 52.3 MB | Emulators and Chromebooks |
| [`ChordlyWear-prod-release.apk`](https://github.com/Callmerev95/Chordly-release/releases/latest/download/ChordlyWear-prod-release.apk) | ~ 4.5 MB | Wear OS 3+ |
| [`tv-prod-universal-release.apk`](https://github.com/Callmerev95/Chordly-release/releases/latest/download/tv-prod-universal-release.apk) | ~ 72.3 MB | Android TV 8.0+ |

Not sure which one to take? Use the **universal** APK. The ABI splits are smaller downloads for devices that know their architecture.

### 🖥️ Download for Desktop

Chordly Desktop is a separate application maintained in [Callmerev95/Chordly-Desktop](https://github.com/Callmerev95/Chordly-Desktop). Download **v1.9.8** from the [Desktop Releases](https://github.com/Callmerev95/Chordly-Desktop/releases/latest) page.

| Platform | File |
| :--- | :--- |
| Windows x64 | [`Chordly-1.9.8-win-x64.exe`](https://github.com/Callmerev95/Chordly-Desktop/releases/latest/download/Chordly-1.9.8-win-x64.exe) |
| macOS (Apple Silicon) | [`Chordly-1.9.8-mac-arm64.dmg`](https://github.com/Callmerev95/Chordly-Desktop/releases/latest/download/Chordly-1.9.8-mac-arm64.dmg) |
| macOS (Intel) | [`Chordly-1.9.8-mac-x64.dmg`](https://github.com/Callmerev95/Chordly-Desktop/releases/latest/download/Chordly-1.9.8-mac-x64.dmg) |
| Linux (AppImage) | [`Chordly-1.9.8-linux-x86_64.AppImage`](https://github.com/Callmerev95/Chordly-Desktop/releases/latest/download/Chordly-1.9.8-linux-x86_64.AppImage) |
| Linux (Debian/Ubuntu) | [`Chordly-1.9.8-linux-amd64.deb`](https://github.com/Callmerev95/Chordly-Desktop/releases/latest/download/Chordly-1.9.8-linux-amd64.deb) |
| Checksums | [`SHA256SUMS`](https://github.com/Callmerev95/Chordly-Desktop/releases/latest/download/SHA256SUMS) |

<br/>

## 🛠️ Installation

<details open>
<summary><b>📱 Install on Android</b></summary>

<br/>

1. **Download** the `app-prod-universal-release.apk` file from the [Releases](https://github.com/Callmerev95/Chordly-release/releases/latest) page.
2. Open **Settings → Security** (or **Apps**), then allow **installation from unknown sources** for the browser or file manager you are using.
3. Open the downloaded APK file, then tap **Install**.
4. Open **Chordly**, then **sign in with your Google account** from the Home page.
5. Enjoy the music! 🎶

</details>

<details>
<summary><b>📺 Install on Android TV</b></summary>

<br/>

1. Download `tv-prod-universal-release.apk` from the [Releases](https://github.com/Callmerev95/Chordly-release/releases/latest) page.
2. Install it with Downloader, a USB drive, or ADB on your TV.
3. Open **Chordly TV** and sign in with your YouTube Music account.

</details>

<details>
<summary><b>⌚ Install on Wear OS</b></summary>

<br/>

1. Install the Android app on the paired phone first. Both builds must use the same signing key to pair.
2. Download `ChordlyWear-prod-release.apk` from [Releases](https://github.com/Callmerev95/Chordly-release/releases/latest).
3. Sideload it to the watch with ADB or a watch installer such as Bugjaeger.
4. Open the watch app and pair it with the phone app.

</details>

<details>
<summary><b>🌐 Use the Web Player</b></summary>

<br/>

1. Install the Chordly browser extension for Chrome, Edge, Brave, or Firefox.
2. Open [web-player.chordly.my.id](https://web-player.chordly.my.id).
3. Sign in with your YouTube Music account and start streaming.

</details>

<details>
<summary><b>🖥️ Install on Desktop</b></summary>

<br/>

Chordly Desktop is a separate application maintained in [Callmerev95/Chordly-Desktop](https://github.com/Callmerev95/Chordly-Desktop). Download the v1.9.8 build for your platform from the [Desktop Releases](https://github.com/Callmerev95/Chordly-Desktop/releases/latest) page.

1. **Windows**: run `Chordly-1.9.8-win-x64.exe` and follow the installer.
2. **macOS**: open the `.dmg` for Apple Silicon (`arm64`) or Intel (`x64`), then drag Chordly into Applications.
3. **Linux**: run the `.AppImage` directly, or install the `.deb` package with `sudo dpkg -i Chordly-1.9.8-linux-amd64.deb`.
4. Verify downloads against `SHA256SUMS` when available.

</details>

**Requirements:**
- Android 8.0 (API 26) or newer for the phone and TV builds
- Wear OS 3 (API 30) or newer, plus the phone app installed with the same signing key
- An internet connection
- A Google / YouTube Music account

<br/>

## 🗺️ Roadmap

- [x] 📱 **Android mobile app**: stable and available
- [x] 📺 **Android TV app**: available in the same release
- [x] ⌚ **Wear OS companion**: available with the phone app
- [x] 🌐 **Web player and browser extension**: available at [web-player.chordly.my.id](https://web-player.chordly.my.id)
- [x] 🎤 Synced lyrics
- [x] 🔐 Sign in with Google from the Home page
- [x] 🖥️ **Desktop**: available as a separate app in [Callmerev95/Chordly-Desktop](https://github.com/Callmerev95/Chordly-Desktop)
- [ ] 🍎 **iOS**: planned, not part of this repository yet

> 💡 Have a feature idea? Share it through [Issues](https://github.com/Callmerev95/Chordly/issues).

<br/>

## 📝 Changelog

Chordly Desktop v1.9.8 is released separately in [Callmerev95/Chordly-Desktop](https://github.com/Callmerev95/Chordly-Desktop) and is not part of the Android changelog below.

<details open>
<summary><b>v1.9.8: Lock Screen, Smart Buffering & Automix</b></summary>

<br/>

Chordly v1.9.8 is a feature and reliability release. It adds a lock screen player, smart track buffering, a new Automix planner, Karaoke vocals-only fallback, Library and Home improvements, tablet and landscape player updates, seasonal holiday features, instrumental lyric breaks, Discord Rich Presence fixes, addon reliability work, and expanded translations.

- ✅ **Lock screen player**: lock screen overlay with cover art, playback controls, lyrics, settings, and lock screen security protections.
- ✅ **Smart track buffering**: full-track buffering with DASH support, seek and handover handling, and a dedicated setting.
- ✅ **Automix**: new phrase-aligned planner with 10 styles and removal of loop mix.
- ✅ **Karaoke**: vocals-only fallback, second timing attempt, and retiming.
- ✅ **Library & Home**: library search, list view, chips, and Home pill alignment.
- ✅ **Player tablet & landscape**: full-screen cover layout, live artwork mesh, and controls adapted for larger screens.
- ✅ **Holidays**: Santa cap, snowfall, and seasonal Christmas playlist.
- ✅ **Lyrics**: instrumental break markers in synced lyrics.
- ✅ **Discord Rich Presence**: connection and presence fixes.
- ✅ **Addons**: rate-limit handling that does not block the app and manifest preloading.
- ✅ **Localization**: expanded translations for lock screen, Library, and holiday strings.
- ✅ **Stability**: playback, source, and UI reliability fixes.

</details>

<details>
<summary><b>v1.9.7: Karaoke, Android Auto & Playback Resilience</b></summary>

<br/>

Chordly v1.9.7 is a major feature and reliability release. It adds Karaoke with on-demand stem separation, redesigns Home, Android Auto, the queue and player, full-screen playback, lyrics, and the library experience, adds Resonance scrobbling and broader audio and addon support, expands localization to 21 locales, and hardens playback against network and source failures.

- ✅ **Karaoke**: on-demand stem model download, vocal separation, mix slider, and karaoke playback.
- ✅ **Home**: Speed dial, custom section layout, chips, mood shuffle, and pull to refresh.
- ✅ **Android Auto**: overhauled four-tab interface with grids, search and voice, shuffle, offline support, and Listen Together in the car.
- ✅ **Resonance**: scrobbling support with connection management and retry handling.
- ✅ **Full-screen player**: Simple and Glassy themes, 4:3 cover layout, keep screen on, and hide handle.
- ✅ **Queue & player**: redesigned queue and player, AutoMix toggle, repeat and shuffle badge, and lyric gap control.
- ✅ **Lyrics**: RTL support, punctuation handling, duet tags, marquee display, and share polish.
- ✅ **Bluetooth & audio**: Bluetooth auto-play, LDAC suggestion, playback haptics, and AC-4 Dolby support.
- ✅ **Addons & sources**: addon proxy support, HTTP LAN sources, video audio, and DASH/HLS manifest support.
- ✅ **Library & history**: playlist suggestions, Download all, Top Picks, Replay ranking, and history removal.
- ✅ **Scrobbling & imports**: Last.fm browser sign-in, MusicBrainz genres, and Spotify sign-in and playlist import fixes.
- ✅ **Updates & TV**: resumable update downloads, TV updater fixes, and Explore loading fixes.
- ✅ **Localization**: Persian and Swedish support with 21-locale parity and bundled Persian fonts.
- ✅ **Performance**: lower AutoMix memory use and bounded miniplayer playback.
- ✅ **Playback resilience**: stream recovery, IPv4 fallback, hedged source selection, WEB_REMIX, fallback audio and video, addon crash fix, and LRC background vocal and syllable fixes.

</details>

<details>
<summary><b>v1.9.6: Hardening & Reliability</b></summary>

<br/>

Chordly v1.9.6 tightens security and privacy around sources, addons, modules, updates, and party sessions; makes playback, audio output, downloads, and scrobbling survive interruptions; refreshes lyrics handling after two third-party lyric integrations were removed following a legal notice; and adds translation parity across 19 locales.

- ✅ **Security & privacy**: isolated transport per source, redacted logs, and stricter backup rules.
- ✅ **Addons**: encrypted credentials, cross-host redirect checks, cleartext blocking, and hardened XML parsing for WebDAV.
- ✅ **Modules**: sandboxed network access, bounded execution, and safer argument escaping.
- ✅ **Updates**: verified update metadata and downloads, guarded web-view origins, and bounded native calls.
- ✅ **Playback**: stable session facade, standby queue transfer, guarded crossfade, and tighter media-session control.
- ✅ **Audio & USB**: honest output telemetry, dither controls, isochronous USB transport, and DAC volume handling.
- ✅ **Downloads**: durable queue that survives process death, with recovery, drain, and storage guards.
- ✅ **Scrobbling**: durable offline outbox with network-aware retry.
- ✅ **Party**: encrypted rejoin tokens, per-server pseudonyms, and invites through the app's own server.
- ✅ **Lyrics**: two third-party lyric integrations removed after a legal notice; lyric preview naming clarified.
- ✅ **Translations**: parity across 19 locales.
- ✅ **Stability**: account transition journaling, scoped cache listeners, and general reliability fixes.

</details>

<details>
<summary><b>v1.9.5: Replay, Radio & Audio Upgrade</b></summary>

<br/>

Chordly v1.9.5 delivered Replay Year and Best Part, Google Drive backup with cross-device Replay sync, a dedicated Radio tab, higher-quality premium audio, richer queue and playlist management, and a lighter on-demand Automix model, together with polish to scrolling, glass performance, and player theming.

- ✅ **Replay & Best Part**: yearly recaps and listening highlights.
- ✅ **Google Drive backup**: back up your library and sync Replay across devices.
- ✅ **Radio tab**: endless, station-style listening.
- ✅ **Audio quality**: higher-quality premium audio and an option to keep liked songs downloaded.
- ✅ **Automix**: on-demand separation model for a smaller APK, with artwork transitions.
- ✅ **Lyrics & credits**: animated lyrics share, timed lyrics, and song credits.
- ✅ **Player**: fluid button animations, theme translucency, and ambient tint.
- ✅ **Queue management**: swipe to remove, undo, and multi-select.
- ✅ **Quick Settings tile**: control playback from the notification shade.
- ✅ **Sleep timer**: audio gently fades out before stopping.
- ✅ **Library**: search filter, high-res artwork, reorder, imported playlists, and scroll-to-top navigation.
- ✅ **Performance & polish**: scroll jank fixes, glass performance parity, and swipe slide transitions.

</details>

The full history is available on the [Releases](https://github.com/Callmerev95/Chordly-release/releases) page.

<br/>

## ❓ FAQ

<details>
<summary><b>Is Chordly free?</b></summary>
<br/>
Yes, Chordly can be downloaded and used for free. It is open source under the GNU General Public License v3.0.
</details>

<details>
<summary><b>Do I need a YouTube Music account?</b></summary>
<br/>
Chordly uses your Google / YouTube Music account to deliver personal recommendations and your collection. Sign in with Google from the Home page for the best experience.
</details>

<details>
<summary><b>Is my phone supported?</b></summary>
<br/>
Yes. The universal APK supports Android devices with ARM64, ARM32, and x86_64 architectures on Android 8.0 (API 26) or newer. Android TV 8.0+ and Wear OS 3+ builds are also available.
</details>

<details>
<summary><b>Which APK should I download?</b></summary>
<br/>
Use the universal APK if you are unsure. The <code>arm64-v8a</code> split covers most modern phones, <code>armeabi-v7a</code> is for older 32-bit phones, and <code>x86_64</code> is for emulators and Chromebooks. The TV and Wear OS builds have their own files.
</details>

<details>
<summary><b>Does the TV or Wear OS build need the phone app?</b></summary>
<br/>
The TV app is a separate install and does not need the phone app. The Wear OS companion pairs with the Android app on your phone, and both must be signed with the same key.
</details>

<details>
<summary><b>Why does the web player need a browser extension?</b></summary>
<br/>
The extension bridges the web player to YouTube Music inside your browser, so playback and synced lyrics can work without exposing your account to a third-party server.
</details>

<details>
<summary><b>Which platforms are available?</b></summary>
<br/>
Android, Android TV, and Wear OS builds ship in the same GitHub release, and the web player is live at <a href="https://web-player.chordly.my.id">web-player.chordly.my.id</a>. <a href="https://github.com/Callmerev95/Chordly-Desktop">Chordly Desktop</a> v1.9.8 is also available as a separate app for Windows, macOS (arm64/x64), and Linux (AppImage/deb). iOS is still planned and is not part of this repository yet.
</details>

<details>
<summary><b>I found a bug. What should I do?</b></summary>
<br/>
Open a new <a href="https://github.com/Callmerev95/Chordly/issues">Issue</a> and include the app version, device model, Android version, and the steps to reproduce the problem. Screenshots or screen recordings are very helpful.
</details>

<br/>
<br/>

## 🤝 Contributing

Contributions of any kind are welcome, whether code, bug reports, feature ideas, or documentation improvements.

1. 🍴 **Fork** this repository
2. 🌿 Create a new branch: `git checkout -b feature/feature-name`
3. 💾 Commit your changes: `git commit -m "feat: short description"`
4. 🚀 Push to the branch: `git push origin feature/feature-name`
5. 🔃 Open a **Pull Request**

<br/>

## 📄 License

Distributed under the **GNU General Public License v3.0 (GPLv3)**. See the [`LICENSE`](LICENSE) file for full details.


## ⚠️ Disclaimer

Chordly is an independent project and is **not affiliated with, sponsored by, or endorsed by Google or YouTube**. All music content, trademarks, and copyrights belong to their respective owners. Please use this app in accordance with the YouTube and Google Terms of Service.

<br/>

---

<div align="center">

### 💖 Love Chordly?

Give this repository a **⭐ star** and share it with your friends.<br/>
Your support is the fuel for the TV, web, Desktop, and iOS versions.

[![Support on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/callmerev)

<br/>

**Build with ❤️ by [Callmerev](https://callmerev.my.id)**

</div>
