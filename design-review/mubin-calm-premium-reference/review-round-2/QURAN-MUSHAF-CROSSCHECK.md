# Cross-check fidelity — Al-Qur’an & Mushaf terjadwal / Calm Premium Utility

Dokumen ini mencatat pemeriksaan source-level setelah migrasi `MushafScreen.kt` dan `TilawahScreen.kt`. Acuan visual utama adalah:

- `../code (7).html` — katalog Al-Qur’an dan daftar surah.
- `../code (2).html` — Mushaf terjadwal, progres khatam, dan permukaan baca.
- `../../../docs/MUBIN_DESIGN_SYSTEM.md` — token, keterbacaan Arab, dan batas ornamen.

Referensi tersebut adalah rancangan visual, bukan sumber fakta produksi. Surah contoh, ayat, halaman, persentase, streak, target, dan tanggal yang ada di HTML **tidak** dipindahkan sebagai nilai statis aplikasi.

## Struktur dan hierarki yang dipetakan

| Landmark referensi | Implementasi Android | Pemeriksaan |
|---|---|---|
| Katalog Al-Qur’an, pencarian, lanjut baca, Juz harian, dan daftar surah | `QuranBrowserContent`, `QuranCatalogHero`, `QuranCatalogSearchField`, `QuranContinueReadingCard`, `QuranDailyJuzCard`, serta `QuranSurahRow` memetakan hero forest, pencarian instan, kartu resume lokal, kartu Juz, badge geometris lembut, dan daftar 114 surah. | Jumlah, nama, jenis wahyu, nomor Juz, dan jumlah ayat tetap dari `QuranMetadata`; filter hanya bekerja pada katalog in-memory, pilihan Juz harian tetap dari fungsi lokal yang sudah ada. |
| Pembaca surah dengan header identitas surah | `QuranSurahReader` memuat satu surah dari `QuranLocalData` pada `Dispatchers.IO`; `QuranReaderContent` menangani loading, error lokal, daftar ayat, restore ayat terakhir, serta pembaruan posisi baca yang terlihat. | Tidak ada API/cloud. Tombol kembali di pembaca kembali ke katalog melalui `BackHandler`, lalu routing overlay produksi tetap ditutup oleh `MainActivity`. |
| Teks Arab yang lapang, latin, arti, dan catatan | `QuranVerseCard` memakai `QuranArabicFont` (Amiri Quran), right alignment, line height longgar, transliterasi lokal, drawer arti Indonesia, dan footnote lokal saat tersedia. | Tidak ada teks Arab, latin, arti, atau footnote yang diubah; semuanya berasal langsung dari asset Qur’an bundel. |
| Hero Mushaf dengan status bacaan, streak, dan progres | `MushafScheduleHero` menampilkan status riil `todayRead`, `currentStreak`, porsi yang dihitung, serta percent progres dari `TilawahProgressInfo`. | Tidak ada angka persentase, streak, atau surah contoh yang di-hardcode pada produksi. |
| Kartu progres khatam dan porsi harian | `KhatamProgressCard`, `TodayPortionHeader`, dan `ScheduledVerseCard` memakai kartu putih 18–20dp, metrik ringkas, Arab/latin, arti Indonesia, dan footnote lokal. | Target/deadline/kuota/sisa ayat tetap diturunkan dari `TilawahData`; teks ayat dan arti tetap dari `QuranLocalData`. |
| Aksi tandai selesai yang disengaja | `HoldToConfirmCard` mempertahankan tombol tahan lima detik, progress tampak, pembatalan saat lepas, dan pembatalan lifecycle pada `ON_STOP`. | Hanya `TilawahData.markTodayAsRead(context)` yang tetap menulis progress; panggilan ulang di hari yang sama tetap aman di store lokal. |

## Token dan density yang diperiksa

