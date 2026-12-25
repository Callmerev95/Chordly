# Sinkronisasi upstream v1.12: selective port, package tetap `com.chordly`

Status: diimplementasikan dan dirilis sebagai Chordly `1.9.8` / code `48`.

## Context

Chordly berada di `1.9.7` (versionCode 47) dan berbasis konten upstream `v1.11.1` pada tag `99f43f42ae37dedf3f5f021b1ede437662198f7b`. Sinkronisasi ini menargetkan Chordly `1.9.8` (versionCode 48) untuk `app`, `tv`, dan `wearos`.

Rentang upstream `v1.11.1..v1.12` (tag `v1.12` = `115cde8e55dd189baed086b0a4f4f2ac4cf13348`) mencakup 49 commit dan 185 file berubah. Distribusi file: `app` 94, `sharedUi` 37, `shared` 25, `native` 23, `backend` 2 (skip), `tv` 1, root `build.gradle.kts` 1, `README.md`/`SECURITY.md` 2.

Ini rilis fitur besar, bukan hotfix. Upstream memakai namespace `com.*` versi mereka sendiri dan Application class dengan nama produk upstream. Chordly sudah memakai namespace `com.chordly`, applicationId `com.callmerev.chordly` (beserta varian `.dev`, `.tv`, `.dev.tv`, wear), dan Application class `ChordlyApplication`. Merge atau rebase penuh berisiko menyeret rename package dan konflik rebrand.

Parent ticket: #114. Fondasi dikerjakan di T69 / #115.

## Decision

1. **Strategi: selective cherry-pick per area, bukan merge/rebase.** Commit upstream diambil per tema, lalu diadaptasi manual ke struktur `com.chordly`.
2. **Scope:** Android phone, TV, dan Wear OS (`app`, `shared`, `sharedUi`, `tv`, `wearos`, `native`).
3. **Skip:** Connect (phone/desktop), desktop, `web/`, dan `backend/`. Jangan menyalin commit atau referensi Connect.
4. **Skip migrasi update checker ke organisasi upstream.** Updater Chordly tetap memakai repo `Callmerev95/Chordly-release`, `LATEST_RELEASE_URL`/`RECENT_RELEASES_URL` Chordly, dan `UPDATE_APK_PREFIX = "tv-prod"` untuk TV. Perubahan upstream pada `AppUpdateChecker` dan penghapusan test pilihan repo upstream tidak diport.
5. **Identitas Chordly dipertahankan.** Namespace tetap `com.chordly`; applicationId tetap `com.callmerev.chordly` beserta variannya. Jangan mengikuti package upstream.
6. **Mapping namespace/class upstream → `com.chordly`** dan Application class upstream → `ChordlyApplication`. Tabel lengkap ada di `docs/sync/upstream-v1.12-mapping.md`.
7. **Version bump hanya di T80 / #126.** Sampai T80, versi tetap `1.9.7` / code 47. Target akhir `1.9.8` / code 48.
8. **Test upstream ikut diport dan diadaptasi** ke package `com.chordly`; assertion yang bergantung pada package atau nama produk upstream tidak dipertahankan mentah-mentah.
9. **Branch kerja:** `sync/upstream-v1.12`, dibuat dari `rebrand/chordly`.

## Model release

Model on-demand AutoMix dan Karaoke tidak di-bundle di APK; diunduh dari release asset repo `Callmerev95/Chordly-release`.

| Aset | Ukuran | SHA-256 |
|---|---:|---|
| `model_beat_this_final0_q8.onnx` | 23.138.816 byte | `7801f9c1adfd5ff193f37ececa3320bf1fda1ddee2bf7de341cea4c25ffd0acd` |
| `model_vocals_umxhq_int8.onnx` | 9.054.206 byte | `a2be987b55a29bc149d3a6ae99b08175d81f85ee292a8ea21f96c3a473bc94cb` |
| `model_stems_scnet_q8.onnx` | 26.844.182 byte | `2b7ea1b451dc18a4c51d25ffbd4e4b3d4570bd9a1798425ba421f05b29abede5` |

Ukuran dan hash dua model pertama mengacu pada audit rilis `1.9.7`; model ketiga mengacu pada spesifikasi #114. Ketiga file tidak ada di checkout lokal.

## Hotspot dan aturan port

