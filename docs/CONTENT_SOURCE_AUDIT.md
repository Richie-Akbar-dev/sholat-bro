# Audit Sumber Konten — Sholat Bro

**Tujuan:** memastikan materi agama yang ditampilkan kepada pengguna dapat ditelusuri sumbernya sebelum Beta Ramadan 1448 H.
**Prinsip:** audit tidak mengubah teks Arab, latin, arti, atau Mahfudzot tanpa sumber dan persetujuan yang jelas.

---

## 1. Arti "Konten" dalam Aplikasi

Konten adalah materi tetap yang ditampilkan kepada semua pengguna. Konten berbeda dari data pribadi pengguna.

| Kategori | Contoh | Bukan contoh |
|---|---|---|
| Konten | Ayat Al-Qur'an, terjemahan, doa, dzikir, Mahfudzot, panduan Ramadan. | Lokasi GPS, checklist pribadi, target khatam pengguna, riwayat notifikasi. |
| Data sistem | Jadwal salat, zona waktu, status alarm. | Teks doa atau penjelasan ibadah. |
| Data pribadi | Favorit doa, progres dzikir, Mutaba'ah, puasa. | Materi doa yang tersedia untuk semua pengguna. |

---

## 2. Inventaris Saat Ini

| Materi | Lokasi source | Kondisi sumber saat ini | Status Beta |
|---|---|---|---|
| Al-Qur'an: Arab, latin, terjemahan | `app/src/main/assets/quran/` (114 berkas surah) | Ada `ATTRIBUTION.txt` yang menyebut Quran Kemenag/Mushaf Standar Indonesia dan snapshot sumber. | Pertahankan; verifikasi syarat penggunaan snapshot sebelum distribusi baru. |
| Metadata surah | `QuranMetadata.kt` | Metadata lokal. | Cocokkan dengan data Al-Qur'an saat audit penuh. |
| Mahfudzot | `MahfudzotData.kt` | Koleksi yang disiapkan pemilik aplikasi; belum ada metadata sumber per butir. | Tetap dipakai sebagai motivasi utama; jangan ubah massal pada fase beta. |
| Doa | `DoaData.kt` (35 butir) | Memiliki Arab, latin, arti, kategori, tetapi model `DoaItem` belum memiliki sumber/referensi. | Audit satu per satu sebelum perluasan koleksi atau klaim keagamaan tambahan. |
| Dzikir | `DzikirScreen.kt` dan data terkait | Perlu inventaris referensi terpisah. | Audit sebelum menambah bacaan/keutamaan baru. |
| Kalender Hijriah/Ramadan | `KalenderScreen.kt` | Kalkulator tabular lokal, bukan penetapan resmi pemerintah. | Jangan gunakan untuk menyatakan awal Ramadan/hari besar resmi. |

---

## 3. Standar Sumber yang Disepakati

### Sumber utama

1. **Kemenag RI / Bimas Islam** untuk jadwal dan informasi resmi Indonesia.
2. **Quran Kemenag / Mushaf Standar Indonesia** untuk data Al-Qur'an yang sudah dipakai aplikasi.
3. Rujukan **ulama atau lembaga Islam Indonesia tepercaya** untuk penjelasan, dengan referensi yang dapat ditelusuri.

### Rujukan yang perlu diverifikasi sebelum dipakai dalam aplikasi

- Bimas Islam Kemenag: `https://bimasislam.kemenag.go.id/`
- Jadwal Salat Bimas Islam: `https://bimasislam.kemenag.go.id/jadwalshalat`
- Al-Qur'an Kemenag: `https://quran.kemenag.go.id/`
- Majelis Ulama Indonesia: `https://mui.or.id/`
- NU Online: `https://nu.or.id/`
- Muhammadiyah: `https://muhammadiyah.or.id/`

Tautan di atas bukan alasan untuk menyalin konten secara otomatis. Syarat penggunaan, konteks, dan keabsahan sumber tiap materi tetap harus diperiksa.

