# Rencana Beta Ramadan 1448 H — Sholat Bro

**Status:** rencana aktif
**Jenis rilis:** beta tertutup untuk pemakaian pribadi dan keluarga
**Tanggal mulai:** mengikuti pengumuman resmi awal Ramadan oleh pemerintah/Kemenag
**Bukan:** rilis publik, aplikasi iOS, layanan cloud, akun pengguna, backup, iklan, atau fitur berbayar.

---

## 1. Tujuan Beta

Membuktikan bahwa Sholat Bro dapat dipakai dengan aman dan nyaman selama Ramadan oleh pengguna nyata, dengan prioritas berikut:

1. Jadwal salat, imsak, dan Maghrib sesuai lokasi serta zona waktu pengguna.
2. Alarm, azan, notifikasi, DND, dan Widget bekerja pada perangkat Android nyata.
3. Aplikasi tetap berguna saat offline.
4. Mushaf, target khatam, dzikir, doa, Mutaba'ah, puasa, dan statistik dapat dipakai tanpa merusak data lokal.
5. Seluruh halaman dapat dibuka, dikembalikan, dan tidak memiliki tombol/aksi yang mati.

Beta ini dipakai untuk menemukan masalah nyata sebelum publikasi lebih luas.

---

## 2. Prinsip Produk yang Disepakati

| Prinsip | Keputusan |
|---|---|
| Platform | Android saja. iOS baru dibahas setidaknya satu tahun setelah beta Android dinyatakan berhasil. |
| Model aplikasi | Gratis, tanpa iklan, tanpa langganan, tanpa premium, dan tanpa paywall. |
| Privasi | Data ibadah disimpan lokal di perangkat. Tidak ada akun, cloud sync, telemetry, atau backup pada fase beta. |
| Motivasi | Mahfudzot yang sudah disiapkan pemilik aplikasi menjadi motivasi utama di aplikasi dan Widget. Tidak ada peringkat, hukuman, atau tekanan sosial. |
| Konten | Mengutamakan sumber Kemenag/instansi resmi Indonesia dan rujukan ulama Indonesia yang tepercaya. |
| Jadwal salat | Sumber resmi Kemenag bila jalur resminya telah diverifikasi; kalkulasi lokal tetap menjadi cadangan offline. |

---

## 3. Kebijakan Sumber Jadwal Salat

### Kondisi saat ini

Aplikasi saat ini memiliki kalkulator salat lokal, lokasi, zona waktu, alarm, dan cache/pengaturan lokal. Belum ada integrasi jaringan ke sumber jadwal Kemenag dan belum ada server/cloud terpisah.

### Target perilaku

Saat jalur data resmi Kemenag telah diverifikasi secara legal dan teknis, urutan otomatisnya adalah:

```text
1. Jadwal Kemenag resmi untuk lokasi dan tanggal yang valid
2. Cache jadwal Kemenag resmi yang tersimpan secara lokal untuk tanggal yang sama
3. Kalkulasi lokal perangkat sebagai cadangan offline
```

Pengguna tidak dibebani pilihan atau label teknis pada tampilan utama. Aplikasi harus tetap menyimpan asal jadwal secara internal untuk diagnosis bila ada laporan perbedaan waktu.

### Aturan keselamatan

- Jangan memakai scraping/API pihak ketiga sebagai sumber produksi tanpa izin dan verifikasi.
- Jangan memakai cache untuk tanggal atau wilayah yang salah.
- Jangan mengganti jadwal di tengah hari dengan data yang tidak valid.
- Tetap gunakan kalender dan zona waktu lokasi salat, bukan sekadar zona waktu perangkat.
- Saat akses resmi belum tersedia, kalkulator lokal adalah sumber aktif dan harus diuji terhadap jadwal setempat.

### Rujukan yang akan diverifikasi

- Bimas Islam Kemenag: `https://bimasislam.kemenag.go.id/jadwalshalat`
- Portal Bimas Islam: `https://bimasislam.kemenag.go.id/`
- Al-Qur'an Kemenag: `https://quran.kemenag.go.id/`

---

## 4. Ruang Lingkup Fitur Beta

