# Handoff — T64 / #109: Verifikasi penuh app/TV/wearos + smoke manual

Tanggal: 2026-12-23
Branch: `sync/upstream-v1.11`
Parent: #90
Tiket berikut: T65 / #110

## Status

- [x] Verifikasi statis package/class upstream, locale 21, 3 model, teks brand UI Replay Year/About TV, dan Drive tanpa client ID hardcoded.
- [x] `:shared:jvmTest :app:testDevDebugUnitTest` hijau (rerun paksa).
- [x] Build/compile debug app, TV, wearos, dan androidTest hijau.
- [x] `:app:lintVitalProdRelease` hijau (rerun paksa).
- [x] `:app:assembleProdRelease :tv:assembleProdRelease :wearos:assembleProdRelease` hijau.
- [x] APK debug/prod universal app, TV prod universal, dan Wear prod terverifikasi `versionCode=46`, `versionName=1.9.6`, signed, dan scan token terlarang 0.
- [x] Checklist smoke manual tersedia di dokumen ini.
- [ ] Smoke manual perangkat oleh user (belum dijalankan agent).
- [ ] #109 tetap OPEN sampai user melaporkan hasil smoke.

Versi tetap `1.9.6` / code `46`. Bump ke `1.9.7` / code `47` tetap di T65 / #110.

## Verifikasi statis

- Source `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/`, `native/`: pencarian package/class aplikasi upstream = 0 hasil.
- Source main/prod: pencarian dua nama provider lirik terlarang = 0 hasil; `DownloadTestReceiver` hanya ada di source debug.
- Locale app: 21 direktori locale (`values-b+zh+Hant`, `de`, `es`, `fa`, `fr`, `he`, `hi`, `id`, `it`, `ja`, `ko`, `pl`, `pt`, `ru`, `sv`, `th`, `tr`, `vi`, `zh`, `zh-rHK`, `zh-rTW`) ditambah `values` base.
- Locale sharedUi: 21 katalog termasuk `values-fa` dan `values-sv`.
- `locales_config.xml` memuat `fa` dan `sv`.
- `AutomixModels.kt`: 3 model sesuai target, termasuk `stems_scnet_q8.onnx` 26.844.182 byte dan SHA-256 `2b7ea1b451dc18a4c51d25ffbd4e4b3d4570bd9a1798425ba421f05b29abede5`.
- `TvAboutDialog` dan source Replay Year: tidak ada teks brand lama.
- `DriveAuth.kt`: memakai Google Play Services authorization dengan scope `drive.appdata`; tidak ada client ID/secret hardcoded.

