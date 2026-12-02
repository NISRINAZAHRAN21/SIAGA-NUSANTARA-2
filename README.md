# Siaga Nusantara — Proyek Android Studio

Aplikasi Android native untuk tugas akhir Pemrograman Mobile. Proyek ini dibuat dengan **Java**, komponen UI Android native, Android Manifest, dan **Gradle Kotlin DSL (`.kts`)**. Ini **bukan website**.

## Identitas warna

- Hijau tua / Forest Green: `#335749`
- Merah bunga / Flower Red: `#C9432D`
- Abu kabut / Mist Grey: `#D6D0C4`
- Cokelat tua / Wood Brown: `#4B4038`

Warna tema tersedia di `app/src/main/res/values/colors.xml`. Sebagian besar tampilan dibangun di `MainActivity.java`.

## Teknologi

- Android Studio, Java 17
- Android Gradle Plugin 8.7.3, Gradle 8.9
- compileSdk 35, minSdk 26
- AndroidX WorkManager 2.9.1
- REST API BMKG dan Open-Meteo
- GPS Android, SharedPreferences, Notification Manager

## Cara membuka proyek

1. Ekstrak ZIP.
2. Pastikan Android Studio, JDK 17, dan Android SDK Platform 35 tersedia.
3. Jika `gradle/wrapper/gradle-wrapper.jar` belum ada, buka PowerShell pada folder proyek dan jalankan:

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\setup-gradle.ps1
   ```

   Ini mengunduh Gradle Wrapper JAR resmi; internet diperlukan.
4. Android Studio > **File > Open** > pilih folder `SiagaNusantara` yang berisi `settings.gradle`.
5. Pilih Gradle JDK 17, lalu **Sync Project with Gradle Files**.
6. Buat emulator Android API 26+ melalui Device Manager atau sambungkan HP dengan USB debugging.
7. Tekan **Run ▶**.

## Membuat APK

Android Studio: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Lokasi APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

Atau PowerShell setelah wrapper siap:

```powershell
.\gradlew.bat assembleDebug
```

## Fitur

- Beranda: lokasi, peringatan cuaca lokal, cuaca model saat ini, gempa terbaru.
- Pantau: gempa M5+, gempa dirasakan, kedalaman, potensi resmi, jarak episenter, tautan peta, prakiraan 3 hari, dan CAP BMKG.
- Mitigasi: panduan gempa, tsunami, banjir, longsor, erupsi, cuaca ekstrem, kebakaran; status banjir DKI Siaga 1–4; status gunung api Level I–IV; checklist tas siaga.
- Riwayat: contoh bencana besar historis, skala dan tautan sumber.
- Kontak: 112, Damkar 113, Basarnas 115, ambulans 119, polisi 110, BNPB/Pusdalops 117, dan Damkar DKI Jakarta 021 6344579. Tombol membuka dialer, bukan menelepon otomatis.
- Setelan: GPS saat diminta, 14 kota contoh, koordinat manual, notifikasi, uji simulasi.
- Notifikasi: gempa M5+ dalam radius 150 km dan kejadian maksimal 1 jam, serta peringatan cuaca BMKG yang poligonnya mencakup koordinat tersimpan.
- WorkManager untuk pemantauan berkala saat aplikasi tidak dibuka.

## Struktur file utama

```text
SiagaNusantara/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
└── app/
    ├── build.gradle
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/id/siaga/nusantara/
        │   ├── MainActivity.java
        │   ├── Data.java
        │   ├── Monitor.java
        │   └── Content.java
        └── res/
            ├── drawable/ic_shield.xml
            └── values/
                ├── colors.xml
                └── styles.xml