| Area | Hal yang harus diuji |
|---|---|
| Onboarding | Nama pengguna, pemilihan azan, izin lokasi/notifikasi. |
| Beranda | Lokasi, jadwal ringkas, countdown, Mahfudzot, navigasi aksi cepat, checklist. |
| Salat | Jadwal, checklist, jam, tampilan periode waktu, salat berikutnya. |
| Lokasi & zona waktu | GPS, pembaruan lokasi, WIB/WITA/WIT, override manual, lokasi offline tersimpan. |
| Alarm & azan | Alarm waktu salat, pengingat 20 menit, azan, notifikasi, DND, restart perangkat. |
| Kiblat | Lokasi, sensor kompas, akurasi, kalibrasi, arah Ka'bah. |
| Widget 1 | Jam analog, salat berikutnya, checklist, Mahfudzot Arab. |
| Widget 2 | Ring transparan, fase waktu salat, HH:MM >= 1 jam, MM:SS < 1 jam. |
| Mushaf | Porsi harian, Arab/latin, tahan 5 detik, progres khatam. |
| Al-Qur'an | Daftar surah, ayat Arab/latin, arti accordion, font Arab. |
| Dzikir & Doa | Progress, pencarian doa, favorit, reset yang aman. |
| Puasa & Ramadan | Imsak, Maghrib, catatan puasa, penggunaan selama Ramadan. |
| Mutaba'ah & Statistik | Checklist ibadah, progres, streak, data yang tersinkron dari fitur terkait. |
| Kalender & riwayat | Kalender Hijriah, riwayat notifikasi, navigasi kembali. |

---

## 5. Standar Konten

"Konten" adalah materi tetap yang ditayangkan kepada semua pengguna, bukan lokasi atau progres pribadi pengguna.

| Kelompok konten | Status dan tindakan beta |
|---|---|
| Al-Qur'an | Pertahankan data lokal dan atribusi Kemenag yang sudah ada; audit kelengkapan aset dan lisensi. |
| Mahfudzot | Pertahankan data yang telah disiapkan pemilik aplikasi sebagai motivasi utama. |
| Doa | Audit teks Arab, latin, arti, dan tambahkan metadata sumber per doa sebelum perluasan data. |
| Dzikir | Audit bacaan, jumlah, arti, dan rujukan sebelum menambah koleksi baru. |
| Panduan ibadah | Jangan menambah materi fiqih baru tanpa sumber yang dapat ditelusuri dan persetujuan pemilik aplikasi. |
| Ramadan | Materi puasa, imsak, tarawih, dan tadarus harus dibedakan antara data resmi, panduan umum, dan pilihan pendapat fiqih. |

Sumber penjelasan agama tidak boleh dicampur tanpa konteks. Jika terdapat perbedaan pendapat, aplikasi harus memakai rujukan jelas atau menyajikannya secara hati-hati. Inventaris dan aturan audit rinci berada di `docs/CONTENT_SOURCE_AUDIT.md`.

---

## 6. Kriteria Lulus Beta

### Wajib lulus sebelum dipertimbangkan untuk publikasi

- [ ] Proyek berhasil dibangun dari PC Android/Gradle yang sesuai.
- [ ] Unit test berhasil dijalankan dan hasilnya diperiksa.
- [ ] Tidak ada crash pada alur utama selama uji keluarga.
- [ ] Jadwal salat dibandingkan dengan rujukan setempat untuk beberapa hari dan lokasi.
- [ ] Imsak, Subuh, Maghrib, dan Isya diuji pada kondisi Ramadan.
- [ ] Alarm, azan, dan notifikasi diuji ketika aplikasi ditutup/layar terkunci.
- [ ] Alarm kembali terjadwal setelah perangkat restart.
- [ ] GPS, zona waktu, dan Kiblat diuji di perangkat nyata.
- [ ] Kedua Widget dipasang dan diuji pada launcher perangkat penguji.
- [ ] Aplikasi tetap dapat membaca data lokal ketika offline.
- [ ] Mushaf, Tilawah, Dzikir, Puasa, dan Mutaba'ah tidak kehilangan data setelah aplikasi dibuka ulang.
- [ ] Seluruh halaman dan tombol navigasi utama dapat digunakan.
- [ ] Tidak ada iklan, akun, cloud sync, pembayaran, atau pengiriman data ibadah ke server.

### Tidak termasuk target beta ini