| Hotspot | Lokasi utama | Risiko utama | Aturan port |
|---|---|---|---|
| Lock screen player | `app/.../ui/lockscreen/LockScreenAccess.kt`, `LockScreenActivity.kt`, `LockScreenController.kt`, `LockScreenPlayer.kt`, `sharedUi/src/androidMain/.../ui/player/LockScreenNowPlaying.kt`, `AndroidManifest.xml` | Izin `SYSTEM_ALERT_WINDOW`, activity di atas keyguard, keamanan PIN/pattern/biometric, tema | Port T70; manifest tetap `.ChordlyApplication` dan theme `Theme.Chordly`; jangan port referensi upstream; uji izin, overlay, kontrol, lirik, dan setting. |
| Smart track buffering | `app/.../playback/SmartBufferFetcher.kt`, `SmartBufferHandover.kt`, `SmartBufferProtocol.kt`, `SmartTrackBuffer.kt`, `data/settings/SmartBufferingPreference.kt`, test `Smart*` | Handover stream, seek, offline, memori, lifecycle file | Port T71; adaptasi package; pertahankan setting Chordly dan test kasus seek/offline/disconnect. |
| Automix planner | `shared/.../playback/smart/MixPlanner.kt`, `MixStrategy.kt`, `MixStyles.kt`, `TransitionPlan.kt`, `TrackAnalysis.kt`, `app/.../playback/smart/*`, `CrossfadeController.kt`, `native/loopmix/*`, `native/third_party/signalsmith-*`, `CMakeLists.txt` | Menghapus loop mix di Kotlin, native, dan CMake; perilaku mix berubah; ABI/native library | Port T72; hapus `LoopMix*`, target `chordly_loopmix`, dan pemuatan library secara konsisten; verifikasi `:shared:jvmTest`, app test, dan `tv:compileDevDebugKotlin`. |
| Karaoke fallback | `app/.../playback/karaoke/KaraokeDevice.kt`, `KaraokeMasks.kt`, `shared/.../playback/karaoke/StemSeparator.kt`, `VocalStems.kt`, `sharedUi/.../KaraokeControl.kt`, test `VocalStemsTest.kt` | Fallback vocals-only, timing attempt kedua, retime, model stems | Port T73; jaga ukuran/hash `model_stems_scnet_q8.onnx`; adaptasi package dan test. |
| Library/Home | `sharedUi/.../ui/screens/HomeScreen.kt`, `LibraryScreen.kt`, halaman list library baru, `sharedUi/.../LibrarySearchTest.kt` | UI custom Chordly dan state Home/Library tertimpa; string branding | Port T74; bandingkan manual; pertahankan state, string, dan perilaku branding Chordly. |
| Player tablet/landscape | `sharedUi/.../ui/player/LandscapePlayer.kt`, `NowPlayingScreen.kt`, `ArtworkMeshBackdrop.kt`, `PlayerChrome.kt`, `PlayerControls.kt`, `PlayerHost.kt`, `PlayerState.kt`, `app/.../AndroidPlayerHost.kt`, `CanvasArtworkPlayer.kt` | Layout tablet/landscape, full-screen cover, mesh live, backdrop legacy | Port T75; pertahankan kustomisasi player Chordly; cek TV compile dan layout. |
| Holidays/Lyrics | `app/.../playback/ChristmasProgress.kt`, `sharedUi/.../ui/components/SantaCap.kt`, `shared/.../data/lyrics/LyricGaps.kt`, `YouTubeLyrics.kt`, `sharedUi/.../PlayerLyrics.kt` | Playlist musiman, snowfall, instrumental break, lirik | Port T76; jaga perilaku lirik dan string Chordly; adaptasi test. |
| Discord/Addons | `app/.../auth/DiscordLoginScreen.kt`, `data/discord/DiscordRPC.kt`, `SuperProperties.kt`, `data/sources/addon/AddonClient.kt`, `shared/.../com/my/kizzy/gateway/DiscordWebSocket.kt`, `KizzyRPC.kt`, test terkait | Rate-limit tidak memblokir, Rich Presence, manifest preload, SharedCalls | Port T77; path pihak ketiga `com/my/kizzy` tidak di-rename; adaptasi package aplikasi. |
| Localization | `app/src/main/res/values-*`, `sharedUi/src/commonMain/composeResources/values-*`, `locales_config.xml` | Parity 21 locale, string branding tertimpa, font | Port T78; pertahankan 21 locale parity, font Vazirmatn, dan string Chordly. |
| Verifikasi/release | seluruh tree Android | Regresi lintas modul dan release | T79 verifikasi penuh + smoke; T80 bump `1.9.8` / code 48, 3 model, release notes, tag. |

Hotspot tambahan yang perlu dijaga setiap port:

