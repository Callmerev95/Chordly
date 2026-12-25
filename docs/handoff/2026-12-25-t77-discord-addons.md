# Handoff — T77 / #123: Discord/Addons — Rich Presence fix, rate-limit tidak memblokir

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T78 / #124

## Status

- [x] Rich Presence memakai identitas web client yang sesuai sesi login; WebView login dihentikan setelah token diambil.
- [x] Login Discord lama tanpa penanda identitas web dihapus sekali saat migrasi dan user diminta sign-in ulang.
- [x] Addon dengan cooldown panjang langsung gagal sebagai rate-limited dan tidak menahan search/track hingga 1 menit.
- [x] Manifest preload guard diterapkan pada `PlaybackService.warmRange`; guard `AudioCache.prefetchDirect` sudah ada sebelumnya.
- [x] Test JVM ditambah/diperbarui; test/build/lint hijau dengan output nyata.
- [x] Commit kode/test dan handoff dibuat.

## Commit

- Kode + test T77: `9de3c2865bedacd50233c08944ead07c16b709d4`
- Parent: `301a6ef7da779215243c80951bd5547499904bfc`
- Versi tetap `1.9.7` / code `47`; bump hanya di T80 / #126.
- Tidak ada perubahan `web/`, `backend/`, `main`, versi, updater, model, Connect, desktop, T70 lock screen, T71 smart buffering, T72 Automix planner/loop-mix, T73 Karaoke fallback, T74 Library/Home, T75 player, atau T76 holidays/lyrics.
- Path pihak ketiga `shared/src/jvmSharedMain/kotlin/com/my/kizzy/` dipertahankan.
- Untracked lama tidak dihapus atau di-stage.

## Implementasi

### Discord Rich Presence

- `app/src/main/java/com/chordly/data/discord/SuperProperties.kt`
  - Identitas Discord web client di Android Chrome: build number web, user agent WebView login hasil `browserUserAgent`, `system_locale` language tag, `browser_user_agent`/`browser_version`, `release_channel` stable.
  - `init(context)` dipanggil dari `ChordlyApplication.onCreate`.
- `app/src/main/java/com/chordly/data/discord/DiscordRPC.kt`
  - `KizzyRPC` menerima `SuperProperties.OS`, `BROWSER`, `device=""`, user agent web, dan super properties.
- `shared/src/jvmSharedMain/kotlin/com/my/kizzy/gateway/DiscordWebSocket.kt`
  - Constructor menerima `userAgent` dan `gatewayUrl`; header upgrade memakai `userAgent`.
  - `sendPresence` memakai `Mutex` agar push yang menunggu sesi dan replay `READY` tidak mengirim presence dua kali.
- `shared/src/jvmSharedMain/kotlin/com/my/kizzy/rpc/KizzyRPC.kt`
  - Meneruskan `userAgent` ke `DiscordWebSocket`.
- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
  - Membaca `SuperProperties.userAgent` di `Dispatchers.IO` sebelum membuat `DiscordRPC`.
- `app/src/main/java/com/chordly/auth/DiscordLoginScreen.kt`
  - Setelah token diambil: `stopLoading()`, `loadUrl("about:blank")`, lalu `onTokenCaptured`.
  - `AndroidView` memakai `onRelease = { it.destroy() }`.
  - Ditambah `clearDiscordWebSession()` untuk menghapus cookie dan WebStorage Discord tanpa menyentuh sesi Google/Spotify.
- `app/src/main/java/com/chordly/ui/screens/DiscordScreen.kt`
  - Disconnect memanggil `clearDiscordWebSession()` sebelum `AppSettings.clearDiscordAccount()`.

### Migrasi login Discord lama

- `app/src/main/java/com/chordly/auth/AuthStore.kt`
  - Menyimpan penanda `discord_token_web_identity` di samping token; token baru menulis `true`, clear menulis `false`.
  - Internal constructor `SharedPreferences` ditambahkan untuk test JVM.
- `app/src/main/java/com/chordly/data/settings/AppSettings.kt`
  - `dropDiscordLoginFromAndroidIdentity()` dipanggil saat `readAll()`.
  - Token lama tanpa penanda dihapus, cache username/name/avatar dibuang, dan WebView Discord dibersihkan lewat handler main looper.
  - Helper murni `migrateLegacyDiscordLogin` dipakai untuk test sekali-jalan.

