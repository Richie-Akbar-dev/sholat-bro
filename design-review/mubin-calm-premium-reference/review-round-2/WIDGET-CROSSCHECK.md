# Cross-check — Widget layar utama Mubin

**Cakupan:** `PrayerWidgetReceiver` (4x2) dan `PrayerCountdownWidgetReceiver` (2x2)
**Status audit source:** siap untuk build/CI; render launcher tetap perlu uji perangkat nyata.

## Keputusan ruang lingkup

Dua provider yang sudah terdaftar di manifest adalah satu-satunya surface yang dimigrasikan:

1. **Widget Salat 4x2** — jam analog, salat berikutnya, checklist, dan Mahfudzot Arab.
2. **Widget Countdown 2x2** — ring fase waktu, label, serta HH:MM atau Chronometer MM:SS.

Referensi tasbih dan gabungan salat/puasa tidak diterjemahkan menjadi provider baru. Tidak ada provider, state, storage, konfigurasi AppWidget, atau alur produksi yang mendukung fitur-fitur tersebut. Keputusan ini menjaga batas local-first dan menghindari UI demonstrasi tanpa kontrak data.

## Pemetaan Calm Premium Utility yang kompatibel dengan RemoteViews

| Prinsip Mubin | Widget 4x2 | Widget countdown 2x2 |
| --- | --- | --- |
| Deep Forest `#0F291E` | Latar opaque, sudut 24dp, keyline emas tipis | Pelat Deep Forest 38% transparan agar wallpaper tetap terbaca |
| Soft Gold `#D4AF37` | Label salat, bingkai jam, penanda prioritas | Label dan progress ring |
| Warm Off White `#F4F1EA` | Waktu, teks Arab, jarum jam utama | Angka countdown utama |
| Hierarki tenang | eyebrow → pill salat → aksi → Mahfudzot | label → waktu → suffix pada pusat ring |
| Ornamen | Tidak ditambahkan; ukuran widget terlalu sempit dan aturan Mubin membatasi ornamen di hero | Tidak ditambahkan; ring adalah indikator fungsional, bukan pola dekoratif |

`WidgetMubinPalette.kt` mengumpulkan warna Canvas/RemoteViews agar penerapan token tidak tersebar sebagai nilai ARGB yang tidak terdokumentasi. Ini sengaja tetap non-Compose karena receiver harus dapat merender ketika proses aplikasi tidak terbuka.

## Kontrak yang dipertahankan

- Jadwal tetap dihitung dari `PrayerLocationStore` + zona waktu lokasi tersimpan dan `PrayerCalculator`.
- Checklist tetap melalui `PrayerChecklistStore`, `PrayerCompletionPolicy`, dan `PrayerChecklistReceiver` internal/non-exported.
- Klik root tetap membuka tab Salat; pill, checklist, dan salinan aksi tetap memakai PendingIntent unik dengan fallback aplikasi ketika aksi belum tersedia.
- Worker 15 menit Widget 4x2, alarm non-waking Widget 2x2, batas refresh, dan Chronometer sub-jam tidak diubah.
- Metadata provider (`appwidget-provider`), ukuran, receiver export policy, routing, dan lifecycle launcher tidak diubah.
- Mahfudzot tetap memakai data lokal yang sudah ada. Tidak ada pengambilan jaringan atau storage baru.

## Validasi yang harus dilakukan

### Otomatis / statis

- `WidgetMubinPaletteTest` memeriksa token inti dan warna state checklist.
- `PrayerWidgetClockTest` yang telah ada tetap memeriksa pemetaan sudut waktu salat pada jam analog.
- Android CI menjalankan test unit dan `assembleDebug`.

### Perangkat nyata / launcher

Sandbox tidak memiliki Android SDK/emulator, sehingga penguji beta perlu memasang kedua widget pada minimal satu launcher perangkat nyata dan memeriksa:

1. Ukuran 4x2 dan 2x2 tidak memotong teks pada skala font normal dan besar.
2. Kontras Deep Forest/emas/off-white tetap terbaca pada wallpaper terang maupun gelap.
3. Transparansi 2x2 masih memperlihatkan wallpaper di luar/di dalam ring sesuai dukungan launcher.
4. Root membuka Salat, checklist hanya dapat ditoggle saat kebijakan mengizinkan, dan lokasi kosong membuka aplikasi.
5. Countdown berubah dari HH:MM ke MM:SS pada kurang dari satu jam dan refresh di batas fase/waktu salat.
6. Refresh tetap benar setelah time zone, tanggal, atau lokasi salat berubah.

Lihat juga kontrak beta Widget 1/2 di `docs/BETA_RAMADAN_1448.md`.