## Test/build/lint

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`).

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest --rerun-tasks --console=plain` | 0 | `BUILD SUCCESSFUL` in 2m 48s |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin :wearos:compileDevDebugKotlin :app:compileDevDebugAndroidTestKotlin --console=plain` | 0 | `BUILD SUCCESSFUL` in 14s |
| `./gradlew :app:lintVitalProdRelease --rerun-tasks --console=plain` | 0 | `BUILD SUCCESSFUL` in 2m 51s |
| `./gradlew :app:assembleProdRelease :tv:assembleProdRelease :wearos:assembleProdRelease --console=plain` | 0 | `BUILD SUCCESSFUL` in 23m 33s |

Jumlah test:

| Modul | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 41 | 255 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 215 | 1.839 | 0 | 0 | 1 |

Catatan build:
- `lintVitalAnalyzeRelease` untuk shared/sharedUi masih mencetak diagnostik metadata Kotlin dari dependency dengan versi metadata lebih baru; task tetap sukses, sama seperti T66/T67/T68.
- `assembleProdRelease` mencetak peringatan R8 parsing metadata Kotlin; task tetap `BUILD SUCCESSFUL`.
- Smoke perangkat tidak dijalankan otomatis oleh agent.

## APK untuk smoke manual

| Target | Path | Ukuran | SHA-256 |
|---|---|---:|---|
| App debug universal | `app/build/outputs/apk/dev/debug/app-dev-universal-debug.apk` | 142M | `faaaa3118a6f66c51b63d5334c0e13cb5a8aead0e931bdd8243e5086a789b72e` |
| App prod universal | `app/build/outputs/apk/prod/release/app-prod-universal-release.apk` | 89M | `57c4c75d31f26915d804dac62f0f9c6e206e841cdd4fdbf9192452b61beb1d9b` |
| TV prod universal | `tv/build/outputs/apk/prod/release/tv-prod-universal-release.apk` | 74M | `ce598a4ecd4a405f5e2dde12de45492d8449f4f3a8487e3945b6b3a80d402376` |
| Wear prod | `wearos/build/outputs/apk/prod/release/ChordlyWear-prod-release.apk` | 4.5M | `f4157ab8b467ce80dca09722a6a34f97fccddc4815dc06b271557f679ba82065` |

Verifikasi `aapt2 dump badging`:

| APK | Package | versionCode | versionName |
|---|---|---:|---|
| App debug universal | `com.callmerev.chordly.dev` | 46 | 1.9.6 |
| App prod universal | `com.callmerev.chordly` | 46 | 1.9.6 |
| TV prod universal | `com.callmerev.chordly.tv` | 46 | 1.9.6 |
| Wear prod | `com.callmerev.chordly` | 46 | 1.9.6 |

Verifikasi signing (`apksigner verify --verbose`) untuk 3 APK prod:
- `Verifies`, `Verified using v2 scheme (APK Signature Scheme v2): true`, 1 signer, exit 0.

Scan isi 3 APK prod:
- Dua token provider lirik terlarang: 0 hit.
- `DownloadTestReceiver`: 0 hit.
- Package/class aplikasi upstream: 0 hit.
- Manifest prod memakai `com.callmerev.chordly`, `com.callmerev.chordly.tv`, dan `com.chordly.ChordlyApplication`.

## Checklist smoke manual user

Status awal: **menunggu smoke manual user**. Agent tidak mengklaim smoke lulus.

Persiapan ADB:
```bash
adb devices -l
adb -s <serial> install -r app/build/outputs/apk/dev/debug/app-dev-universal-debug.apk
adb -s <serial> install -r app/build/outputs/apk/prod/release/app-prod-universal-release.apk
adb -s <tv-serial> install -r tv/build/outputs/apk/prod/release/tv-prod-universal-release.apk
adb -s <wear-serial> install -r wearos/build/outputs/apk/prod/release/ChordlyWear-prod-release.apk
```
Catat device, versi Android, dan tandai tiap item `LULUS` / `GAGAL` / `TIDAK TERSEDIA`.

1. **Install via ADB**
   - App debug universal terpasang dan terbuka.
   - App prod universal terpasang dan terbuka.
   - TV prod universal terpasang dan terbuka di perangkat TV.
   - Wear prod terpasang dan terhubung ke ponsel.
2. **Google Drive**
   - Connect akun.
   - Backup/manual sync berhasil.
   - Restore/restore-as berhasil.
   - Disconnect dan status akun benar.
3. **Home dan Speed dial**
   - Home tampil normal.
   - Speed dial tambah/reorder/hide.
   - Chips, mood shuffle, pull refresh berfungsi.
4. **Queue/player/full-screen**
   - Tambah ke queue, reorder, swipe/hapus, pindah track.
   - Player mini dan full-screen; tema Simple/Glassy, cover 4:3, keep screen on.
   - AutoMix, repeat/shuffle badge, lyric gap, miniplayer video cap tidak membuat playback macet.
5. **Lyrics dan lyrics share**
   - Lirik sinkron tampil, RTL/punctuation/duet tags/marquee benar.
   - Background vocal `[bg:...]` tampil tanpa memecah syllable.
   - Share lyrics card/video berhasil.
6. **Karaoke dan model stems**
   - Aktifkan Karaoke.
   - Download model stems berhasil dan verifikasi ukuran/SHA-256 internal lulus.
   - Pemisahan vokal, slider, dan pemutaran hasil berfungsi.
7. **Android Auto** (bila perangkat/head unit tersedia)
   - 4 tab, grid, search/voice, offline, artwork berfungsi.
   - Listen Together di mobil berfungsi.
   - Jika tidak tersedia, tulis `TIDAK TERSEDIA`.
8. **Listen Together/party**
   - Buat sesi, undang/join, sinkron queue dan playback, leave/ended.
9. **Resonance scrobbling**
   - Connect akun, scrobble track, status sukses/tidak ada duplikat.
10. **Addon dan proxy**
    - Tambah/edit/hapus addon tanpa UI freeze.
    - Ganti proxy dan playback/addon tetap berjalan.
    - Manifest/proxy/HTTP LAN untuk addon berfungsi.
11. **Update resume**
    - Mulai download update, hentikan/force-stop atau bersihkan cache.
    - Resume melanjutkan byte yang benar; ukuran/SHA-256 final valid.
12. **TV updater**
    - Cek update dari TV, rilis tanpa APK TV dilewati, APK TV terbaru terpilih.
    - Download dan dialog update tampil dengan branding Chordly.
13. **Locale Persian/Swedish**
    - Ganti ke Persian: RTL, font Vazirmatn, string lengkap.
    - Ganti ke Swedish: string lengkap.
    - Restart app mempertahankan locale.
14. **Playback resilience dan diagnostik**
    - Putar track signed-in non-Premium; cek fallback source dan Copy Log/TrackLog.
    - Uji jaringan yang butuh IPv4 fallback; trial cooldown tidak mengganggu playback normal.
    - Bila gagal, lampirkan TrackLog/Copy Log dan langkah reproduksi.

## Langkah pertama T65 / #110

1. Tunggu user melaporkan hasil smoke manual di #109.
2. Jika ada kegagalan smoke, buka tindak lanjut perbaikan sebelum T65.
3. Setelah smoke lulus, baru mulai T65 / #110 untuk bump versi `1.9.7` / code `47`, aset 3 model, release notes, dan tag.
4. Jangan push tanpa instruksi.
