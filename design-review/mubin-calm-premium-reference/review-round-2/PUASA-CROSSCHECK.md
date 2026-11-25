# Cross-check fidelity — Puasa / Calm Premium Utility

Dokumen ini mencatat pemeriksaan source-level setelah migrasi `PuasaScreen.kt`. Acuan utamanya adalah:

- `../code (4).html`
- `screen (14).png`

Kedua berkas tetap merupakan referensi desain. Angka, tanggal, dan bacaan contoh di dalamnya tidak otomatis menjadi data produksi.

## Struktur dan hierarki yang dipetakan

| Landmark referensi | Implementasi Android | Pemeriksaan |
|---|---|---|
| Brand row leaf + `PUASA` | `PuasaHeader` memakai leaf drawable produksi yang sudah ada dan title `PUASA`. | Surface putih 36dp, border halus, title forest. |
| Hero forest / countdown berbuka | `PuasaHeroCard` memakai Deep Forest, chip Hijriah, target Maghrib, tiga segmen JAM/MENIT/DETIK, progres tipis, dan footer Subuh. | Padding 20dp, radius 24dp, segment putih radius 14dp, gold progress. |
| Status puasa | `PuasaTodayCard` mempertahankan toggle `fasted_dates`; state tercatat memakai check hijau, state kosong memakai ring dashed dan CTA `Catat`. | Kartu putih radius 16dp; tidak membuat status contoh untuk tanggal lain. |
| Kalender | `PuasaCalendarCard` mempertahankan navigasi bulan, tanggal catatan lokal, hari ini, legenda, dan penanda Senin/Kamis. | Kartu putih radius 24dp, grid Senin–Minggu, Jumat gold, leading/trailing dates muted. |
| Jadwal puasa sunnah | `PuasaSunnahCard` membentuk rekomendasi Senin/Kamis dari kalender lokal; Ayyamul Bidh diberi label `tabular`. | Chip gold-soft dan badge jumlah hari dihitung saat render, bukan disalin dari mockup. |
| Statistik | `PuasaStatisticsCard` memakai jumlah dari SharedPreferences: bulan yang sedang dilihat, total, dan tahun yang sedang dilihat. | Tiga kolom, divider tipis, progres gold; tanpa target tahunan rekaan. |
| Niat & doa | Kartu mengikuti hierarchy referensi. `Doa Berbuka` dan `Lihat Semua` membuka koleksi Doa lokal yang sudah ada. | Tidak menambah teks/bacaan agama atau layanan baru. |

## Token dan density yang diperiksa

- Canvas: `MubinColors.WarmOffWhite` (`#F4F1EA`); kartu `#FFFFFF`.
- Hero: `MubinColors.DeepForest` (`#0F291E`); accent `MubinColors.SoftGold` (`#D4AF37`).
- Teks utama/sekunder: `#111815` / `#5C6661`; typography aplikasi tetap Plus Jakarta Sans.
- Card radius: 16dp untuk status, 20dp untuk section ringkas, 24dp untuk hero/kalender; padding utama 16–20dp.
- Tidak ada ornament pada canvas off-white atau kartu putih. Leaf pada brand row adalah identitas kecil, bukan background ornamental.
- Bottom navigation produksi tidak diubah; navigasi lima tujuan global tetap berada di `MainActivity`/Scaffold yang sudah disetujui.

## State dan kontrak produksi yang dipertahankan

1. `puasa_prefs` dan key `fasted_dates` tetap menjadi satu-satunya penyimpanan tracker. Toggle menulis salinan immutable set agar perubahan segera tampil di kalender dan statistik.
2. Key tanggal, waktu sekarang, kalender, dan countdown memakai timezone dari `PrayerSchedule`; fallback hanya memakai `UiState.timeZoneId` ketika jadwal belum tersedia.
3. Imsak tetap berasal dari `PrayerSchedule.imsak`, yaitu sepuluh menit sebelum Subuh, dan tidak disamakan dengan Subuh.
4. Hero mengubah state secara jujur: menuju Imsak sebelum window puasa, menuju Maghrib selama window, dan waktu berbuka setelah Maghrib.
5. Fallback tanpa lokasi tetap memiliki loading dan CTA `Perbarui Lokasi`; tidak ada API, backend, cloud, akun, telemetry, audio, maupun monetisasi baru.
6. `Doa Berbuka` menggunakan koleksi Doa lokal yang memang telah tersedia. Tidak ada bacaan `Niat Puasa` baru yang ditambahkan karena sumber lokal tervalidasi untuk bacaan tersebut belum tersedia; tile-nya tidak dibuat sebagai aksi baca palsu.

## Batas fidelity yang disengaja

- Screenshot/HTML memuat contoh tetap seperti tanggal Hijriah, `5 Hari Lagi`, target `180 hari`, dan statistik `12 / 148 / 1.024`. Produksi menggantinya dengan data tracker lokal atau perhitungan kalender saat ini; angka contoh tidak disalin.
- `HijriCalculator` yang ada di aplikasi bersifat tabular dan berkomentar bahwa observansi resmi Indonesia dapat berbeda satu hari. Karena itu chip hero dan label Ayyamul Bidh secara eksplisit bertanda `tabular`; ring tanggal di kalender hanya dipakai untuk Senin/Kamis yang berasal dari kalender sipil.
- Referensi menampilkan dua contoh state status secara bersamaan. Produksi menampilkan satu kartu yang benar-benar merepresentasikan status hari ini agar tidak menampilkan puasa contoh.
- Tombol audio/mikrofon atau perubahan global bottom nav dari mockup tidak ditambahkan.
- Preview Android Studio berada di `src/debug/.../PuasaScreenPreviews.kt`, memakai fixture in-memory dan tidak memulai ViewModel, preferences, GPS, alarm, audio, maupun service produksi.
- Tidak ada emulator/perangkat/JDK/Android SDK lokal pada workspace ini. Kesamaan struktur, token, spacing, dan state telah diperiksa terhadap sumber referensi; klaim render pixel-perfect menunggu inspeksi runtime/perangkat dan verifikasi CI compiler.
