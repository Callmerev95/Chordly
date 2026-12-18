# Handoff — T52 / #97: Android Auto overhaul — 4 tab, grid, search/voice, offline

Tanggal: 2026-12-17
Branch: `sync/upstream-v1.11`
Parent: #90
Kode commit: `4c66932f8b9710d8bc51a95719ef728700d3e959`
Tiket berikut: T53 / #98

## Status

- [x] Empat tab Android Auto: Quick Picks, Recent, Liked, Library.
- [x] Library berisi Playlists, Explore, Downloads, Local music.
- [x] Grid cover Quick Picks/Recent, inline cover 320px, provider artwork Chordly.
- [x] Search dan voice dengan ranking, section, dan fallback offline.
- [x] Shuffle row untuk daftar lagu dan stale-row recovery.
- [x] Moods/genres di Library > Explore.
- [x] Offline Quick Picks, Downloads, Local music, permission notice, resume card.
- [x] Test unit dan androidTest diadaptasi ke `com.chordly`.
- [x] Build, TV compile, lint, dan compile androidTest hijau.
- [x] Commit kode dibuat.
- [ ] Handoff di-commit terpisah.
- [ ] #97 dikomentari dan ditutup.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`).

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :shared:jvmTest :sharedUi:jvmTest :app:testDevDebugUnitTest --rerun-tasks` | 0 | `BUILD SUCCESSFUL` in 2m 6s |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin :app:compileDevDebugAndroidTestKotlin` | 0 | `BUILD SUCCESSFUL` in 4m 5s; APK dev/debug terbentuk, TV compile lulus, androidTest compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL` in 2m 31s |

Jumlah test (rerun paksa):

| Modul | Suite | Test | Failure | Error | Skipped |
|---|---:|---:|---:|---:|---:|
| `:shared:jvmTest` | 32 | 189 | 0 | 0 | 0 |
| `:sharedUi:jvmTest` | 15 | 91 | 0 | 0 | 0 |
| `:app:testDevDebugUnitTest` | 197 | 1.689 | 0 | 0 | 1 |

Test baru/adaptasi yang ter-run:

- `CarArtworkTest`: 16 test, 0 failure.
- `QueueOrderTimelineTest`: 6 test, 0 failure.
- `OfflineQueryMatchesTest`: 10 test, 0 failure.
- `AutoBrowseIdTest`: 5 test, 0 failure.
- `ShortLivedCacheTest`: 3 test, 0 failure.
- `ShuffleStartIndexTest`: 3 test, 0 failure.
- `MoodMediaIdTest`: 4 test, 0 failure.
- `OfAccountTest`: 5 test, 0 failure.
- `QuickPicksTest`: 3 test, 0 failure.

Catatan: `lintVitalProdRelease` mencetak diagnostik metadata Kotlin dari cache dependency, tetapi task selesai dengan exit 0. Instrumentation test hanya dikompilasi (`compileDevDebugAndroidTestKotlin`), tidak dijalankan di perangkat.

## Hotspot dan file yang diubah

Android Auto utama:

- `app/src/main/java/com/chordly/playback/CarArtwork.kt` (baru; tanpa QR party)
- `app/src/main/java/com/chordly/playback/ShortLivedCache.kt` (baru)
- `app/src/main/java/com/chordly/playback/PlaybackService.kt`
- `app/src/main/java/com/chordly/playback/PlayerConnection.kt`
- `app/src/main/java/com/chordly/playback/StableSessionPlayer.kt`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/xml/automotive_app_desc.xml` (tetap)
- `app/src/main/baselineProfiles/car-prof.txt` (baru)
- `app/src/main/res/values/colors.xml`, `themes.xml`
- `app/src/main/res/drawable/ic_auto_tab_*.xml`, `ic_auto_row_*.xml`, `ic_auto_shuffle_*.xml`
- `app/src/main/res/values*/strings.xml` (20 locale existing; `fa`/`sv` tidak disentuh)

