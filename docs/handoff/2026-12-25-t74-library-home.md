# Handoff — T74 / #120: Library/Home — search + list view, chips, pill Home

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T75 / #121

## Status

- [x] Search field di Show all Playlists/Albums.
- [x] List view default + toggle grid; sort + item count satu baris; state “No results”.
- [x] Chips Playlists/Albums/Artists di Library.
- [x] Category chips Home menjadi pill.
- [x] Test JVM ditambah/diadaptasi; test/build/lint hijau dengan output nyata.
- [x] Commit kode/test dan handoff dibuat.

## Commit

- Kode + test T74: `62fed04fd2391fef56103f59acb65f55bf06bce5`
- Parent: `5ed4ea8857539b9ce910793bfdbf77c80c68874f`
- Versi tetap `1.9.7` / code `47`; bump hanya di T80 / #126.
- Tidak ada perubahan `web/`, `backend/`, `main`, Connect, desktop, updater, model, T70 lock screen, T71 smart buffering, T72 planner/loop-mix, atau T73 Karaoke fallback.

## Implementasi

### Halaman Library baru

- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/screens/SpotifyStyleLibraryPage.kt`
  - File baru; package `com.chordly`, icon Chordly, resource Chordly.
  - `usesSpotifyStylePage`: hanya shelf Playlists dan Albums.
  - `matchesLibraryQuery`: filter title + subtitle, semua kata harus cocok, case-insensitive.
  - `LibrarySearchField`: search field dengan tombol clear.
  - List view default (`LIBRARY_DEFAULT_GRID_VIEW = false`) dan toggle grid.
  - `LibrarySortViewRow`: sort + plural item count dalam satu baris.
  - `SpotifyLibraryRow`: square art 64dp, judul semibold, subtitle `Playlist • owner` / `Album • artist`, pin indicator.
  - `LibraryNoMatches`: state “No results”.
  - Key item berprefix `item:` lewat `libraryItemKey` agar tidak collide dengan row tetap.
  - `LibraryFilterChips` + helper murni `libraryFilterShelves`: Playlists selalu ada, Albums/Artists hanya jika shelf tersedia.

### Wiring Library/Home/Main

- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/screens/LibraryScreen.kt`
  - Chips Library di bawah judul saat `signedIn && state is UiState.Success`; Playlists memakai `pinnedFirst`.
  - `LibraryGridPage` menerima `onSortChange` dan memilih `SpotifyStyleLibraryPage` untuk Playlists/Albums; shelf/state lain tetap grid lama.
  - `sortedForLibrary` dijadikan `internal` untuk test.
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/screens/HomeScreen.kt`
  - `HomeChipItem` jadi pill: tinggi `34.dp`, `CircleShape`, padding horizontal `16.dp`.
  - State, urutan, fill/label, haptics, dan perilaku Home Chordly dipertahankan.
- `app/src/main/java/com/chordly/MainActivity.kt`
  - `onSortChange = AppSettings::setLibrarySort` diteruskan ke `LibraryGridPage`.
  - Sort top bar disembunyikan hanya untuk Show all yang memakai halaman style baru.
- `sharedUi/src/commonMain/composeResources/values/strings.xml`
  - 10 string/plurals baru, semuanya `translatable="false"` dengan komentar `ponytail`.
  - 21 locale tidak diubah; parity tetap T78 / #124.

### Test JVM

- `sharedUi/src/jvmTest/kotlin/com/chordly/ui/screens/LibrarySearchTest.kt`
  - Filter multi-kata, no match, pemilihan halaman, list/grid default + kolom, unique key, sort/count, chips Library.
- `sharedUi/src/jvmTest/kotlin/com/chordly/ui/screens/HomeBehaviorTest.kt`
  - Tambah test tinggi pill Home.
- Hasil: `LibrarySearchTest` 11 test, `HomeBehaviorTest` 3 test, `SharedLocaleStringsTest` 1 test; 0 failure/error.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), Gradle 8.11.1, macOS arm64.

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :sharedUi:jvmTest` | 0 | `BUILD SUCCESSFUL in 41s`; test Library/Home/locale lulus |
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL in 51s`; shared + app test lulus |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL in 43s`; APK dev/debug terbentuk, TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL in 1m 20s` |

Catatan:
- `git diff --check` bersih.
- Grep package/icon upstream di file T74 tidak menemukan sisa package aplikasi upstream.
- Warning kompilasi dan metadata dependency Kotlin yang muncul adalah warning lama; task tetap sukses.
- Untracked lama tidak dihapus atau di-stage.

## Hotspot untuk T75 / #121 — Player tablet/landscape

- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/LandscapePlayer.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/NowPlayingScreen.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/ArtworkMeshBackdrop.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerChrome.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerControls.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerHost.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerState.kt`
- `app/src/main/java/com/chordly/ui/player/AndroidPlayerHost.kt`
- `app/src/main/java/com/chordly/ui/player/CanvasArtworkPlayer.kt`

## Langkah pertama T75 / #121

1. Baca `docs/adr/0005-sync-upstream-v1.12.md`, `docs/sync/upstream-v1.12-mapping.md`, dan handoff ini.
2. Tampilkan diff upstream v1.12 untuk area player tablet/landscape dan bandingkan manual dengan implementasi Chordly.
3. Port full-screen cover, mesh live, dan legacy pane tanpa menimpa kustomisasi player Chordly; pertahankan identitas Chordly dan jangan sentuh Connect/desktop/`web/`/`backend/`.
4. Jalankan verifikasi wajib + test terkait, lalu commit dan tulis handoff T76.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Selective port per area; bukan merge/rebase.
- Skip Connect, desktop, `web/`, `backend/`.
- Jangan ubah versi sebelum T80; updater tetap ke `Callmerev95/Chordly-release`.
- Satu sesi = satu tiket; jangan push.