### Addon rate-limit dan manifest preload

- `app/src/main/java/com/chordly/data/sources/addon/AddonClient.kt`
  - Cooldown `Retry-After` mendukung delta-seconds dan HTTP-date, dicatat monotonik sampai retry terakhir.
  - Loop memeriksa ulang `quietUntilMs` setelah delay.
  - `MAX_CALL_WAIT_MS = 8_000L`; cooldown lebih longgar dari itu langsung `AddonUnavailable` agar caller fallback ke source lain.
  - `BACKOFF_CAP_MS` dinaikkan ke `60_000L` untuk pencatatan cooldown, bukan untuk ditunggu di dalam call.
- `app/src/main/java/com/chordly/data/sources/module/SharedCalls.kt`
  - Error yang dilempar producer diubah menjadi `Result.failure`; entry gagal dihapus berdasarkan identitas.
- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
  - `AudioCache.warmRange` setelah upgrade dilewati bila `StreamContainer.isManifest(stream.url)` true.

## Test JVM

- `shared/src/jvmTest/kotlin/com/my/kizzy/gateway/DiscordGatewayPresenceOnceTest.kt`
  - 1 test, 0 failure/error/skip; presence yang menunggu sesi terbit sekali per sesi.
- `app/src/test/java/com/chordly/DiscordIdentityMigrationTest.kt`
  - 5 test, 0 failure/error/skip; migrasi token lama sekali, token web dipertahankan, penanda token tersimpan/terhapus.
- `app/src/test/java/com/chordly/DiscordWebViewGuardTest.kt`
  - 5 test, 0 failure/error/skip; guard origin/token dan identitas web client.
- `app/src/test/java/com/chordly/AddonRateLimitTest.kt`
  - 2 test, 0 failure/error/skip; cooldown delta-seconds dan HTTP-date gagal cepat, cooldown tersimpan tidak memukul server lagi.
- `app/src/test/java/com/chordly/SharedCallsTest.kt`
  - 10 test, 0 failure/error/skip; termasuk producer throw tidak dicache.
- `app/src/test/java/com/chordly/StreamContainerTest.kt`
  - 5 test, 0 failure/error/skip; termasuk deteksi URL manifest untuk guard preload.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), Gradle 8.11.1, macOS arm64.

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :sharedUi:jvmTest` | 0 | `BUILD SUCCESSFUL in 3s` |
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL in 1m 22s` |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL in 47s`; APK dev/debug dan TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL in 1m 33s`; warning metadata dependency lama tetap muncul |

Catatan:
- `git diff --check` bersih.
- `lintVitalAnalyzeProdRelease` tetap mencetak error metadata Kotlin dari dependency lama, tetapi task `BUILD SUCCESSFUL`; kondisi ini sudah ada sebelum T77.
- Tidak ada package aplikasi upstream atau nama produk lama yang ditambahkan di file T77.

## Hotspot untuk T78 / #124 — Localization

- `app/src/main/res/values-*` dan `sharedUi/src/commonMain/composeResources/values-*`: parity 21 locale.
- String baru T70–T77 yang masih `translatable="false"` sementara, termasuk `christmas_playlist` dan `santa_cap_play` dari T76; T78 perlu melokalkan dan menghapus penanda tersebut.
- Jangan menimpa string branding Chordly, nama aplikasi, atau font Vazirmatn.
- Jangan mengubah versi `1.9.7` / code `47`; bump hanya di T80 / #126.
- Jangan menyentuh Connect, desktop, `web/`, `backend/`, atau updater.

## Langkah pertama T78 / #124

1. Baca issue #124, ADR-0005, mapping, dan handoff ini.
2. Inventaris string baru dari T70–T77 di `app` dan `sharedUi`, terutama yang masih `translatable="false"`.
3. Bandingkan dengan string locale upstream yang relevan tanpa menyalin nama produk/identitas upstream mentah.
4. Update 21 locale dengan parity lengkap, pertahankan string branding Chordly dan font Vazirmatn.
5. Jalankan verifikasi wajib, commit, tulis handoff T79 / #125, komentari #124, dan tutup completed.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Selective port per area; bukan merge/rebase.
- Skip Connect, desktop, `web/`, `backend/`.
- Jangan ubah versi sebelum T80; updater tetap ke `Callmerev95/Chordly-release`.
- Satu sesi = satu tiket; jangan push.
