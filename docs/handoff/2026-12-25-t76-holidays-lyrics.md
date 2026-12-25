# Handoff — T76 / #122: Holidays/Lyrics — Santa cap, snowfall, playlist, instrumental break

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T77 / #123

## Status

- [x] Santa cap interaktif pada logo Home aktif 1 Desember–6 Januari.
- [x] Snowfall dan progres playlist musiman diport dengan adaptasi Chordly.
- [x] Baris lirik YouTube Music yang hanya berisi note menjadi instrumental break.
- [x] Test JVM ditambah; test/build/lint hijau dengan output nyata.
- [x] Commit kode/test dan handoff dibuat.

## Commit

- Kode + test T76: `89ede94cd348a00a7dad4a505ff4f175b6b8f978`
- Parent: `06d7bb9c343c308feff2d9c52cafc816b96fac1a`
- Versi tetap `1.9.7` / code `47`; bump hanya di T80 / #126.
- Tidak ada perubahan `web/`, `backend/`, `main`, versi, updater, model, Connect, desktop, T70 lock screen, T71 smart buffering, T72 Automix planner/loop-mix, T73 Karaoke fallback, T74 Library/Home, atau T75 player.
- Untracked lama tidak dihapus atau di-stage.

## Implementasi

### Holidays

- `app/src/main/java/com/chordly/playback/ChristmasProgress.kt`
  - Playlist musiman berurutan dan fallback shuffled.
  - Progres hanya dicatat untuk item `QueueTier.CONTEXT` dari playlist in-order yang valid dan `videoId` tidak kosong.
  - Helper murni untuk validasi progres, urutan playlist, dan rotasi mulai setelah track terakhir.
  - Preferensi disimpan di `SharedPreferences` `christmas_progress`.
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/components/SantaCap.kt`
  - `SantaCap` dirender ke bitmap cache; `Snowfall` memakai sprite bitmap dan state clock di draw phase.
  - `isHolidaySeason` aktif Desember sampai 6 Januari.
  - `Snowfall` menerima `reduceMotion`; Home mematikan snowfall dan wobble saat `PlayerSettings.reduceAnimation` aktif, tetapi tap cap tetap memutar playlist.
  - Haptic dan label aksesibilitas mengikuti pola Chordly.
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/screens/HomeScreen.kt`
  - Wiring `onSantaCapTap`, snowfall overlay, dan klik logo/cap.
  - Geometri cap diadaptasi ke logo Chordly yang persegi, bukan wordmark lebar upstream.
  - Perubahan T74 dipertahankan: chips, state Home, pull-to-refresh, layout, dan pill tidak ditimpa.
- `app/src/main/java/com/chordly/ui/MainViewModel.kt`
  - `ChristmasPlaylist` memuat playlist pertama yang berhasil, melanjutkan playlist in-order setelah track terakhir, dan mengacak playlist fallback.
  - Batas pembacaan 2.000 track, cache hasil, dan guard tap ganda.
- `app/src/main/java/com/chordly/MainActivity.kt`
  - `playFrom` mendapat parameter opsional `fullQueue`; default `false` mempertahankan perilaku lama.
  - `playChristmas` menyetel source BROWSE, shuffle, continuation, dan full queue untuk playlist pendek.
  - `onSantaCapTap = playChristmas` diteruskan ke `HomeScreen`.
- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
  - `ChristmasProgress.onTrackBecameCurrent(this, mediaItem)` dipanggil di `onTrackBecameCurrent` setelah `AudioCache.notePlayed`.
- Resource string:
  - `app/src/main/res/values/strings.xml`: `christmas_playlist`.
  - `sharedUi/src/commonMain/composeResources/values/strings.xml`: `santa_cap_play`.
  - Keduanya sementara `translatable="false"` karena 21 locale tidak diubah di T76; T78 / #124 perlu melokalkan dan menghapus penanda tersebut.

### Lyrics

