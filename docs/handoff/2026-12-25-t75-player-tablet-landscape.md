# Handoff — T75 / #121: Player tablet/landscape — full-screen cover, mesh live, legacy pane

Tanggal: 2026-12-25
Branch: `sync/upstream-v1.12`
Parent: #114
Tiket berikut: T76 / #122

## Status

- [x] Cover full-screen di tablet portrait dan landscape.
- [x] Cover full-screen landscape memakai feather sisi kanan dan crop docking persegi tengah.
- [x] Mesh live mengikuti frame terbaru tanpa flicker; fade pendek linear dan blending mid-fade.
- [x] Legacy mesh mengisi semua pane tablet dan landscape, dengan atau tanpa full-screen cover.
- [x] Test JVM ditambah; test/build/lint hijau dengan output nyata.
- [x] Commit kode/test dan handoff dibuat.

## Commit

- Kode + test T75: `2cc536262cc5b55af9279251f9dec3b17dc4d517`
- Parent: `dc05fc8be1b9c490fcd695e303f2c77640369cae`
- Versi tetap `1.9.7` / code `47`; bump hanya di T80 / #126.
- Tidak ada perubahan `web/`, `backend/`, `main`, Connect, desktop, updater, model, T70 lock screen, T71 smart buffering, T72 planner/loop-mix, T73 Karaoke fallback, atau T74 Library/Home.

## Implementasi

### Player inti

- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/LandscapePlayer.kt`
  - `LandscapePlayerLayout` menerima `fullBleedArtwork` dan slot artwork dengan `PaddingValues`.
  - Cover full-bleed mengisi setengah kiri + gutter, mengikuti safe drawing insets; tinggi baris aksi diukur agar overlay tidak menutupi kontrol.
  - `LandscapeArtwork` menerima `clipEndFade`, capture frame, dan `onCoverChanged`; still art disembunyikan di bawah clip yang sudah menutup penuh.
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/ArtworkMeshBackdrop.kt`
  - `rememberArtworkMesh` publik tetap kompatibel; overload internal menerima provider frame.
  - Frame dibaca lewat `snapshotFlow` + `filterNotNull` + `conflate`: pembacaan terbaru menang, pembacaan lama tidak saling membatalkan.
  - `ArtworkMeshBackdrop` menambah mode `live`, fade linear 100ms, dan blending mesh mid-fade agar tidak melompat/flicker.
  - Fallback, cache, dan pemakaian TV tetap.
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerHost.kt`
  - `CanvasVideoSpec` dan `CanvasArtworkPlayer` menerima `endFade`.
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/NowPlayingScreen.kt`
  - Tablet portrait memakai banner full-bleed saat setting aktif dan bukan video.
  - Landscape memakai cover full-bleed, feather sisi kanan, scrim status bar, padding stats, dan crop docking persegi tengah.
  - Backdrop landscape mengikuti tema Chordly:
    - `LEGACY`: `MeshGradientBackground` mengisi semua pane tablet/landscape.
    - `DEFAULT`: mesh live di landscape full-bleed, blur cover untuk panel saat clip tidak live.
    - `SIMPLE`: perilaku blur tetap.
  - Live frame memakai interval 100ms dan capture 64px; legacy dan reduce-animation tetap 3 detik.
  - Helper murni ditambahkan untuk keputusan layout/cadence/crop dan blending piksel.
- `app/src/main/java/com/chordly/ui/player/CanvasArtworkPlayer.kt`
  - `EdgeFade` RTL-aware untuk feather sisi kanan, tersedia di RenderEffect API 31+ dan jalur saveLayer lama.
  - Capture frame periodik mengikuti `foreground`, bukan `isPlaying`, sehingga clip yang tetap loop saat musik pause tetap mengisi mesh.
  - `AndroidCanvasVideo` meneruskan `spec.endFade`. Pemanggil lock screen tidak berubah karena parameter baru default kompatibel.
- `app/src/main/java/com/chordly/ui/player/AndroidPlayerHost.kt` tidak perlu diubah.

### Test JVM

- `sharedUi/src/jvmTest/kotlin/com/chordly/ui/player/PlayerTabletLandscapeTest.kt`
  - 7 test: batas full-bleed phone/tablet, tablet hero, landscape video exclusion, legacy backdrop semua pane, cadence live/fallback, crop docking, blending piksel.
  - Semua lulus: `tests="7" skipped="0" failures="0" errors="0"`.

## Verifikasi

JDK 21 (`JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/Contents/Home`), Gradle 8.11.1, macOS arm64.

| Command | Exit | Hasil |
|---|---:|---|
| `./gradlew :sharedUi:jvmTest` | 0 | `BUILD SUCCESSFUL in 3s`; 111 test lulus termasuk 7 test T75 |
| `./gradlew :shared:jvmTest :app:testDevDebugUnitTest` | 0 | `BUILD SUCCESSFUL in 38s` |
| `./gradlew :app:assembleDevDebug :tv:compileDevDebugKotlin` | 0 | `BUILD SUCCESSFUL in 46s`; APK dev/debug dan TV compile lulus |
| `./gradlew :app:lintVitalProdRelease` | 0 | `BUILD SUCCESSFUL in 1m 19s`; warning metadata dependency lama tetap muncul |

Catatan:
- `git diff --check` bersih.
- Grep package/identitas upstream di file T75 tidak menemukan sisa package upstream.
- Untracked lama tidak dihapus atau di-stage.
- `lintVitalAnalyzeProdRelease` mencetak error metadata Kotlin dari dependency lama, tetapi task tetap `BUILD SUCCESSFUL` dan sudah ada sebelum T75.

## Hotspot untuk T76 / #122 — Holidays/Lyrics

- `app/src/main/java/com/chordly/playback/ChristmasProgress.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/components/SantaCap.kt`
- `shared/src/commonMain/kotlin/com/chordly/data/lyrics/LyricGaps.kt`
- `shared/src/commonMain/kotlin/com/chordly/data/lyrics/YouTubeLyrics.kt`
- `sharedUi/src/jvmSharedMain/kotlin/com/chordly/ui/player/PlayerLyrics.kt`
- Test terkait lyrics/playlist musiman.

## Langkah pertama T76 / #122

1. Baca issue #122, `docs/adr/0005-sync-upstream-v1.12.md`, mapping, dan handoff ini.
2. Tampilkan diff upstream v1.12 untuk area holidays/lyrics dan bandingkan manual dengan implementasi Chordly.
3. Port playlist musiman, snowfall, instrumental break, dan perubahan lirik secara selektif; pertahankan string, branding, dan perilaku lirik Chordly.
4. Jalankan verifikasi wajib, commit, tulis handoff T77, komentari #122, dan tutup completed.

## Aturan tetap

- Namespace `com.chordly`; applicationId `com.callmerev.chordly` (+ varian); Application class `ChordlyApplication`; theme `Theme.Chordly`.
- Selective port per area; bukan merge/rebase.
- Skip Connect, desktop, `web/`, `backend/`.
- Jangan ubah versi sebelum T80; updater tetap ke `Callmerev95/Chordly-release`.
- Satu sesi = satu tiket; jangan push.
