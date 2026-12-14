# 🛍️ Trifhop

**Platform e-commerce thrift** dengan web admin Laravel dan aplikasi Android Kotlin/Compose.
Proyek ini mencakup katalog, moderasi produk konsinyasi, cart, checkout, pembayaran Midtrans
sandbox, pemrosesan pesanan, wallet, dan laporan penjualan.

![Dashboard admin Trifhop](DOKUMENTASI/screenshots/dashboard-light.png)

## 🚀 Mulai cepat

```powershell
cd trifhop
php artisan config:clear
php artisan serve --host=0.0.0.0 --port=8000
```

Buka `http://127.0.0.1:8000/` dan masuk sebagai admin.

> Jika baru mengekstrak ZIP submit (folder `vendor` dan database tidak disertakan), jalankan
> dulu: `composer install`, salin `.env.example` menjadi `.env`, `php artisan key:generate`,
> buat file kosong `database/database.sqlite`, lalu `php artisan migrate --seed` dan
> `php artisan storage:link`. Aset admin sudah dibangun di `public/build`; setelah mengubah
> Blade/CSS/JS, jalankan `npm ci` lalu `npm run build` di folder `trifhop`.

| Peran | Email | Password |
|---|---|---|
| Admin | `admin@trifhop.com` | `Trifhop#Admin2026` |
| Customer | `customer@test.com` | `Trifhop#Customer2026` |

> Kredensial ini hanya untuk demo. Ganti sebelum proyek dipublikasikan.

## 📱 Menjalankan aplikasi Android

APK saat ini memakai **Mode.LAN** ke `http://192.168.20.26:8000/`. HP dan laptop harus
terhubung ke **WiFi yang sama**, dan backend dijalankan dengan host `0.0.0.0`.

1. Jalankan backend: `cd trifhop; php artisan serve --host=0.0.0.0 --port=8000`.
2. Pastikan HP dan laptop satu WiFi, lalu buka `frontend apk` di Android Studio dan
   **Run 'app'** pada HP.
3. Jika IP laptop berubah, jalankan `powershell -ExecutionPolicy Bypass -File .\update-server-ip.ps1`
   dari folder proyek, lalu `php artisan config:clear` dan build ulang APK. Script ini
   menyamakan `APP_URL` dan `LAN_IP` secara otomatis.

Jika memakai kabel USB dan tidak mau bergantung pada WiFi, ubah `MODE` di
`ApiConfig.kt` menjadi `Mode.USB`, lalu jalankan `adb reverse tcp:8000 tcp:8000`
(atau biarkan task Gradle `adbReverse` melakukannya saat build). Untuk Android Emulator,
pakai `Mode.EMULATOR`.

## 📚 Dokumentasi penilaian

Mulai dari **[DOKUMENTASI/README.md](DOKUMENTASI/README.md)**. Isinya:

| Dokumen | Untuk apa |
|---|---|
| [Profil proyek](DOKUMENTASI/01-PROFIL-PROYEK.md) | Identitas, teknologi, fitur, instalasi |
| [Arsitektur & database](DOKUMENTASI/02-ARSITEKTUR-DAN-DATABASE.md) | Diagram, ERD, aturan bisnis |
| [API](DOKUMENTASI/03-API.md) | Endpoint, contoh request, Postman |
| [Alur demo](DOKUMENTASI/04-ALUR-DEMO-10-MENIT.md) | Naskah presentasi 10 menit |
| [Pengujian](DOKUMENTASI/05-PENGUJIAN.md) | Hasil test otomatis dan manual |
| [Daftar fitur](DOKUMENTASI/06-DAFTAR-FITUR.md) | Keterlacakan fitur ke route/bukti |
| [Catatan penilai](DOKUMENTASI/07-CATATAN-PENILAI.md) | Penilaian mandiri dan checklist |
| [Keamanan & submit](DOKUMENTASI/08-KEAMANAN-DAN-SUBMIT.md) | Rotasi kredensial dan paket ZIP aman |
| [Postman](DOKUMENTASI/postman/Trifhop-API.postman_collection.json) | Koleksi API siap impor |

Dokumentasi OTP: [OTP_REGISTRASI.md](OTP_REGISTRASI.md).

## ✨ Fitur utama

**Web admin**

- Dasbor KPI dan grafik penjualan.
- Katalog, kategori, pencarian/filter, dan gambar produk.
- Moderasi produk konsinyasi (setujui/tolak).
- Pesanan: filter, detail, ubah status, batal/refund, ekspor CSV.
- Kupon, pelanggan, pengaturan toko.
- Laporan periode: KPI, tren, kategori, produk terlaris, cetak, CSV, dan PDF.
- Mode gelap dan layout responsif desktop/tablet/mobile.

**Aplikasi Android**

- Registrasi OTP email, login, logout, lupa password.
- Home, explore, pencarian, detail produk, ulasan.
- Wishlist, cart, checkout, kupon, poin.
- Pembayaran Midtrans sandbox dan pelacakan pesanan.
- Konsinyasi, wallet, chat/penawaran, notifikasi.

## 🧱 Teknologi

| Lapisan | Teknologi |
|---|---|
| Backend | Laravel 12, PHP 8.2+ |
| Autentikasi API | Laravel Sanctum |
| Web | Blade, Tailwind CSS + Chart.js (Vite, aset lokal) |
| Database demo | SQLite |
| Android | Kotlin 2.0.21, Jetpack Compose, Retrofit |
| Pembayaran | Midtrans sandbox |

## 🗂️ Struktur singkat

```text
trifhop/          Backend Laravel + web admin
frontend apk/     Aplikasi Android
e2e/              UI smoke Playwright admin
.github/          Pipeline CI
DOKUMENTASI/      Paket dokumentasi penilaian
```

## 🧪 Pengujian

```powershell
cd trifhop
php artisan test --compact

# UI smoke (server harus aktif; terminal lain)
cd ..\e2e
$env:PLAYWRIGHT_CHANNEL='chrome'
npx playwright test
```

Status terakhir: **42 test lulus, 203 assertion**, plus **2 UI smoke admin lulus**. Rincian
ada di [DOKUMENTASI/05-PENGUJIAN.md](DOKUMENTASI/05-PENGUJIAN.md). CI otomatis tersedia di
`.github/workflows/ci.yml`.

## ⚠️ Batasan dan keamanan

- Database demo memakai SQLite; query tren bulanan perlu disesuaikan jika pindah ke MySQL.
- Aset admin (Tailwind, Chart.js, font, ikon) dan gambar seed produk disimpan lokal; halaman
  admin tidak memuat CDN. Internet hanya diperlukan untuk Midtrans/OTP dan sinkronisasi Android.
- Pembayaran memakai Midtrans **sandbox**, bukan uang nyata.
- Jangan menyertakan `.env` berisi kredensial asli. `APP_KEY` dan password demo sudah dirotasi;
  kredensial Midtrans/SMTP harus dicabut manual di dashboard layanan.
- Buat paket submit dengan `DOKUMENTASI/scripts/paket-submit.ps1`; script memeriksa agar
  `.env` tidak masuk ZIP.
- File APK debug: `frontend apk/app/build/outputs/apk/debug/app-debug.apk`.
