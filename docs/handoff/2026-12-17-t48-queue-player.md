# Handoff — T48 / #93: Queue/player redesign, AutoMix toggle, repeat/shuffle badge, lyric gap

Tanggal: 2026-12-17
Branch: `sync/upstream-v1.11`
Parent: #90
Kode commit: `dd91e8a74490970cccfe1a344a55b49a73c839d4`
Tiket berikut: T49 / #94

## Status

- [x] Header dan kontrol queue di-port dari upstream v1.11.
- [x] AutoMix toggle sinkron dua arah dengan settings.
- [x] Ikon repeat baru dan badge shuffle/repeat pada tombol queue.
- [x] AutoPlay copy saat repeat/empty shuffled queue.
- [x] Lyric preview gap lebih rapat saat preview off.
- [x] Kustomisasi chrome/player/queue Chordly dipertahankan.
- [x] Test `com.chordly` ditambahkan/diadaptasi.
- [x] Test, build, dan lint hijau.
- [x] Commit kode dibuat.
- [ ] Handoff di-commit terpisah.
- [ ] #93 dikomentari dan ditutup.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`).

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :sharedUi:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL`; shared 28 suite / 168 test, sharedUi 13 suite / 84 test, app 186 suite / 1.616 test; 0 failure, 0 error, 1 skipped |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL`; APK dev/debug terbentuk, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` |

Test T48 yang ter-run:

- `QueueBadgeTest`: 3 test, 0 failure.
- `QueueRepeatPresentationTest`: 3 test, 0 failure.
- `QueueHistoryDisplayTest`, `QueueKeyUniquenessTest`, `QueueOrderTimelineTest`: tetap lulus.

## Hotspot dan file yang diubah

`sharedUi`:

- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/icons/ChordlyIcons.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/QueueHeadingMotion.kt` (baru)
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerControls.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerQueue.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/NowPlayingScreen.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerSkipMotion.kt`
- `sharedUi/src/commonMain/composeResources/values/strings.xml`
- `sharedUi/src/commonMain/composeResources/values-{de,es,fr,he,hi,id,it,ja,ko,pl,pt,ru,th,tr,vi,zh,zh-rHK,zh-rTW}/strings.xml`
- `sharedUi/src/jvmTest/kotlin/com/chordly/ui/player/QueueBadgeTest.kt` (baru)

`app`:

- `app/src/main/java/com/chordly/MainActivity.kt`
- `app/src/main/java/com/chordly/playback/PlayerConnection.kt`
- `app/src/main/java/com/chordly/playback/StableSessionPlayer.kt`
- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
- `app/src/test/java/com/chordly/playback/QueueRepeatPresentationTest.kt` (baru)

## Catatan adaptasi `com.chordly`

- Semua package, import, resource Compose, dan path test diadaptasi ke `com.chordly`.
- Namespace tetap `com.chordly`; applicationId, application class, dan versi tidak disentuh.
- Ikon queue baru ditambahkan ke `ChordlyIcons`; tidak membawa icon object upstream.
- AutoMix memakai `AppSettings.smartFadeEnabled` dan `AppSettings.setSmartFadeEnabled` yang sama dengan `SettingsSheet`, jadi dua arah tanpa setting baru; pill dinonaktifkan saat `BitPerfectOutput.ready`.
- Repeat queue membaca mode terkonfirmasi dari facade sesi agar header tidak loncat saat AutoPlay stash/restore; `StableSessionPlayer.running` ditambahkan minimal untuk alur ini.
- Lyric slot memakai `hideLyricsPreview || !syncedLyricsEnabled`, dianimasikan ke `0.dp`, dan hanya di-clip selama animasi.
- Kustomisasi Chordly yang dipertahankan: drag/swipe queue, selection bulk action, undo notice, queue preview, deck collapse/inset, chrome/backdrop lokal, dan `refusedByHost`.
- String queue baru ditambahkan ke seluruh 19 locale existing; `fa`/`sv` tetap cakupan T62.
- Tidak memport karaoke, Connect/desktop, Android Auto overhaul, lyric marquee/RTL, atau hide-handle/portrait cover dari tree upstream.
- Tidak ada perubahan di `web/`, `backend/`, `main`, atau bump versi.

## Langkah pertama T49 / #94

1. Baca ulang `docs/adr/0004-sync-upstream-v1.11.md`, mapping, dan handoff ini.
2. Bandingkan perubahan full-screen player di rentang `v1.10.1..v1.11` dengan implementasi Chordly yang sudah dikustomisasi.
3. Port Simple/Glassy theme, 4:3 cover, keep screen on, dan hide handle secara selektif; pertahankan branding/chrome Chordly.
4. Jalankan test, build, dan lint yang relevan, lalu commit kode dan handoff terpisah.