- Canvas memakai `MubinColors.WarmOffWhite` (`#F4F1EA`), kartu memakai `MubinColors.SurfaceCard` (`#FFFFFF`), dan teks UI memakai `#111815` / `#5C6661`.
- Hero memakai `MubinColors.DeepForest` (`#0F291E`); judul hero/progress memakai `MubinColors.SoftGold` (`#D4AF37`) secara hemat.
- Kartu utama menggunakan radius 16–20dp, border netral halus, elevasi 1–2dp, padding 13–17dp, dan jarak vertikal 12–14dp.
- Ornamen Canvas ber-opacity `0.045f` hanya berada pada hero forest. Tidak ada pola pada canvas off-white, kartu putih, daftar surah, atau area baca ayat.
- Font antarmuka tetap Plus Jakarta Sans via `SholatAppTheme`; font Arab tetap Amiri Quran melalui `QuranArabicFont`, dengan 28–29sp dan leading 45–46sp pada kartu ayat.
- `MainActivity`, bottom navigation lima tujuan, serta jalur overlay `showMushaf`/`showQuran` tidak diubah.

## Kontrak lokal yang dipertahankan

1. `QuranLocalData` tetap menjadi satu-satunya repository Qur’an. Pembaca umum memanggil `getSurah(context, surah.number)` dan pembaca jadwal memanggil `getPortion(context, portion)`, keduanya di `Dispatchers.IO`. Pencarian hanya memfilter `QuranMetadata` yang sudah berada di memori; tidak membaca seluruh asset atau menghubungi network.
2. `QuranMetadata` tetap menyimpan katalog 114 surah dan pemetaan Juz. Tidak ada metadata, asset JSON, atau font Qur’an yang diedit dalam migrasi ini.
3. `TilawahData` tetap memegang SharedPreferences, deadline tetap, kuota harian terdistribusi ulang, streak, porsi lintas surah, serta perlindungan `markTodayAsRead` untuk panggilan berulang di hari yang sama. `QuranReadingProgressStore` menyimpan hanya surah dan ayat terakhir pembaca umum secara lokal; ia tidak mengubah target atau progres Mushaf terjadwal.
4. Ketika porsi ditandai selesai, `getTodayPortion(context)` tetap menampilkan range yang telah selesai sampai batas hari lokal berlalu; visual tidak menggeser pengguna ke porsi esok secara prematur.
5. Tombol kembali pembaca surah mengembalikan katalog tanpa mengubah tab atau progress. Tombol kembali Mushaf menutup overlay seperti kontrak routing sebelumnya.
6. Tidak ada backend, akun, cloud sync, telemetry, audio, TTS, iklan, paywall, atau aksi baru.

## Preview, test, dan batas fidelity

- `src/debug/java/com/sholatapp/ui/screens/QuranMushafPreviews.kt` menambahkan tiga fixture in-memory: katalog dengan card lanjut baca, pembaca surah, dan Mushaf terjadwal. Fixture tidak membuka SharedPreferences, asset Android, ViewModel, GPS, sensor, alarm, atau service produksi. Ayat fixture disalin verbatim dari asset lokal hanya agar pratinjau menampilkan teks yang sah.
- `QuranMushafScreenLogicTest` memeriksa format metadata katalog, pencarian lokal berdasarkan nomor/nama Indonesia/Arab, validitas posisi lanjut baca, clamping progress bar, serta label/range porsi lintas surah. Test kontrak deadline/kuota/porsi `TilawahDataTest` yang sudah ada tetap dipertahankan.
- `scripts/validate_quran_assets.py`, `git diff --check`, parser Kotlin Tree-sitter, dan assertion source untuk jalur `QuranLocalData`, `QuranReadingProgressStore`, `TilawahData`, `ON_STOP`, serta tahan lima detik dijalankan setelah perubahan.
- Workspace tidak memiliki JDK/Android SDK/perangkat untuk compile atau inspeksi runtime lokal. Kesamaan yang dicatat di sini adalah pemeriksaan struktur, token, spacing, dan kontrak terhadap referensi; build/debug APK divalidasi melalui Android CI dan fidelity pixel-perfect tetap memerlukan inspeksi perangkat atau emulator.