```

## Pengujian manual

1. Jalankan aplikasi dengan internet. Data tampil atau aplikasi menampilkan pesan gagal.
2. Setelan > pilih kota contoh atau gunakan GPS.
3. Aktifkan notifikasi dan izinkan notifikasi pada Android 13+.
4. Tekan uji notifikasi simulasi; pesan harus menyebut SIMULASI.
5. Matikan internet dan perbarui data; aplikasi harus menampilkan kegagalan, bukan menyatakan kondisi aman.
6. Centang checklist tas siaga, tutup dan buka aplikasi, lalu pastikan pilihan tersimpan.
7. Uji tombol kontak darurat; tombol membuka dialer, bukan menelepon otomatis.

## Batasan penting

- Data gempa BMKG dirilis setelah kejadian diproses. Aplikasi ini tidak memprediksi gempa dan bukan Earthquake Early Warning (EEW) seperti sistem nasional Jepang.
- Cuaca Open-Meteo merupakan hasil model prakiraan, bukan sensor cuaca di HP.
- WorkManager memiliki interval minimum 15 menit dan dapat tertunda Android. Saat aplikasi terbuka, pemeriksaan ditargetkan sekitar 60 detik; notifikasi instan tidak dijamin.
- Pencocokan peringatan CAP membutuhkan poligon wilayah yang valid. Kegagalan feed tidak berarti aman.
- Belum ada FCM/backend push, Cell Broadcast, atau feed otomatis untuk semua jenis bencana.
- Nomor darurat dan cakupan layanan dapat berbeda menurut daerah. 112 belum tersedia di semua wilayah.
- Lokasi disimpan lokal dan digunakan untuk cuaca serta pencocokan peringatan.

## Sumber

- BMKG gempa: https://data.bmkg.go.id/gempabumi/
- BMKG peringatan cuaca: https://data.bmkg.go.id/peringatan-dini-cuaca/
- Open-Meteo: https://open-meteo.com/en/docs
- BNPB: https://www.bnpb.go.id/
- MAGMA Indonesia: https://magma.esdm.go.id/
- Basarnas: https://basarnas.go.id/p/hubungi-kami
- Layanan 112: https://layanan112.komdigi.go.id/tentang
- Jakarta Siaga 112: https://js112-bpbd.jakarta.go.id/web/
- Damkar DKI Jakarta: https://pemadam.jakarta.go.id/id/kontak

## Status validasi

File proyek dan XML diperiksa. APK belum dikompilasi atau diuji di emulator pada lingkungan pembuatan ini karena Android SDK dan dependensi Gradle tidak tersedia. Lakukan Gradle Sync dan pengujian di Android Studio sebelum dikumpulkan.


## Konfigurasi Gradle Kotlin DSL

Versi ini menggunakan:
- `settings.gradle.kts`
- `build.gradle.kts`
- `app/build.gradle.kts`

Tidak ada file `build.gradle` atau `settings.gradle` Groovy di proyek ini. Kode aplikasi tetap menggunakan Java; `.kts` hanya digunakan untuk konfigurasi Gradle. Anda tidak perlu menambahkan Kotlin plugin untuk menjalankan aplikasi Java ini.


## Pembaruan desain antarmuka

Tampilan versi ini disederhanakan agar mudah digunakan oleh berbagai usia:
- Ukuran teks dan tombol diperbesar, dengan area sentuh minimal sekitar 48–52 dp.
- Navigasi utama diringkas menjadi lima menu: Beranda, Pantau, Panduan, Riwayat, dan Lainnya.
- Kontak petugas dan pengaturan lokasi/notifikasi dikelompokkan di menu Lainnya.
- Kartu informasi dibuat lebih terang, sudut membulat, jarak antarkonten lebih lega, dan kontras teks diperjelas.
- Tombol bantuan darurat 112 diberi warna merah agar mudah dikenali.
- Ikon navigasi menggunakan vector drawable Android.
- Palette tetap memakai hijau `#335749`, merah `#C9432D`, abu `#D6D0C4`, dan cokelat `#4B4038`.

Menu Lainnya > Nomor bantuan dan petugas untuk membuka kontak. Menu Lainnya > Lokasi dan pemberitahuan untuk pengaturan GPS, kota, koordinat, dan notifikasi.