- [ ] Aplikasi iOS.
- [ ] Login, akun, atau sinkronisasi antar perangkat.
- [ ] Backup/ekspor-impor data.
- [ ] Monetisasi dalam bentuk apa pun.
- [ ] Integrasi jadwal Kemenag sebelum jalur resmi/izin teknisnya diverifikasi.

---

## 7. Format Catatan Uji Keluarga

Setiap penguji cukup mencatat secara manual:

```text
Tanggal:
Perangkat / versi Android / launcher:
Lokasi pengujian:
Internet: online / offline
Fitur yang diuji:
Hasil: lulus / gagal / membingungkan
Catatan waktu atau screenshot bila ada:
Tingkat masalah: kritis / penting / kecil
```

### Tingkat masalah

| Tingkat | Contoh | Tindakan |
|---|---|---|
| Kritis | Jadwal sangat salah, alarm gagal, aplikasi crash, data ibadah hilang. | Perbaiki sebelum beta lanjut. |
| Penting | Widget tidak update, Kiblat tidak stabil, navigasi buntu, teks salah. | Perbaiki dalam siklus beta. |
| Kecil | Jarak teks, warna, copywriting, animasi, atau ikon kurang rapi. | Kumpulkan dan rapikan setelah fitur inti aman. |

---

## 8. Urutan Pelaksanaan

```text
A. Tetapkan standar beta ini
B. Audit source dan seluruh rute halaman
C. Build/test di PC Android yang memiliki JDK dan SDK
D. Perbaiki temuan kompilasi/runtime
E. Uji perangkat pribadi
F. Uji keluarga terbatas
G. Uji skenario Ramadan
H. Evaluasi beta dan putuskan kesiapan publikasi
I. Pertimbangkan iOS minimal satu tahun setelah beta berhasil
```

---

## 9. Temuan Audit Awal Source

Audit statis awal telah menemukan hal berikut:

| Temuan | Dampak untuk beta | Tindakan |
|---|---|---|
| Semua 15 entry screen yang dideklarasikan memiliki jalur pembukaan; Statistik dibuka melalui tab di Ibadah. | Struktur navigasi tersedia untuk diuji. | Uji navigasi runtime di perangkat nyata. |
| Audit visual source terhadap rancangan v1.1 menunjukkan kontrak Widget 1/2, Mushaf, dan accordion Al-Qur'an telah ada. | Rancangan tidak sama dengan render launcher/perangkat nyata. | Uji ukuran, font Arab, transparansi, dan navigasi pada perangkat nyata. |
| Jadwal Kemenag online belum diintegrasikan. | Saat ini aplikasi mengandalkan kalkulasi lokal. | Jangan menambahkan scraping; verifikasi jalur resmi lebih dahulu. |
| `DoaData.kt` berisi teks/arti/kategori, tetapi belum memiliki metadata sumber per doa. | Konten belum dapat diaudit satu per satu. | Audit sumber sebelum perluasan atau perubahan konten doa/dzikir. |
| Kalender Hijriah memakai kalkulator tabular lokal. | Tidak boleh dijadikan penetapan resmi awal Ramadan. | Ikuti keputusan pemerintah/Kemenag untuk Ramadan dan hari besar. |
| Latar Salat pagi/siang/senja memakai gambar jarak jauh. | Tampilan dapat gagal ketika offline. | Fallback lokal `salat_malam.jpg` sudah ditambahkan di source; verifikasi perilaku offline pada perangkat nyata. |
| Alarm, azan, DND, GPS, sensor Kiblat, dan Widget menggunakan API Android nyata. | Tidak bisa dinyatakan lulus hanya dari audit source. | Uji pada perangkat fisik dan launcher penguji. |

---

## 10. Batasan Saat Ini

- Sandbox Arena tidak memiliki Java/JDK/Android SDK, jadi build APK dan pengujian Android runtime harus dijalankan di PC/warnet. Lihat `docs/ANDROID_SDK_34_READINESS.md` untuk preflight PC.
- Perilaku alarm, azan, sensor Kiblat, transparansi Widget, dan launcher tidak bisa dinyatakan lulus sebelum diuji di perangkat nyata.
- Tanggal awal Ramadan dan data penetapan resmi harus mengikuti keputusan pemerintah/Kemenag.
