# Analisis referensi Calm Premium Utility — Zikir & Doa

Dokumen ini mencatat pembacaan dari lampiran pengguna sebelum migrasi visual modul Zikir & Doa. Semua HTML dan gambar mentah disimpan di folder yang sama; tidak satu pun adalah aset produksi Android secara otomatis.

## Referensi yang dipakai untuk modul ini

| Berkas | Peran yang diambil |
|---|---|
| `code (6).html` | Zikir berbasis daftar: hero Deep Forest, chip kategori, kartu progres, kartu dzikir putih. |
| `code (16).html` | Mode fokus tasbih: hitungan emas, kartu Arab/latin/arti, dan tindakan berukuran nyaman disentuh. |
| `code.html` | Kumpulan Doa: hero, pencarian yang bertumpuk di bawah hero, filter chip, kartu favorit, dan accordion terbuka/tertutup. |

HTML referensi memuat bottom navigation dan tombol audio/mikrofon contoh. Keduanya **bukan** instruksi untuk menambah navigasi atau layanan audio baru: navigasi produksi tetap lima tujuan yang sudah disetujui, sedangkan audio/speech tidak ditambahkan pada migrasi ini.

## Token dan struktur yang diekstrak

- Canvas: `#F4F1EA` / warm off-white, tanpa ornamen.
- Hero: Deep Forest `#0F291E`, radius bawah sekitar `28dp`.
- Aksen: Soft Gold `#D4AF37`; emas dipakai untuk state aktif, judul hero, dan progres—bukan paragraf panjang.
- Kartu: putih, radius `16dp–20dp`, border/elevasi sangat halus, padding lega (`16dp–20dp`).
- Tipografi antarmuka: Plus Jakarta Sans; teks Arab memakai font Naskh lokal yang tersedia dan ruang baris longgar.
- Pola: ornament Mubin hanya di hero, ditint Soft Gold pada opacity 4%.
- Interaksi: chip kategori horizontal; progres harus cepat dipindai; favorit, pencarian, accordion, dan counter tetap merupakan aksi utama.

## Keputusan implementasi untuk Android

1. `DzikirScreen.kt` mempertahankan SharedPreferences, batas jendela Dzikir Setelah Salat, fungsi getar saat hitungan bertambah, serta callback Al-Qur'an/Doa.
2. `DoaScreen.kt` mempertahankan pencarian lokal, filter kategori, status favorit SharedPreferences, dan accordion per doa.
3. Teks agama dari `DzikirData` dan `DoaData` tidak diubah. Perubahan hanya layout, hierarki, warna, ukuran, dan aksesibilitas baca.
4. Tidak ada API, backend, microphone, TTS, atau audio baru.
5. PNG `screen.png` dan `screen-2.png` cocok secara checksum dengan ornamen produksi yang telah didokumentasikan. Berkas sumber tetap tidak diubah; hanya drawable produksi yang sudah ada dirender pada hero.
