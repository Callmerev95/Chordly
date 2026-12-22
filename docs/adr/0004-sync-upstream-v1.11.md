# Sinkronisasi upstream v1.11: selective port, package tetap `com.chordly`

## Context

Chordly berada di `1.9.6` (versionCode 46) dan berbasis konten upstream `v1.10.1` pada tag `f4170ce2e101b8550592bd301bc367dc74984a9a`. Sinkronisasi ini menargetkan Chordly `1.9.7` (versionCode 47) untuk `app`, `tv`, dan `wearos`.

Rentang upstream `v1.10.1..v1.11` (tag `v1.11` = `2e7d9d3718bb143187a31696a71728050c5b863e`) mencakup 433 commit dan 571 file berubah (+27.663 / -258.320) di seluruh tree. Sebagian besar penghapusan berasal dari pemindahan `web/` keluar repo; untuk area Android yang relevan (`app`, `shared`, `sharedUi`, `tv`, `wearos`) ada 276 file berubah (+27.243 / -2.615). Distribusi file berubah: `app` 182, `shared` 37, `sharedUi` 47, `tv` 3, `wearos` 7, `web` 278 (dihapus upstream, di-skip), `backend` 4 (di-skip).

Ini rilis besar, bukan hotfix. Upstream memakai namespace `com.*` versi mereka sendiri dan Application class dengan nama produk upstream. Chordly sudah memakai namespace `com.chordly`, applicationId `com.callmerev.chordly` (beserta varian `.dev`, `.tv`, `.dev.tv`, wear), dan Application class `ChordlyApplication`. Merge atau rebase penuh berisiko menyeret rename package dan konflik rebrand.

Parent ticket: #90. Fondasi dikerjakan di T46 / #91.

## Decision

1. **Strategi: selective cherry-pick per area, bukan merge/rebase.** Commit upstream diambil per tema, lalu diadaptasi manual ke struktur `com.chordly`.
2. **Scope:** Android phone, TV, dan Wear OS (`app`, `shared`, `sharedUi`, `tv`, `wearos`, `native`).
3. **Skip:** Connect (phone/desktop), desktop, `web/`, dan `backend/`. Jangan menyalin commit penghapusan `web/` atau referensi Connect. Desktop dikerjakan setelah `1.9.7` selesai dan dirilis.
4. **Identitas Chordly dipertahankan.** Namespace tetap `com.chordly`; applicationId tetap `com.callmerev.chordly` beserta variannya. Jangan mengikuti package upstream.
5. **Mapping namespace/class upstream → `com.chordly`** dan Application class upstream → `ChordlyApplication`. Tabel lengkap ada di `docs/sync/upstream-v1.11-mapping.md`.
6. **Version bump hanya di T65 / #110.** Sampai T65, versi tetap `1.9.6` / code 46. Target akhir `1.9.7` / code 47.
7. **Test upstream ikut diport dan diadaptasi** ke package `com.chordly`; assertion yang bergantung pada package atau nama produk upstream tidak dipertahankan mentah-mentah.
8. **Branch kerja:** `sync/upstream-v1.11`, dibuat dari `rebrand/chordly`.

## Model release

Model on-demand AutoMix dan karaoke tidak di-bundle di APK; diunduh dari release asset repo `Callmerev95/Chordly-release`.

| Aset | Ukuran | SHA-256 |
|---|---:|---|
| `model_beat_this_final0_q8.onnx` | 23.138.816 byte | `7801f9c1adfd5ff193f37ececa3320bf1fda1ddee2bf7de341cea4c25ffd0acd` |
| `model_vocals_umxhq_int8.onnx` | 9.054.206 byte | `a2be987b55a29bc149d3a6ae99b08175d81f85ee292a8ea21f96c3a473bc94cb` |
| `model_stems_scnet_q8.onnx` | 26.844.182 byte | `2b7ea1b451dc18a4c51d25ffbd4e4b3d4570bd9a1798425ba421f05b29abede5` |