Shared dan dependency:

- `shared/src/jvmSharedMain/kotlin/com/chordly/data/YtMusicRepository.kt` (`quickPicksFromHome`, `MIN_QUICK_PICKS`, parameter `shelves`)
- `app/build.gradle.kts`, `tv/build.gradle.kts`, `wearos/build.gradle.kts` (Media3 `1.11.0` → `1.11.1`)

Test:

- `app/src/test/java/com/chordly/playback/AutoBrowseIdTest.kt`
- `app/src/test/java/com/chordly/playback/CarArtworkTest.kt`
- `app/src/test/java/com/chordly/playback/MoodMediaIdTest.kt`
- `app/src/test/java/com/chordly/playback/OfAccountTest.kt`
- `app/src/test/java/com/chordly/playback/OfflineQueryMatchesTest.kt`
- `app/src/test/java/com/chordly/playback/ShortLivedCacheTest.kt`
- `app/src/test/java/com/chordly/playback/ShuffleStartIndexTest.kt`
- `app/src/test/java/com/chordly/playback/QueueOrderTimelineTest.kt`
- `app/src/androidTest/java/com/chordly/AndroidAutoMediaLibraryTest.kt`
- `app/src/androidTest/java/com/chordly/AutoQueueChurnTest.kt`
- `app/src/androidTest/java/com/chordly/playback/CarArtworkProviderTest.kt`
- `app/src/androidTest/java/com/chordly/playback/StableSessionControllerTest.kt`
- `shared/src/jvmTest/kotlin/com/chordly/data/QuickPicksTest.kt`

## Catatan adaptasi `com.chordly`

- Namespace tetap `com.chordly`; applicationId, `ChordlyApplication`, `usesCleartextTraffic="false"`, FileProvider authority, dan media scheme `chordly://` tidak diubah.
- Provider cover memakai `.playback.CarArtworkProvider` dengan authority `${applicationId}.carart`; nama resource warna memakai `chordly_red` / `chordly_red_light`, tema `Theme.Chordly.Car`.
- Versi tetap `1.9.6` / code `46`; tidak ada bump versi.
- `Innertube.cookie` dipakai untuk scoping cache akun; `Innertube.identity` tidak diport karena belum ada di Chordly lokal.
- Kustomisasi T47–T51 dipertahankan: karaoke, queue repeat, full-screen, lyrics, dan kustomisasi player tidak ditimpa mentah.
- `MainViewModel.kt` tidak diubah karena tidak ada perubahan khusus Android Auto di sana.
- `AutomixModels.kt` tidak diubah karena sudah memuat hasil final T51.
- T53 party/QR tidak diport: tanpa `MEDIA_PARTY_ID`, party actions/buttons, drawable/string party, dan tanpa QR di `CarArtwork`.
- Podcast heading/`Song.isPodcast` tidak diport karena bergantung T60.
- Tidak ada perubahan pada `web/`, `backend/`, `main`, native target `chordly_*`, atau fitur T53–T55.

## Verifikasi mapping

- Pencarian package aplikasi upstream di `app/src`, `shared/src`, `sharedUi/src`, `tv/src`, `wearos/src` (Kotlin/Java): 0 hasil.
- Tidak ada nama produk upstream pada file yang ditambahkan/diubah untuk T52.
- Target native `chordly_*` tetap utuh.
- Tidak ada perubahan pada `web/`, `backend/`, `main`, atau versi aplikasi.

## Langkah pertama T53 / #98

1. Baca isu #98, ADR-0004, mapping v1.11, dan handoff ini.
2. Port Listen Together in car di atas fondasi T52: root/Library party tile, Now Playing party buttons, QR invite tile di `CarArtwork`/`CarArtworkProvider`, party strings/drawables, dan state refresh party.
3. Jangan port T54/T55 di sesi T53; jaga manifest/provider authority Chordly dan kustomisasi T47–T52.
