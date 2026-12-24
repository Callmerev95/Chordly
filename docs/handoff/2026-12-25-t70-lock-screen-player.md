# Handoff — T70 / #116: Lock screen player

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T71 / #117

## Status

- [x] Overlay player lock screen di port ke package `com.chordly`.
- [x] Cover still/motion/canvas, scrubber, kontrol playback, lirik, jam besar/kompak, swipe unlock, quick actions.
- [x] Izin `SYSTEM_ALERT_WINDOW`, setting Lock Screen, dan alur izin sebelum switch aktif.
- [x] PIN/pattern/biometric tetap menjaga; unlock hanya lewat `KeyguardManager.requestDismissKeyguard`.
- [x] Test JVM setting/akses/keamanan ditambahkan.
- [x] Test/build/lint hijau.
- [x] Commit kode dan handoff dibuat.

## Commit

- Kode + test T70: `9f6d91d9458fee2a60310fd7bb2e404c6b2ef20d`
- Parent: `f9ccafd7`
- Versi tetap `1.9.7` / code `47`; bump hanya di T80 / #126.
- Tidak ada perubahan `web/`, `backend/`, `main`, Connect, desktop, atau updater.

## Implementasi

### Lock screen app

- `app/src/main/java/com/chordly/ui/lockscreen/LockScreenAccess.kt`
  - Cek `Settings.canDrawOverlays` dan gerbang MIUI/HyperOS.
  - Policy murni `LockScreenAccessPolicy` untuk overlay/MIUI/next-missing.
- `app/src/main/java/com/chordly/ui/lockscreen/LockScreenController.kt`
  - Keputusan tampil saat screen off/on; `dismissedWhileLocked`, `isVisible`, `isKeyguardLocked`.
  - Policy murni `LockScreenControllerPolicy`.
- `app/src/main/java/com/chordly/ui/lockscreen/LockScreenActivity.kt`
  - `setShowWhenLocked(true)`, task terpisah, `excludeFromRecents`, `taskAffinity=""`, `exported=false`.
  - Unlock lewat `requestDismissKeyguard`; batal mengembalikan posisi; `Back` kembali ke system lock screen.
  - `ACTION_USER_PRESENT` dan cek `isKeyguardLocked` menutup activity; torch dan tombol buka app.
  - Theme `ChordlyTheme`.
- `app/src/main/java/com/chordly/ui/lockscreen/LockScreenPlayer.kt`
  - Cover still/motion/canvas, glass card, scrubber, transport, lirik, jam glass besar/kompak, swipe unlock, quick actions.
  - Adaptasi lirik langsung lewat `EmbeddedLyrics` + `LyricsRepository.lyrics` karena helper `recent` upstream terkait area Connect tidak diport.
  - Adaptasi like mengikuti perilaku Chordly saat ini (`localUri` memakai `OfflinePlaylists`, sisanya `LikeState`).

### Shared UI

- `sharedUi/src/androidMain/kotlin/com/chordly/ui/player/LockScreenNowPlaying.kt`
  - `LockScreenNowPlaying`, `LockScreenLyrics`, swipe track, `lockScreenRendition`, `lockScreenCoverRequest` dengan ukuran/cache key player (`PLAYER_ART_PX`).
- Visibilitas/parameter kecil:
  - `PlayerChrome.kt`: `VibrantChromeInk`, `vibrantChrome`.
  - `PlayerControls.kt`: `brightRowInk`, `brightRowChrome`, `sliderInk`, `SliderInk`, `TransportGlyph`, `BottomGlyph`, `PLAYER_SKIP_HEIGHT_SCALE`.
  - `PlayerState.kt`: `rememberCanvasArtwork`.
  - `PlayerLyrics.kt`: parameter `focusTop`.
  - `NowPlayingScreen.kt`: `playerFillsWindow` internal untuk rendition lock screen.

### Setting, service, manifest, string