Di tree upstream `v1.11`, nama asset model adalah `beat_this_final0_q8.onnx` dan `vocals_umxhq_int8.onnx`; nama release Chordly memakai prefix `model_`. Model stems baru adalah tambahan v1.11 untuk pemisahan vokal. Ukuran dan hash model pertama dan kedua diambil dari audit rilis `1.9.6`; model ketiga dari spesifikasi #90.

## Hotspot dan aturan port

| Hotspot | Lokasi utama | Risiko utama | Aturan port |
|---|---|---|---|
| Home | `sharedUi/.../ui/screens/HomeScreen.kt`, `shared/.../data/model/HomeLayout.kt`, `app/.../ui/components/HomeLayoutDialog.kt`, `HomeChipsTest` | Home menyentuh sharedUi dan state Chordly; jangan overwrite buta. | Port bertahap per fitur (T47); pertahankan string dan perilaku branding Chordly. |
| sharedUi/queue | `PlayerQueue.kt`, `QueueSelection.kt`, `QueueSwipeRow.kt`, `QueueHeadingMotion.kt`, `shared/.../playback/Queue*` | Queue/player Chordly sudah dikustomisasi; redesign upstream bisa menimpa perilaku lokal. | Bandingkan dan merge manual; pertahankan fitur chordly-specific yang sudah ada. |
| Android Auto | `app/.../playback/CarArtwork.kt`, `app/.../res/xml/automotive_app_desc.xml`, manifest provider, baseline profile `car-prof.txt` | Overhaul 4 tab, grid, search/voice, offline, lalu Listen Together di mobil adalah bagian terbesar/berisiko. | Port per tahap (T52, T53); jaga manifest, provider authority, dan permission. |
| Karaoke/model | `app/.../playback/KaraokeProcessor.kt`, `app/.../playback/karaoke/*`, `shared/.../playback/karaoke/*`, `sharedUi/.../player/Karaoke*`, `app/src/main/cpp/jni/vocal_jni.cpp` | Model stems 26,8 MB, pipeline pemisahan vokal, native JNI, dan downloader baru. | Port native + Kotlin bersama (T51); rencana unduhan on-demand ke release Chordly; cek simbol JNI dan `chordly_*`. |
| TV updater | `app/.../data/AppUpdateChecker.kt`, `tv/.../ui/tv/dialogs/TvUpdateDialog.kt`, test update | Updater harus memilih rilis terbaru yang membawa APK TV; repo/nama file upstream tidak boleh terbawa. | Pertahankan `LATEST_RELEASE_URL` Chordly, `UPDATE_APK_PREFIX = "tv-prod"`, dan nama aset Chordly (T61). |
| Update resume | `app/.../data/AppUpdateChecker.kt` (+326 baris di upstream), test update | Resume harus aman setelah cache dibersihkan dan tidak melanjutkan byte stale. | Port logika resume + verifikasi hash/ukuran; tambah test kasus cache hilang. |
| Localization | `app/src/main/res/values-fa`, `values-sv`, font Vazirmatn, `sharedUi/.../composeResources/values-*`, `locales_config.xml` | Target 21 locale harus parity; font Persia ikut dipaketkan; string branding Chordly jangan tertimpa. | Port locale dan font, lalu jalankan cek parity + `LocaleStringsTest` (T62). |

Hotspot tambahan yang perlu dijaga setiap port:

- `app/src/main/AndroidManifest.xml`, `tv/src/main/AndroidManifest.xml`, `wearos/src/main/AndroidManifest.xml`: Application class harus tetap `.ChordlyApplication`; jangan bawa applicationId atau authority upstream.
- `app/src/main/res/xml/backup_rules.xml` dan `data_extraction_rules.xml`: exclusion baru upstream di-rename ke `chordly_*`; pertahankan legacy exclusion tester yang sudah ada.
- `app/src/main/cpp/CMakeLists.txt` dan `native/**`: target `chordly_*`, `System.loadLibrary("chordly_*")`, dan `Java_com_chordly_*`.
- `tv` mengompilasi source `app/src/main/java` lewat `srcDir`; setiap perubahan source `app` wajib dicek dengan `:tv:compileDevDebugKotlin`.
- `wearos/protocol/` memakai package `com.chordly.wear`; capability Data Layer harus identik kedua sisi.
- `app/build.gradle.kts`, `tv/build.gradle.kts`, `wearos/build.gradle.kts`: dependency baru boleh masuk bila dibutuhkan fitur; namespace/applicationId/version tetap Chordly.
- Dependency upstream yang berubah di v1.11: Media3 1.11.1, InnerTube client `v0.13.2`, Ktor server CIO/WebSockets untuk fitur Connect (skip bila hanya untuk Connect), WebKit. Port hanya yang dibutuhkan area yang diambil.