- `app/src/main/AndroidManifest.xml`, `tv/src/main/AndroidManifest.xml`, `wearos/src/main/AndroidManifest.xml`: Application class harus tetap `.ChordlyApplication`; jangan bawa applicationId, authority, atau theme upstream.
- `app/src/main/res/xml/backup_rules.xml` dan `data_extraction_rules.xml`: exclusion baru upstream di-rename ke `chordly_*`; pertahankan legacy exclusion tester yang sudah ada.
- `app/src/main/cpp/CMakeLists.txt` dan `native/**`: target `chordly_*`, `System.loadLibrary("chordly_*")`, dan `Java_com_chordly_*`.
- `tv` mengompilasi source `app/src/main/java` lewat `srcDir`; setiap perubahan source `app` wajib dicek dengan `:tv:compileDevDebugKotlin`.
- `wearos/protocol/` memakai package `com.chordly.wear`; capability Data Layer harus identik kedua sisi.
- `app/build.gradle.kts`, `tv/build.gradle.kts`, `wearos/build.gradle.kts`: dependency baru boleh masuk bila dibutuhkan fitur; namespace/applicationId/version tetap Chordly.
- Direktori pihak ketiga tidak di-rename: `app/src/main/java/androidx/`, `app/src/main/java/org/schabi/`, `shared/src/jvmSharedMain/kotlin/com/my/kizzy/`.

## Risiko

- **Konflik rebrand berulang.** Setiap file upstream yang menyebut package atau class upstream harus diubah manual; 183 file area Android relevan berarti kerja adaptasi tersebar di tiket T70–T78.
- **Keamanan lock screen.** Izin overlay dan activity di atas keyguard berisiko melewati proteksi perangkat atau membocorkan UI saat terkunci. Port T70 harus memverifikasi PIN/pattern/biometric tetap menjaga.
- **Penghapusan loop mix.** T72 menghapus kode Kotlin, native renderer, header pihak ketiga, dan target CMake; sisa referensi `chordly_loopmix` atau `LoopMix*` dapat merusak build atau runtime.
- **Fitur Connect tertinggal.** Connect di-skip; jangan biarkan referensi, string, atau dependency yang menggantung setelah port komponen terkait.
- **Regresi custom Chordly.** Home, Library, queue/player, fullscreen, lyrics, dan pengaturan Chordly dapat tertimpa bila file upstream disalin mentah.
- **Build TV/Wear rusak diam-diam.** Source `app` dipakai bersama `tv`; protocol `wearos` dipakai kedua sisi.
- **Karaoke dan model.** Perubahan pipeline fallback dan native harus konsisten; nama aset, ukuran, dan hash model mudah salah.
- **Updater.** Jangan port migrasi repo upstream; `AppUpdateChecker` Chordly harus tetap mengarah ke `Callmerev95/Chordly-release` dan prefix TV `tv-prod`.
- **Localization.** 21 locale harus parity; string lama dan font Vazirmatn bisa hilang.
- **Urutan tiket.** T78 butuh T70–T77; T79 butuh T70–T78; T80 butuh T79. Jangan mulai sebelum blocker selesai.

## Konsekuensi

- Riwayat git tetap bersih: tidak ada commit rename package besar.
- Setiap ticket fitur menyatakan test/build yang relevan dan menempelkan output nyata.
- `tv` dan `wearos` ikut diverifikasi setiap ada perubahan `app` atau `shared`.
- Baseline T69 tercatat di `docs/sync/upstream-v1.12-baseline.md` dan tidak mengubah perilaku aplikasi.
- Verifikasi penuh + smoke device ada di T79 / #125; bump versi, release notes, dan tag ada di T80 / #126.

## Verification

Baseline T69 pada `9a5dbf70` dengan JDK Temurin 21.0.13+9:

| Command | Hasil |
|---|---|
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | Lulus; shared 41 suite / 255 test, app 215 suite / 1.839 test, 0 failure, 0 error, 1 skipped (rerun paksa) |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | `BUILD SUCCESSFUL`; APK dev/debug terbentuk, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | `BUILD SUCCESSFUL` |

Detail durasi, exit status, dan jumlah test ada di `docs/sync/upstream-v1.12-baseline.md`.

Verifikasi per ticket:

- Perubahan `app`/`shared`: minimal `:shared:jvmTest`, `:app:testDevDebugUnitTest`, `:app:assembleDevDebug`.
- Perubahan source `app`: tambah `:tv:compileDevDebugKotlin`.
- Perubahan manifest, resource, locale, atau updater: tambah `:app:lintVitalProdRelease` dan test terkait.
- Sebelum T79, pencarian package aplikasi upstream di source Kotlin/Java `app/`, `shared/`, `sharedUi/`, `tv/`, `wearos/` tidak boleh menemukan package aplikasi (kecuali komentar sejarah).

## References

- ADR-0001: rebrand Chordly.
- ADR-0002: sync upstream v1.10 cherry-pick.
- ADR-0003: sync upstream v1.10.1.
- ADR-0004: sync upstream v1.11.
- Parent #114: sinkronisasi upstream v1.12 ke Chordly v1.9.8.
- Ticket #115: fondasi sync v1.12.
- Mapping: `docs/sync/upstream-v1.12-mapping.md`.
- Baseline: `docs/sync/upstream-v1.12-baseline.md`.