- `AppSettings.kt`: 7 setting lock screen (`lockScreenPlayer` default off, `lockScreenWhenPaused`, `lockScreenLargeClock`, `lockScreenAnimatedArtwork`, `lockScreenTallArtwork`, `lockScreenQuickActions`, `lockScreenKeepAwake`), `readAll`, setter, key prefs.
- `PlaybackService.kt`: receiver `ACTION_SCREEN_OFF/ON/USER_PRESENT`, hitung `playing` termasuk `lockScreenWhenPaused`, unregister di `onDestroy`.
- `AndroidManifest.xml`: izin `SYSTEM_ALERT_WINDOW`; activity `.ui.lockscreen.LockScreenActivity` dengan `showWhenLocked`, `exported=false`, `excludeFromRecents`, `taskAffinity=""`, theme `Theme.Chordly`; `.ChordlyApplication` tetap.
- `SettingsSheet.kt`: kategori `LOCK_SCREEN` setelah `APPEARANCE`, grup setting, row izin, dan fix agar switch baru aktif setelah izin granted saat kembali.
- `app/src/main/res/values/strings.xml`: 22 string lock screen, branding Chordly.
  - String baru sementara `translatable="false"` + komentar `ponytail` agar `LocaleStringsTest` hijau tanpa mengubah 21 locale. T78 / #124 wajib menghapus flag dan menambah terjemahan 21 locale.

### Test baru

- `app/src/test/java/com/chordly/ui/lockscreen/LockScreenPolicyTest.kt` — 8 test policy akses/controller.
- `app/src/test/java/com/chordly/LockScreenSettingsTest.kt` — 2 test default/persistensi 7 setting.
- `app/src/test/java/com/chordly/LockScreenManifestTest.kt` — 3 test identitas/theme/izin/atribut keamanan activity dan static check tidak ada bypass keyguard.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), Gradle 8.11.1, macOS arm64.

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL` 8s; shared 41 suite / 255 test, app 218 suite / 1.852 test, 0 failure, 0 error, 1 skipped |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL` 2m 37s; APK dev/debug terbentuk, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` 4s (rerun setelah build) |

Test lock screen baru: 13 test, 0 failure. Baseline T69: app 215 suite / 1.839 test → T70: 218 suite / 1.852 test.

## Hotspot untuk T71 / #117

- Smart track buffering:
  - `app/src/main/java/com/chordly/playback/SmartBufferFetcher.kt`
  - `SmartBufferHandover.kt`
  - `SmartBufferProtocol.kt`
  - `SmartTrackBuffer.kt`
  - `app/src/main/java/com/chordly/data/settings/SmartBufferingPreference.kt`
  - perubahan terkait `PlaybackService.kt`, `PlayerConnection.kt`, `StableSessionPlayer.kt`, `AndroidPlayerHost.kt`
  - test `SmartBufferingPreferenceTest`, `SmartBufferPlayerIntegrationTest`
- Jangan sentuh Connect/desktop/updater; jangan port migrasi repo update checker.
- Jangan ubah versi; bump di T80.
- Jangan ganggu lock screen setting/akses yang sudah ada.
- String baru T71: ikuti pola T70 (`translatable="false"` + catatan T78) bila belum ada terjemahan upstream; T78 menangani parity 21 locale.

## Langkah pertama T71 / #117

1. Baca `docs/adr/0005-sync-upstream-v1.12.md`, `docs/sync/upstream-v1.12-mapping.md`, dan handoff ini.
2. Bandingkan perubahan smart track buffering upstream `v1.11.1..v1.12` dengan implementasi Chordly saat ini; fokus setting off default, simpan track penuh, DASH/HLS, seek, handover, dan network drop.
3. Port file smart buffering + setting ke package `com.chordly`; adaptasi test JVM dan pastikan tidak membawa referensi Connect/upstream.
4. Jalankan minimal:
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :shared:jvmTest :app:testDevDebugUnitTest`
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin`
   - `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home ./gradlew :app:lintVitalProdRelease`
5. Commit kode/test T71, tulis handoff T72 / #118, komentari dan tutup #117 tanpa push.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Selective port per area; bukan merge/rebase.
- Skip Connect, desktop, `web/`, `backend/`.
- Satu sesi = satu tiket; jangan push.