## Risiko

- **Konflik rebrand berulang.** Setiap file upstream yang menyebut package atau class upstream harus diubah manual; 276 file di area Android relevan berarti kerja adaptasi tersebar di 19 tiket.
- **Fitur Connect tertinggal.** Connect di-skip; jangan biarkan referensi, string, atau dependency yang menggantung setelah port komponen terkait.
- **Regresi custom Chordly.** Home, queue/player, full-screen, lyrics, dan pengaturan Chordly dapat tertimpa bila file upstream disalin mentah.
- **Build TV/Wear rusak diam-diam.** Source `app` dipakai bersama `tv`; protocol `wearos` dipakai kedua sisi.
- **Native dan model karaoke.** Perubahan `vocal_jni.cpp`, CMake, dan AAR ONNX lokal harus konsisten; simbol JNI dan ukuran model mudah salah.
- **Updater/resume.** Nama aset, prefix TV, ukuran, dan hash harus cocok dengan release Chordly; resume tanpa validasi cache berisiko korupsi APK.
- **Localization.** 21 locale harus parity; font baru menambah ukuran APK; string lama bisa hilang.
- **Urutan tiket.** Beberapa tiket bergantung pada tiket lain (T53 butuh T52; T59 butuh T48/T49; T62 butuh T47–T61; T64 butuh T47–T63; T65 butuh T64). Jangan mulai sebelum blocker selesai.

## Konsekuensi

- Riwayat git tetap bersih: tidak ada commit rename package besar.
- Setiap ticket fitur menyatakan test/build yang relevan dan menempelkan output nyata.
- `tv` dan `wearos` ikut diverifikasi setiap ada perubahan `app` atau `shared`.
- Baseline T46 tercatat di `docs/sync/upstream-v1.11-baseline.md` dan tidak mengubah perilaku aplikasi.
- Verifikasi penuh + smoke device ada di T64 / #109; bump versi, release notes, dan tag ada di T65 / #110.

## Verification

Baseline T46 pada `7ae76c7d` dengan JDK Temurin 21.0.13+9:

| Command | Hasil |
|---|---|
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | Lulus; shared 156 test, app 1.613 test, 0 failure, 0 error, 1 skipped (rerun paksa) |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | `BUILD SUCCESSFUL`; APK dev/debug terbentuk, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | `BUILD SUCCESSFUL` |

Detail durasi, exit status, dan jumlah test ada di `docs/sync/upstream-v1.11-baseline.md`.

Verifikasi per ticket:

- Perubahan `app`/`shared`: minimal `:shared:jvmTest`, `:app:testDevDebugUnitTest`, `:app:assembleDevDebug`.
- Perubahan source `app`: tambah `:tv:compileDevDebugKotlin`.
- Perubahan manifest, resource, locale, atau updater: tambah `:app:lintVitalProdRelease` dan test terkait.
- Sebelum T64, pencarian package aplikasi upstream di source Kotlin/Java `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/` tidak boleh menemukan package aplikasi (kecuali komentar sejarah).

## References

- ADR-0001: rebrand Chordly.
- ADR-0002: sync upstream v1.10 cherry-pick.
- ADR-0003: sync upstream v1.10.1.
- Parent #90: sinkronisasi upstream v1.11 ke Chordly v1.9.7.
- Ticket #91: fondasi sync v1.11.
- Mapping: `docs/sync/upstream-v1.11-mapping.md`.
- Baseline: `docs/sync/upstream-v1.11-baseline.md`.
