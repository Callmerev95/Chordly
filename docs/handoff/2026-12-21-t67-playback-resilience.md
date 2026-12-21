# Handoff — T67 / #112: Playback resilience v1.11.1 — IPv4 fallback, hedged source, WEB_REMIX, fallbacks

Tanggal: 2026-12-21
Branch: `sync/upstream-v1.11`
Parent: #90
Kode commit: `56d8e69fa014df5127e38da449a22b06bd2152e1`
Tiket berikut: T68 / #113

## Status

- [x] `YouTubeAddressFamily` diport ke `shared` package `com.chordly.data`.
- [x] DNS/connect guard dipasang di shared `Http`; host non-YouTube tidak berubah.
- [x] `AndroidNetworkKey` dan store/callback dipasang lewat `AndroidStreamHooks`.
- [x] Network yang butuh IPv4 diingat lintas launch; trial cooldown 30 menit.
- [x] `PlayabilityLog` mencatat alasan playability ke `TrackLog`/Copy Log.
- [x] Signed-in non-Premium memakai `WEB_REMIX` first dengan cooldown setelah 3 kegagalan.
- [x] Hedged second source berjalan setelah 1.5 detik.
- [x] Fallback `visionOS` audio/video dan fallback NewPipe video tersedia.
- [x] Test `YouTubeAddressFamilyTest` dan `PlayabilityLogTest` ditambahkan.
- [x] Test/build/lint hijau.
- [x] Versi tetap `1.9.6` / code `46`; tidak ada perubahan toolchain, dependency, model, addon eviction/LRC, Connect, atau UI fitur.
- [x] Commit kode dibuat.
- [x] Handoff di-commit terpisah.
- [x] #112 dikomentari dan ditutup setelah commit handoff.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`).

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL` in 48s |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL` in 1m 8s |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` in 1m 18s |

Jumlah test:

| Modul | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 39 | 247 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 215 | 1.839 | 0 | 0 | 1 |

Test baru:
- `shared/src/jvmTest/kotlin/com/chordly/data/YouTubeAddressFamilyTest.kt`: trial IPv4, persistensi lintas launch, cooldown, isolasi network, filter host YouTube/non-YouTube.
- `shared/src/jvmTest/kotlin/com/chordly/data/innertube/PlayabilityLogTest.kt`: alasan playability, escape, status tanpa reason, OK/unreadable, request tanpa videoId.

Catatan build:
- `:shared:lintVitalAnalyzeRelease` dan `:sharedUi:lintVitalAnalyzeRelease` masih mencetak diagnostik metadata Kotlin dari dependency lama ke stderr, sama seperti T66; task tetap `BUILD SUCCESSFUL`.
- Smoke playback tidak dijalankan karena `adb devices -l` tidak menemukan device/emulator terpasang.
- Audit source yang diubah tidak menemukan package aplikasi upstream.

## Hotspot dan file yang diubah

- `shared/src/jvmSharedMain/kotlin/com/chordly/data/YouTubeAddressFamily.kt` (baru): pin IPv4 per network, trial saat link ditolak, persistensi, cooldown, DNS filter host YouTube, connect guard.
- `shared/src/jvmSharedMain/kotlin/com/chordly/data/Http.kt`: `.dns(YouTubeAddressFamily.dns)` dan `.addInterceptor(YouTubeAddressFamily.connectGuard)`; dispatcher T66 dan proxy routing dipertahankan.
- `shared/src/jvmSharedMain/kotlin/com/chordly/data/innertube/PlayabilityLog.kt` (baru): interceptor response `/player`, menulis status/reason ke `TrackLog` dengan `about = videoId`.
- `shared/src/jvmSharedMain/kotlin/com/chordly/data/innertube/InnerTubeXResolver.kt`: interceptor `PlayabilityLog`; `anonymousOnly`/`client` override; signed-in `WEB_REMIX` first + cooldown 30 menit; `onProbed`; `extractVideo` client override; reset state saat session berubah.
- `shared/src/jvmSharedMain/kotlin/com/chordly/data/innertube/StreamResolver.kt`: trial IPv4, hedged ask 1.5 detik, `visionOS` fallback, `newPipeVideo` fallback video, `NEWPIPE_VIDEO_PROFILE`.
- `app/src/main/java/com/chordly/data/innertube/AndroidNetworkKey.kt` (baru): key network berbasis carrier/link properties, callback default network, hash SHA-256.
- `app/src/main/java/com/chordly/data/innertube/AndroidStreamHooks.kt`: install store `youtube_network` dan `AndroidNetworkKey` sebelum init InnerTubeX.
- `app/src/main/java/com/chordly/ui/player/MusicVideoPlayer.kt`: `withVisionOsFallback`, `innerTubeXPicture`, fallback NewPipe video.
- Test: `YouTubeAddressFamilyTest.kt`, `PlayabilityLogTest.kt`.

## Catatan adaptasi

- Semua package dan import diadaptasi ke `com.chordly`; tidak ada package aplikasi upstream yang dibawa.
- `ChordlyApplication.kt` tidak diubah: `AndroidStreamHooks.initInnerTubeX` sudah dipanggil di `backgroundInit` dan di-join sebelum `onCreate` selesai.
- `MusicVideoPlayer.kt` lokal punya miniplayer, `stopLoaded`, `musicVideoCap`, dan `stepDown`; perubahan T67 diadaptasi ke struktur itu, bukan menimpa file dengan versi upstream.
- API InnerTubeX `0.14.0` terverifikasi mendukung `ExtractedStream`, `ContentHints.playbackClientOverrideId`, `PlaybackClientCatalog.manifests`, `YouTubeClient.loginSupported`, dan varian `StreamResolveException.Reason` yang dipakai; tidak ada downgrade dependency.
- `PlayabilityLog` dipasang pada client Ktor milik `InnerTubeXResolver` sehingga log masuk `TrackLog` dan muncul di Copy Log.
- File untracked lama di repo tidak di-stage.

## Langkah pertama T68 / #113

1. Baca issue #113, parent #90, ADR-0004, dan handoff ini.
2. Mulai dari commit `56d8e69fa014df5127e38da449a22b06bd2152e1`.
3. Port perubahan T68: addon eviction off main thread dan hotfix LRC background vocal/syllable.
4. Jangan menyentuh T64/T65, jangan bump versi, dan jangan push.
