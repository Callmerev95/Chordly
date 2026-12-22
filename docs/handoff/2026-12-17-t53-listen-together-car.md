# Handoff — T53 / #98: Listen Together di Android Auto

Tanggal: 2026-12-17
Branch: `sync/upstream-v1.11`
Parent: #90
Kode commit: `708d07434f229a01e7a5ff83e069347d9cf4f492`
Tiket berikut: T54 / #99

## Status

- [x] Start party dari tombol Android Auto, dengan status creating dan pencegahan double start.
- [x] Leave party dua tap, konfirmasi 4 detik, dan reset saat party berakhir.
- [x] Folder party di Library, QR invite tile, kode party, dan listener dengan tag Host/You/Away.
- [x] Status koneksi `Listening · n of m` / `Reconnecting…` dan ended state.
- [x] Live refresh folder/tile/listener lewat `ListenTogether.state`.
- [x] Tombol party mengikuti state dan role; Radio/start station disembunyikan dalam party.
- [x] Guard `controlsLocked` untuk request car, transport, seek, skip, queue edits, shuffle, dan autoplay.
- [x] Test unit dan androidTest diadaptasi/ditambah untuk party dan QR.
- [x] Build, TV compile, lint, dan compile androidTest hijau.
- [x] Commit kode dibuat.
- [x] Handoff ditulis dan di-commit terpisah.
- [x] #98 dikomentari dan ditutup.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`).

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :sharedUi:jvmTest :app:testDevDebugUnitTest --rerun-tasks` | 0 | `BUILD SUCCESSFUL` in 2m 13s |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL` in 1m 26s; APK dev/debug terbentuk, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` in 1m 36s |
| `./gradlew :app:compileDevDebugAndroidTestKotlin` | 0 | `BUILD SUCCESSFUL` in 8s |

Jumlah test (rerun paksa):

| Modul | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 32 | 189 | 0 | 0 | 0 |
| `:sharedUi:jvmTest` | 15 | 91 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 197 | 1.690 | 0 | 0 | 1 |

Test baru/adaptasi yang ter-run:

- `CarArtworkTest`: 17 test, 0 failure; termasuk QR invite roundtrip dengan signed key Chordly.

Catatan: `androidTest` hanya dikompilasi (`compileDevDebugAndroidTestKotlin`), tidak dijalankan di perangkat. `AndroidAutoMediaLibraryTest` mendapat test party aktif/selesai dan helper test-only untuk menyuntikkan state party lalu meresetnya di `tearDown`. `lintVitalProdRelease` mencetak warning/diagnostik Kotlin yang sudah ada, tetapi exit 0.

## Hotspot dan file yang diubah

Android Auto dan playback:

- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
  - action/command `ACTION_PARTY_START`, `ACTION_PARTY_LEAVE`
  - `carButtons()` party start/leave/creating/confirm
  - `partyFolderItem()`, `partyInviteTile()`, `partyItems()`, `partyListeners()`
  - `startPartyFromCar()`, `leavePartyFromCar()`, `reportPartyLocked()`
  - `PartyLockedException`, refusal pada `setMediaItemsFor()` dan `SessionPlayer`
  - reset `partyLeaveArmedUntil`, refresh custom layouts, dan notifikasi children party
  - guard QR di `withInlineCovers()` dan guard start station dalam party
- `app/src/main/java/com/chordly/playback/CarArtwork.kt`
  - `QR_PREFIX`, QR PNG di `openFile()`, `qrBitmap()`, `writeOnce()`
  - signing HMAC dan authority provider Chordly dipertahankan
- `app/src/main/java/com/chordly/data/listentogether/ListenTogether.kt`
  - `inviteLink(code)`
- `app/src/main/java/com/chordly/ui/screens/ListenTogetherScreen.kt`
  - memakai `ListenTogether.inviteLink`
- `app/src/main/java/com/chordly/MainActivity.kt`
  - guard `refusedByHost()` untuk toggle shuffle/autoplay

Resource:

- `app/src/main/res/drawable/ic_auto_party_start.xml`
- `app/src/main/res/drawable/ic_auto_party_leave.xml`
- `app/src/main/res/drawable/ic_auto_party_leave_confirm.xml`
- `app/src/main/res/drawable/ic_auto_party_creating.xml`
- `app/src/main/res/drawable/ic_auto_row_party.xml`
- `app/src/main/res/values*/strings.xml`: `auto_party_leave_confirm` dan `auto_party_ended` di 20 locale existing; `values-fa`/`values-sv` tidak disentuh

Test:

- `app/src/test/java/com/chordly/playback/CarArtworkTest.kt`
- `app/src/androidTest/java/com/chordly/playback/CarArtworkProviderTest.kt`
- `app/src/androidTest/java/com/chordly/AndroidAutoMediaLibraryTest.kt`

## Catatan adaptasi `com.chordly`

- Namespace tetap `com.chordly`; applicationId, `ChordlyApplication`, manifest, FileProvider authority, provider `.playback.CarArtworkProvider` dengan authority `${applicationId}.carart`, media scheme `chordly://`, dan `usesCleartextTraffic="false"` tidak diubah.
- Versi tetap `1.9.6` / code `46`; tidak ada bump versi.
- QR party memakai prefix `qr:` dan tetap ditandatangani HMAC `CarArtwork`; provider tidak menerima URL QR tanpa signature.
- `PlaybackService` diadaptasi ke helper lokal: signature `createFolderItem(...)`, tipe `MediaMetadata.MEDIA_TYPE_*`, `notificationButtons(forCar = true)`, dan session facade/stable player hasil T52.
- `Innertube.identity` tidak ditambahkan; scoping tetap memakai `Innertube.cookie`. Perubahan profile-switch T60 tidak diport.
- Tidak ada port fitur T54 Resonance, T55 Bluetooth/audio, T56 addons, T57–T61, atau podcast heading.
- Start party dilakukan dari head unit; join dilakukan passenger dengan scan QR lalu masuk dari phone. Kode party tampil sebagai subtitle tile QR.
- Guest dengan `controlsLocked` ditolak sebelum bounded context berubah dan menerima pesan `listen_together_host_only_notice`; throttle 5 detik.
- Tidak ada perubahan pada `web/`, `backend/`, `native/`, target `chordly_*`, atau build file.

## Verifikasi mapping

- Pencarian package aplikasi upstream di source Kotlin/Java `app/src`, `shared/src`, `sharedUi/src`, `tv/src`, `wearos/src`: 0 hasil.
- Tidak ada nama produk upstream atau platform lain yang ditambahkan pada file T53.
- Tidak ada perubahan di luar scope T53; manifest, versi, native, `web/`, dan `backend/` bersih.

## Langkah pertama T54 / #99

1. Baca issue #99, ADR-0004, `docs/sync/upstream-v1.11-mapping.md`, dan handoff ini.
2. Port Resonance scrobbling: settings server/username/API key/threshold, scrobble finished listen dan now-playing, threshold 45% dengan dedupe per play, integrasi outbox/retry existing, credential tidak plaintext.
3. Jaga kustomisasi T47–T53 dan mapping `com.chordly`; verifikasi test/build relevan sebelum commit dan handoff T54.
