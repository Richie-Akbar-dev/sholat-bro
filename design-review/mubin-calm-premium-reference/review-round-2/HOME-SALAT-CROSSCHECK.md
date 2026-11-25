# Cross-check — Beranda dan Salat Mubin

**Cakupan:** `HomeScreen.kt` dan `SalatScreen.kt`
**Status audit source:** siap untuk build/CI; evaluasi tap target dan ritme visual tetap perlu perangkat nyata.

## Keputusan ruang lingkup

Batch ini adalah penyempurnaan fidelity untuk dua surface utama yang telah memiliki alur produksi. Tidak menambah tab, provider, jadwal eksternal, konten agama, kalender resmi, atau storage baru.

- **Beranda** tetap menjadi ringkasan lokal: lokasi, salat berikutnya, countdown, jadwal, akses cepat, checklist, dan Mahfudzot.
- **Salat** tetap menjadi detail jadwal lokal: strip tujuh hari, jam analog, countdown hari ini, daftar waktu, serta status checklist yang sudah tersedia.

Referensi utama yang dipetakan adalah `code (17).html` untuk Beranda dan `code (19).html` untuk Jadwal Salat. Keduanya diterjemahkan hanya pada elemen yang memiliki data dan callback produksi.

## Pemetaan Calm Premium Utility

| Prinsip Mubin | Beranda | Salat |
| --- | --- | --- |
| Hero Deep Forest `#0F291E` | Header lokasi, tanggal, dan sapaan dengan pola emas 4% | Header lokasi, title `JADWAL SALAT`, tanggal pilihan, dan pola emas 4% |
| Soft Gold `#D4AF37` | Salat berikutnya, countdown, state prioritas, dan quick-action framing | Title, chip hari aktif, marker jam, countdown pill, dan baris salat berikutnya |
| Canvas/card | Canvas `#F4F1EA`, kartu putih 16–20dp dengan keyline netral | Surface Deep Forest dengan panel `#17382B`/`#204535` dan keyline tipis |
| Checklist | State selesai menggunakan hijau Mubin yang tenang, bukan hijau neon | Status selesai menggunakan check emas; daftar tetap read-only di screen detail |
| Keterbacaan | Copy utama dan sekunder mengikuti urutan salat → waktu → status | Hari pilihan → jam/waktu berikutnya → countdown → daftar jadwal |

Perubahan tidak memakai gradient atau dekorasi baru pada canvas. Gambar masjid Beranda dan pola hero yang sebelumnya telah diaudit tetap hanya menjadi lapisan dekoratif; informasi jadwal mempertahankan kontras sendiri.

## Kontrak yang dipertahankan

- `PrayerViewModel`, `PrayerCalculator`, `PrayerSchedule`, lokasi tersimpan, serta zona waktu jadwal tetap menjadi sumber tunggal data.
- Callback refresh lokasi, pembukaan Salat dari Beranda, akses cepat, dan toggle checklist Beranda tidak diubah.
- `PrayerCompletionPolicy` tetap menentukan kapan checklist dapat diubah; Salat hanya menampilkan status dari state yang sama.
- Strip Salat tetap menghitung tujuh hari dari zona waktu lokasi dan menggunakan kalkulator lokal untuk hari yang dipilih.
- Countdown, jam analog, jadwal Subuh, serta fallback lokasi kosong mempertahankan lifecycle yang sudah ada.
- Tidak ada network call, akun, sinkronisasi, storage, atau keputusan awal Ramadan baru.

## Validasi otomatis

`HomeSalatScreenLogicTest` menguji:

1. label tanggal dan fallback sapaan berdasarkan kalender zona waktu jadwal;
2. awal strip tujuh hari mengikuti tanggal Jakarta/WIB ketika instant perangkat masih berada pada tanggal UTC sebelumnya;
3. countdown selalu terformat dan tidak pernah bernilai negatif.

CI Android menjalankan unit test dan `assembleDebug`. Validasi statis juga memeriksa bahwa source kalkulasi, routing, dan callback existing tetap berada pada jalurnya.

## Uji perangkat nyata

Sebelum beta dinyatakan visual final, periksa pada perangkat/launcher nyata:

1. title, tanggal, dan tujuh chip hari tidak terpotong pada font normal maupun besar;
2. kontras hero, jam analog, countdown, dan baris salat aktif tetap terbaca dalam kondisi terang/gelap;
3. Beranda membuka Salat, seluruh quick action masih menuju tujuan lama, dan checklist menolak waktu salat masa depan;
4. perubahan lokasi/zona waktu mengubah tanggal header, strip Salat, countdown, dan jadwal secara serempak;
5. status checklist yang diubah dari Beranda turut terlihat pada daftar Salat setelah kembali ke aplikasi.
