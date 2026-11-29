# 📚 Paket Dokumentasi Trifhop

Dokumen ini disusun agar **penilai, guru pembimbing, atau penguji** dapat memahami dan
mendemonstrasikan proyek Trifhop tanpa harus membaca seluruh source code terlebih dahulu.

> **Status proyek:** aplikasi web admin dan aplikasi Android berjalan, teruji secara otomatis,
> serta siap didemokan pada lingkungan lokal. Dokumen ini adalah sumber informasi utama
> untuk penilaian; README utama sengaja dibuat ringkas dan mengarah ke sini.

---

## 🚀 Mulai cepat

| Kebutuhan | Nilai |
|---|---|
| Web admin | `http://127.0.0.1:8000/` |
| Login alternatif | `http://127.0.0.1:8000/login` atau `/admin/login` |
| API | `http://127.0.0.1:8000/api` |
| Admin demo | `admin@trifhop.com` / `Trifhop#Admin2026` |
| Customer demo | `customer@test.com` / `Trifhop#Customer2026` |
| Database demo | SQLite: `trifhop/database/database.sqlite` |
| APK debug | `frontend apk/app/build/outputs/apk/debug/app-debug.apk` |

Jalankan backend:

```powershell
cd trifhop
php artisan config:clear
php artisan serve --host=0.0.0.0 --port=8000
```

Jika memakai ZIP submit (tanpa `vendor` dan database), siapkan sekali:

```powershell
cd trifhop
composer install
Copy-Item .env.example .env
php artisan key:generate
New-Item -ItemType File database/database.sqlite -Force
php artisan migrate --seed
php artisan storage:link
```

Aset admin sudah dibangun di `trifhop/public/build`; setelah mengubah Blade/CSS/JS jalankan
`npm ci` dan `npm run build` di folder `trifhop`. Panduan lengkap: [01-PROFIL-PROYEK.md](01-PROFIL-PROYEK.md).

---

## 🗂️ Peta dokumen

| Dokumen | Isi |
|---|---|
| [01-PROFIL-PROYEK.md](01-PROFIL-PROYEK.md) | Identitas, tujuan, teknologi, fitur, instalasi, dan batasan |
| [02-ARSITEKTUR-DAN-DATABASE.md](02-ARSITEKTUR-DAN-DATABASE.md) | Arsitektur, alur data, ERD, tabel utama, dan aturan bisnis |
| [03-API.md](03-API.md) | Autentikasi, daftar endpoint, contoh request/response, dan Postman |
| [04-ALUR-DEMO-10-MENIT.md](04-ALUR-DEMO-10-MENIT.md) | Skenario demo untuk penguji, termasuk fallback |
| [05-PENGUJIAN.md](05-PENGUJIAN.md) | Hasil automated test, pengujian manual, dan bukti non-fungsional |
| [06-DAFTAR-FITUR.md](06-DAFTAR-FITUR.md) | Matriks keterlacakan fitur → halaman/route → bukti |
| [07-CATATAN-PENILAI.md](07-CATATAN-PENILAI.md) | Penilaian mandiri, kekuatan, risiko, dan checklist sebelum submit |
| [08-KEAMANAN-DAN-SUBMIT.md](08-KEAMANAN-DAN-SUBMIT.md) | Rotasi kredensial, aturan `.env`, dan pembuatan ZIP submit |
| [scripts/paket-submit.ps1](scripts/paket-submit.ps1) | Script paket submit yang memeriksa `.env` |
| [postman/Trifhop-API.postman_collection.json](postman/Trifhop-API.postman_collection.json) | Koleksi Postman siap impor |
| [screenshots/](screenshots/) | Tangkapan layar admin untuk lampiran |
| [arsip/README-LAMA.md](arsip/README-LAMA.md) | README panjang versi sebelumnya (arsip) |

---

## 🧭 Ringkasan proyek

Trifhop adalah platform **thrift/e-commerce** dengan dua antarmuka:

1. **Web admin Laravel** — dashboard, katalog, moderasi konsinyasi, kategori, kupon,
   pelanggan, pesanan, laporan, dan pengaturan toko.
2. **Aplikasi Android Kotlin/Compose** — registrasi OTP, login, katalog, pencarian,
   wishlist, cart, checkout, pelacakan pesanan, profil, konsinyasi, wallet, dan notifikasi.

Backend menyediakan **114 route** (43 web + 71 API) dan dilengkapi pengujian otomatis untuk
alur kritis: autentikasi OTP, status pesanan, pembatalan, wallet konsinyasi, laporan, dan filter admin.

**Stack utama:** Laravel 12, PHP 8.2+, SQLite (pengembangan), Sanctum, Blade + Tailwind
dan Chart.js yang dibangun lokal dengan Vite, Kotlin 2.0.21, Jetpack Compose, Retrofit,
dan Midtrans sandbox.

---

## ✅ Bukti singkat

- Automated test: lihat hasil terbaru di [05-PENGUJIAN.md](05-PENGUJIAN.md).
- 114 route terdaftar melalui `php artisan route:list` (43 web + 71 API).
- Tampilan admin responsif: desktop 1280 px, tablet 1024 px, mobile 358 px.
- Mode gelap admin lengkap dengan persistensi dan fallback preferensi sistem.
- Laporan dapat dicetak dan diunduh sebagai CSV maupun PDF.
- Aset admin, font, ikon, grafik, dan gambar seed produk dimuat lokal tanpa CDN.
- UI smoke admin (Playwright) dan CI tersedia di `e2e/` dan `.github/workflows/ci.yml`.

---

## 🔐 Catatan keamanan

- Jangan mengumpulkan file `.env` berisi kredensial asli saat menyerahkan proyek.
- `APP_KEY` dan password demo sudah dirotasi; kredensial Midtrans/SMTP harus dicabut dan
  diganti manual di dashboard layanan.
- Dokumentasi ini tidak memuat server key, password email, atau token akses.
- Buat ZIP aman dengan [scripts/paket-submit.ps1](scripts/paket-submit.ps1); lihat
  [08-KEAMANAN-DAN-SUBMIT.md](08-KEAMANAN-DAN-SUBMIT.md).
