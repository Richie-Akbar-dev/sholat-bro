# Pedoman Desain Mubin

> **Status:** kontrak desain yang wajib diikuti untuk setiap halaman, widget, Android Studio Preview, dan komponen baru Mubin.
>
> **Referensi visual utama:** [Google Stitch project](https://stitch.google.com/projects/5978063755702246811)
>
> **Arah estetika:** **Calm Premium Utility** — tenang, profesional, mudah dibaca, dan mendahulukan fungsi ibadah.

Dokumen ini menerjemahkan arahan pemilik proyek menjadi aturan implementasi yang dapat diperiksa di source. Jika ada rancangan baru yang bertentangan dengan dokumen ini, arahan desain terbaru dari pemilik proyek yang harus dipakai dan dokumen ini diperbarui bersamaan.

---

## 1. Token warna

| Peran | Nilai | Aturan pakai |
|---|---|---|
| `PrimaryDark` / hero header | `#0F291E` | Blok hero/header, navigasi gelap, atau aksen struktur utama. |
| `SoftGold` / accent | `#D4AF37` | Judul penting, teks Arab, indikator aktif, dan highlight yang bernilai. Jangan digunakan berlebihan. |
| `Canvas` | `#F4F1EA` | Latar utama halaman. Harus polos, bersih, dan bebas pola. |
| `SurfaceCard` | `#FFFFFF` | Kartu konten dengan radius `16dp–20dp`, bayangan halus, dan ruang lega. |
| `TextPrimary` | `#111815` | Informasi utama, judul konten, dan angka penting di atas canvas terang. |
| `TextSecondary` | `#5C6661` | Informasi pelengkap, label, metadata, dan teks pendukung. |

### Kontras dan keterbacaan

- Teks harus tetap mudah dibaca di atas semua latar, terutama di dalam hero hijau.
- Emas adalah aksen, bukan warna paragraf panjang pada latar terang.
- Hindari gradient ramai, efek neon, atau warna jenuh yang mengalahkan informasi ibadah.

---

## 2. Pola dan ornamen

1. Pola geometris Islami hanya boleh berada **di dalam hero/header `#0F291E`**.
2. Opacity pola di hero dibatasi **3%–5%**.
3. Pola **dilarang** pada canvas `#F4F1EA`, kartu putih, daftar, tabel jadwal, bottom sheet, dan area baca Al-Qur'an.
4. Ornamen harus bersifat dekoratif: tidak membawa informasi penting dan tidak mengurangi kontras teks.
5. Aset ornamen yang diunggah pemilik proyek tersimpan sebagai:
   - `mubin_ornament_pattern.png`
   - `mubin_ornament_leaf.png`

   Keduanya dipakai sebagai render-only asset: pola pada hero Beranda/Salat dengan opacity 4%, dan daun bertint `SoftGold` pada splash. Jangan mengubah berkas asli untuk varian warna atau crop.

---

## 3. Tipografi dan konten Arab

### Font

- Font antarmuka utama: **Plus Jakarta Sans**.
- Font Arab: font **Naskh/Uthmani** yang jelas dan nyaman dibaca.
- Font fallback hanya boleh dipakai sementara bila sumber font belum tersedia; jangan mendesain komponen baru dengan gaya tipografi yang bertentangan.

### Aturan hierarki

- Judul hero dan heading utama memakai `SoftGold` bila berada di hero hijau; heading konten memakai `TextPrimary` di atas canvas/kartu terang.
- Teks Arab diberi ukuran longgar, leading yang cukup, dan `SoftGold` sesuai konteks hero/aksen.
- Setiap teks Arab Al-Qur'an, doa, atau dzikir wajib menyertakan **transliterasi latin** dan **terjemahan bahasa Indonesia** di bawahnya.
- Jangan mengubah teks agama, transliterasi, atau arti tanpa rujukan yang diaudit.

---

## 4. Tata letak halaman

### Hero/header

Setiap halaman utama atau sub-halaman menggunakan blok hero `#0F291E` dengan sudut bawah membulat. Hero dapat memuat:

- tombol kembali pada sub-halaman;
- judul utama berwarna `SoftGold`;
- kolom pencarian bila relevan;
- chip filter kategori bila relevan;
- pola dekoratif yang mengikuti bagian 2.

Hero tidak boleh mengubah area baca menjadi padat atau menghambat aksi utama pengguna.

### Konten

- Canvas utama: `#F4F1EA`, polos. Halaman Salat adalah pengecualian terarah: kanvasnya Deep Forest penuh agar jam analog dan strip tanggal menjadi fokus; pola tetap dibatasi pada hero/header saja.
- Gunakan susunan kartu vertikal dengan jarak antar-kartu `12dp–16dp`.
- Kartu putih memiliki radius `16dp–20dp`, elevasi/bayangan halus, dan padding yang lega.
- Informasi penting harus dapat dipindai cepat: label, nilai utama, informasi pendukung, lalu aksi.

---

## 5. Navigasi informasi

Navigasi bawah utama terdiri dari lima tujuan yang simetris:

1. **Beranda**
2. **Salat**
3. **Zikir & Doa**
4. **Puasa**
5. **Pengaturan**

Aturan pengelompokan:

- **Kumpulan Doa** berada di dalam **Zikir & Doa**, bukan sebagai tab utama terpisah.
- **Mutaba'ah** dibuka dari pintasan Beranda atau sub-halaman terkait; ia bukan tab bawah utama.
- Analitik tilawah berada di **Statistik/Mutaba'ah**, bukan sebagai tujuan utama terpisah.
- Fitur tambahan harus ditempatkan di bawah salah satu lima tujuan tersebut sebelum menambah navigasi primer baru.

---

## 6. Bottom sheet, lencana, dan kontrol pendukung

### Bottom sheet

Detail atau informasi tambahan menggunakan bottom sheet dengan:

- latar `#F4F1EA`;
- sudut atas membulat;
- indikator drag di tengah atas;
- tombol tutup `X` yang jelas di kanan atas;
- konten yang tetap dapat dibaca tanpa bertabrakan dengan system bar.

### Lencana dan tag

- Gunakan bentuk pill penuh dengan warna latar lembut.
- Sertakan ikon pendukung yang jelas bila membantu pemahaman, misalnya kategori doa atau perawi hadis.
- Hindari badge yang terasa seperti iklan, gamifikasi menekan, atau notifikasi palsu.

---

## 7. Checklist implementasi

Sebelum menganggap sebuah halaman/komponen selesai, periksa:

- [ ] Canvas polos memakai `#F4F1EA`; tidak ada pola di canvas atau kartu. Halaman Salat boleh memakai Deep Forest penuh, tetapi tetap tanpa pola di luar hero/header.
- [ ] Hero memakai `#0F291E` dengan pola dekoratif maksimal 5% jika digunakan.
- [ ] Aksen emas tetap hemat dan memiliki kontras memadai.
- [ ] Kartu putih memakai radius `16dp–20dp` dan jarak vertikal `12dp–16dp`.
- [ ] Teks Arab menyertakan latin dan terjemahan bila kontennya Al-Qur'an/doa/dzikir.
- [ ] Hierarki navigasi tetap berada pada lima tujuan utama.
- [ ] Bottom sheet mengikuti bentuk, warna, drag handle, dan close action yang ditetapkan.
- [ ] Preview Android Studio yang relevan diperbarui di source set `debug`, tanpa GPS, sensor, alarm, audio, atau ViewModel production.

## 8. Penerapan bertahap

Pedoman ini mengikat semua pekerjaan baru. Layar lama tidak boleh dirombak massal tanpa review visual halaman demi halaman. Saat layar lama disentuh untuk pekerjaan baru, bagian yang terdampak harus diselaraskan dengan pedoman ini tanpa mengubah konten agama atau perilaku fungsional yang telah disetujui.