- `shared/src/jvmSharedMain/kotlin/com/chordly/data/lyrics/LyricGaps.kt`
  - Deteksi note-only untuk `♪`, `♫`, `♬`, `♩`, `🎵`, `🎶`, whitespace, dan variation selector.
  - `withoutDoubledGaps()` membuang gap berurutan.
- `shared/src/jvmSharedMain/kotlin/com/chordly/data/lyrics/YouTubeLyrics.kt`
  - `timedLyrics`: baris note-only menjadi gap; buang gap ganda; tolak hasil yang hanya gap.
  - `plainLyrics`: normalisasi sama, buang gap awal/akhir, lalu dedupe gap.
- Perilaku lirik Chordly yang sudah ada tidak diubah.

## Test JVM

- `shared/src/jvmTest/kotlin/com/chordly/data/lyrics/YouTubeMusicLyricsTest.kt`
  - `YouTubeMusicLyricsTest`: 8 test, 0 failure/error/skip; termasuk note-only timed, lagu hanya note, dan plain shelf note-only.
- `sharedUi/src/jvmTest/kotlin/com/chordly/ui/components/SantaCapSeasonTest.kt`
  - `SantaCapSeasonTest`: 2 test, 0 failure/error/skip; batas musim 1 Desember–6 Januari dan di luar musim.
- `app/src/test/java/com/chordly/playback/ChristmasProgressTest.kt`
  - `ChristmasProgressTest`: 3 test, 0 failure/error/skip; validasi item CONTEXT, rotasi mulai, urutan playlist.
- Tidak ada test device-only atau Compose UI test berat yang ditambahkan.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), Gradle 8.11.1, macOS arm64.

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :sharedUi:jvmTest` | 0 | `BUILD SUCCESSFUL in 2s`; 113 test lulus |
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL in 1m 13s`; 8 test lyrics dan 3 test progress lulus |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL in 1m 26s`; APK dev/debug dan TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL in 2m 13s`; warning metadata dependency lama tetap muncul |

Catatan:
- `git diff --check` bersih.
- Tidak ada package upstream atau nama produk lama yang ditambahkan di file T76.
- `lintVitalAnalyzeProdRelease` tetap mencetak error metadata Kotlin dari dependency lama, tetapi task `BUILD SUCCESSFUL`; kondisi ini sudah ada sebelum T76.

## Hotspot untuk T77 / #123 — Discord/Addons

- `app/src/main/java/com/chordly/auth/DiscordLoginScreen.kt`
- `app/src/main/java/com/chordly/data/discord/DiscordRPC.kt`
- `app/src/main/java/com/chordly/data/discord/SuperProperties.kt`
- `app/src/main/java/com/chordly/data/sources/addon/AddonClient.kt`
- `shared/src/jvmSharedMain/kotlin/com/my/kizzy/gateway/DiscordWebSocket.kt`
- `shared/src/jvmSharedMain/kotlin/com/my/kizzy/rpc/KizzyRPC.kt`
- Test terkait: `app/src/test/java/com/chordly/Discord*Test.kt`, `Addon*Test.kt`, dan test gateway/RPC yang relevan.

## Langkah pertama T77 / #123

1. Baca issue #123, `docs/adr/0005-sync-upstream-v1.12.md`, mapping, dan handoff ini.
2. Tampilkan diff upstream v1.12 untuk area Discord/Addons dan bandingkan manual dengan implementasi Chordly.
3. Port perbaikan Rich Presence setelah restart, fallback rate-limit addon, dan manifest preloading secara selektif; path pihak ketiga `com/my/kizzy` tetap dipertahankan.
4. Pertahankan package `com.chordly`, branding String Chordly, dan jangan sentuh Connect/desktop.
5. Jalankan verifikasi wajib, commit, tulis handoff T78 / #124, komentari #123, dan tutup completed.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Selective port per area; bukan merge/rebase.
- Skip Connect, desktop, `web/`, `backend/`.
- Jangan ubah versi sebelum T80; updater tetap ke `Callmerev95/Chordly-release`.
- Satu sesi = satu tiket; jangan push.
