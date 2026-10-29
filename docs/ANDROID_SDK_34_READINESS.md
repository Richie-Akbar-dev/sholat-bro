# Kesiapan Android SDK 34 — Sholat Bro

Dokumen ini menjelaskan konfigurasi Android yang dibutuhkan untuk membangun dan menguji Sholat Bro pada PC/warnet.

## Konfigurasi source saat ini

| Komponen | Nilai | Status audit statis |
|---|---:|---|
| Gradle Wrapper | 8.7 | Selaras dengan Android Gradle Plugin 8.5.0. |
| Android Gradle Plugin | 8.5.0 | Selaras dengan compile SDK 34. |
| Kotlin | 2.0.0 | Konfigurasi Compose tersedia. |
| JDK | 17 | Wajib, sesuai `sourceCompatibility`, `targetCompatibility`, dan `jvmTarget`. |
| compile SDK | 34 | Dipertahankan untuk Beta Ramadan; jangan dinaikkan tanpa build/runtime test. |
| target SDK | 34 | Cocok dengan izin notifikasi Android 13 dan exact alarm Android 12+. |
| min SDK | 24 | Cocok dengan `RemoteViews.setChronometerCountDown` pada Widget countdown. |

## Kenapa SDK tidak dinaikkan sekarang

Menaikkan compile/target SDK tanpa perangkat dan toolchain nyata dapat memunculkan perubahan perilaku sistem—misalnya edge-to-edge, alarm, foreground service, notifikasi, dan Widget. Untuk Beta Ramadan, stabilitas SDK 34 lebih penting daripada mengejar versi Android terbaru.

## Persiapan PC/warnet

Pasang melalui Android Studio atau SDK Manager:

1. **JDK 17**.
2. **Android SDK Platform 34**.
3. **Android SDK Build-Tools 34.x**.
4. **Android SDK Platform-Tools** (`adb`).
5. Android Studio yang kompatibel dengan AGP 8.5.0 / Gradle 8.7.

Jangan commit `local.properties`; file itu bersifat khusus lokasi SDK pada satu PC dan sudah diabaikan Git.

## Preflight otomatis

Dari root repository:

### Windows

```bat
py scripts\preflight_android.py
```

atau:

```bat
python scripts\preflight_android.py
```

### Linux/macOS

```bash
python3 scripts/preflight_android.py
```

Script hanya memeriksa Java dan Android SDK. Script tidak mengubah konfigurasi PC atau mengunduh apa pun.

## Urutan test setelah preflight lulus

```bash
./gradlew testDebugUnitTest assembleDebug
```

Di Windows:

```bat
gradlew.bat testDebugUnitTest assembleDebug
```

Setelah APK berhasil dibuat, lanjutkan dengan uji perangkat nyata:

1. GPS dan zona waktu.
2. Jadwal salat dan imsak.
3. Alarm, azan, notifikasi, dan DND.
4. Restart perangkat/BootReceiver.
5. Kiblat dan kalibrasi sensor.
6. Widget 1 serta Widget 2 pada launcher perangkat.
7. Offline mode, termasuk fallback gambar halaman Salat.

## Hasil audit Arena

Arena saat ini tidak memiliki `java`, `javac`, `JAVA_HOME`, `ANDROID_HOME`, atau Android SDK. Oleh karena itu Gradle tidak dapat memulai build di lingkungan ini. Ini adalah batasan environment, bukan hasil build gagal dari source aplikasi.

## Risiko Android yang tetap perlu diuji di perangkat

- Exact alarm dapat dipengaruhi izin khusus Android 12+.
- Notifikasi membutuhkan izin Android 13+.
- Foreground azan dan DND dapat diperlakukan berbeda oleh vendor perangkat.
- Transparansi, ukuran, dan refresh Widget berbeda antar launcher.
- Tampilan Arab, font besar, layar kecil, dan mode hemat baterai tidak dapat dipastikan hanya melalui audit source.