---

## 4. Metadata yang Dibutuhkan untuk Konten Baru atau yang Direvisi

Setiap doa, dzikir, atau panduan baru seharusnya memiliki data berikut:

```text
Judul
Teks Arab
Latin
Arti Indonesia
Jenis: doa / dzikir / ayat / panduan
Sumber utama
Referensi: surah-ayat, kitab, atau nomor hadis bila tersedia
Catatan perbedaan pendapat (jika relevan)
Status audit: belum diperiksa / diperiksa / disetujui pemilik aplikasi
```

Metadata ini dapat disimpan di source, tetapi tidak wajib ditampilkan penuh kepada pengguna pada fase beta. Jika kelak diperlukan, aplikasi dapat menyediakan tombol "Sumber" pada halaman detail.

---

## 4.1 Rujukan Hadis pada Detail Notifikasi Salat

Detail notifikasi di `PrayerNotificationDetailSheet.kt` memakai dua teks hadis
ringkas yang referensinya ditampilkan bersama teks. Keduanya dibatasi sesuai
konteksnya; hadis tentang Subuh dan Ashar **tidak** dipakai sebagai keutamaan
khusus untuk seluruh waktu salat.

| Konteks tampilan | Referensi yang ditampilkan | Catatan audit |
|---|---|---|
| Notifikasi Subuh atau Ashar | HR. Bukhari no. 574 dan Muslim no. 635 — “dua waktu dingin” | Rujukan berasal dari dua kitab Sahih; teks Indonesia harus tetap menyebut Subuh dan Ashar. |
| Notifikasi Dzuhur, Maghrib, atau Isya | HR. Bukhari no. 645 — keutamaan salat berjamaah | Keutamaan berjamaah bersifat umum, sehingga tidak diklaim sebagai keutamaan waktu salat tertentu. |

Status implementasi: referensi kitab dan nomor ditampilkan langsung kepada
pengguna beserta penanda “Shahih”. Bila teks Arab, terjemahan, atau nomor hadis
diubah, audit ini harus diperbarui terlebih dahulu dan jangan mengganti konteks
hadis dengan klaim keutamaan baru.

---

## 5. Aturan Khusus Mahfudzot

- Mahfudzot yang telah disiapkan pemilik aplikasi tetap menjadi koleksi motivasi utama.
- Tidak semua Mahfudzot harus diperlakukan sebagai hadis atau dalil fiqih.
- Jika suatu Mahfudzot berasal dari ayat atau hadis, sumbernya dapat ditambahkan saat audit tanpa mengubah fungsi motivasinya.
- Jangan membuat klaim "hadis sahih" atau hukum agama hanya dari teks pendek tanpa verifikasi.
- Penggunaan pada Widget dan Beranda tetap diperbolehkan selama teks dan arti telah disetujui pemilik aplikasi.

---

## 6. Urutan Audit Konten Setelah Fondasi Salat Stabil

```text
1. Pastikan atribusi Al-Qur'an dan lisensi aset tetap tersimpan
2. Inventaris dan audit Dzikir yang sudah tampil
3. Audit 35 doa yang sudah ada, satu kelompok kategori per waktu
4. Tambahkan metadata sumber untuk materi yang telah diverifikasi
5. Audit Mahfudzot hanya bila ada klaim ayat/hadis atau teks perlu koreksi
6. Baru tambahkan konten Ramadan, ibadah sunnah, atau pembelajaran baru
```

---

## 7. Di Luar Scope Beta Saat Ini

- Menambah ratusan doa/dzikir baru.
- Menulis fatwa atau memutuskan perbedaan pendapat fiqih.
- Menyalin konten pihak lain tanpa memeriksa penggunaan dan atribusi.
- Mengubah Mahfudzot yang telah disiapkan pemilik aplikasi secara massal.
