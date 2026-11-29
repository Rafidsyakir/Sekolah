# 01 — Profil Proyek Trifhop

## 1. Identitas proyek

| Atribut | Keterangan |
|---|---|
| Nama aplikasi | **Trifhop** |
| Jenis | Platform e-commerce thrift (web admin + aplikasi Android) |
| Tujuan | Media jual-beli pakaian thrift, konsinyasi, dan pengelolaan toko |
| Pengguna | Admin toko dan customer aplikasi Android |
| Backend | Laravel 12 / PHP 8.2+ |
| Database demo | SQLite |
| Frontend mobile | Kotlin 2.0.21 + Jetpack Compose |
| Status | Berjalan dan siap didemokan |

## 2. Latar belakang dan tujuan

Penjualan pakaian thrift sering dilakukan melalui media sosial dan chat, sehingga stok,
pesanan, status pengiriman, dan riwayat transaksi tersebar. Trifhop menyatukan proses
tersebut dalam satu sistem:

- Customer melihat katalog, menyimpan wishlist, memasukkan barang ke cart, dan checkout.
- Admin mengelola katalog, memoderasi produk konsinyasi, memproses pesanan, dan membaca laporan.
- Penjual/customer dapat mengajukan barang konsinyasi dan memantau status serta saldo wallet.

Tujuan utamanya adalah menyediakan alur transaksi yang jelas, data stok yang konsisten,
dan laporan penjualan yang dapat digunakan untuk mengambil keputusan.

## 3. Peran pengguna

| Peran | Cara masuk | Hak utama |
|---|---|---|
| Admin | Web `/` atau `/login` | Dashboard, katalog, moderasi, kategori, kupon, customer, pesanan, laporan, pengaturan |
| Customer | Aplikasi Android | Registrasi/login, katalog, wishlist, cart, checkout, pesanan, profil, notifikasi |
| Customer sebagai penjual | Aplikasi Android | Mengajukan produk konsinyasi, melihat status moderasi, wallet, dan pesanan penjual |

> Model `users.role` saat ini hanya `admin` dan `customer`. Kemampuan menjual melekat pada
> akun customer melalui relasi `products.user_id`, bukan role terpisah.

## 4. Fitur utama

### Web admin

- Dashboard KPI: pendapatan, pesanan, unit terjual, stok tersedia, poin, dan moderasi.
- Grafik penjualan enam bulan dan produk terlaris.
- CRUD produk: gambar, kategori, harga, stok, kondisi, ukuran, merek, deskripsi, status.
- Pencarian, filter stok, pengurutan, dan pagination katalog.
- Moderasi produk konsinyasi: setujui atau tolak dengan alasan.
- CRUD kategori beserta jumlah produk.
- Kupon: tipe diskon, minimum pembelian, batas pemakaian, masa berlaku, aktif/nonaktif.
- Customer: daftar, detail, jumlah pesanan, dan riwayat.
- Pesanan: filter status, detail, ubah status, pembatalan, refund manual, ekspor CSV.
- Laporan: filter periode, KPI, tren bulanan, kategori, produk terlaris, cetak, serta unduh
  CSV dan PDF.
- Pengaturan identitas toko dan logo.
- Mode gelap, mode terang, responsive desktop/tablet/mobile, serta print-friendly.

### Aplikasi Android

- Registrasi dengan verifikasi OTP email, login, logout, dan lupa password.
- Home, explore, pencarian, filter kategori, dan detail produk.
- Wishlist dan sinkronisasi cart.
- Checkout dengan alamat, kurir, kupon, poin, dan pembayaran Midtrans.
- Riwayat pesanan, pelacakan status, konfirmasi barang diterima, dan pembatalan.
- Profil, ubah password, alamat, notifikasi, dan chat/penawaran.
- Konsinyasi: unggah produk, status moderasi, pesanan penjual, dan wallet.

## 5. Teknologi

| Lapisan | Teknologi |
|---|---|
| Backend | Laravel 12.49, PHP 8.2.12 |
| Autentikasi API | Laravel Sanctum (bearer token) |
| Web admin | Blade, Tailwind CSS + Chart.js (Vite, aset lokal), Material Symbols self-hosted |
| Database | SQLite untuk demo; konfigurasi MySQL tersedia di `config/database.php` |
| Pembayaran | Midtrans sandbox (Snap) |
| Email OTP | SMTP (Gmail app password pada lingkungan pengembang) |
| Android | Kotlin 2.0.21, Jetpack Compose, Navigation Compose, Retrofit, OkHttp, Coil |
| Android SDK | compileSdk 36, minSdk 24, targetSdk 36 |
| Pengujian | PHPUnit 11, Laravel TestCase, Playwright (UI smoke admin) |
| Ekspor PDF | Dompdf 3.1 dengan font DejaVu Sans |
| CI | GitHub Actions (test Laravel + UI smoke) |

## 6. Struktur folder

```text
aplikasi Trifhop/
├── trifhop/                  # Backend Laravel + web admin
│   ├── app/Http/Controllers/ # Admin dan Api controller
│   ├── app/Models/           # Model Eloquent
│   ├── app/Services/         # Order completion, cancellation, dll.
│   ├── database/migrations/  # Skema database
│   ├── database/seeders/     # Data awal
│   ├── resources/views/      # Blade admin
│   ├── routes/web.php        # Route web admin
│   ├── routes/api.php        # Route REST API
│   └── tests/Feature/        # Automated test
├── frontend apk/             # Proyek Android Kotlin/Compose
│   └── app/src/main/java/com/example/trifhop/
├── e2e/                      # UI smoke Playwright untuk admin
├── .github/workflows/        # Pipeline CI
├── DOKUMENTASI/              # Paket dokumentasi penilaian
├── OTP_REGISTRASI.md         # Catatan teknis alur OTP
└── README.md                 # Halaman masuk proyek
```

## 7. Cara menjalankan backend

Prasyarat: PHP 8.2+, Composer, dan extension `pdo_sqlite`. Node.js 22 hanya diperlukan jika
aset admin akan dibangun ulang; build produksi sudah disertakan di ZIP.

```powershell
cd trifhop
composer install
Copy-Item .env.example .env
php artisan key:generate
New-Item database/database.sqlite -ItemType File -Force
php artisan migrate --seed
php artisan storage:link
php artisan serve --host=0.0.0.0 --port=8000
```

Buka `http://127.0.0.1:8000/`. Jika database demo sudah disertakan, langkah migrate tidak
perlu dijalankan ulang; cukup jalankan server. Aset admin sudah dibangun di `public/build`.
Setelah mengubah Blade/CSS/JS, bangun ulang dengan `npm ci` lalu `npm run build`.

### Konfigurasi penting

- `APP_URL` disesuaikan dengan alamat server, misalnya `http://192.168.1.10:8000`.
- `MAIL_*` diisi SMTP jika ingin OTP benar-benar dikirim ke email.
- `MIDTRANS_*` diisi kredensial sandbox untuk mencoba pembayaran.
- `GOOGLE_WEB_CLIENT_ID` diisi jika fitur Google Sign-In digunakan.
- Jalankan `php artisan config:clear` setelah mengubah `.env`.

## 8. Menjalankan aplikasi Android

1. Buka folder `frontend apk` di Android Studio.
2. Sesuaikan `BASE_URL` pada `app/src/main/java/com/example/trifhop/data/network/ApiConfig.kt`
   dengan IP komputer server, misalnya `http://192.168.1.10:8000/`.
3. Pastikan HP/emulator dan komputer berada di jaringan yang sama.
4. Build/run, atau pasang APK debug di:
   `frontend apk/app/build/outputs/apk/debug/app-debug.apk`.

## 9. Akun demo

| Peran | Email | Password |
|---|---|---|
| Admin | `admin@trifhop.com` | `Trifhop#Admin2026` |
| Customer | `customer@test.com` | `Trifhop#Customer2026` |

Akun tersebut berasal dari `database/seeders/UserSeeder.php`. Password demo sudah dirotasi
dari nilai lama; tetap ganti lagi sebelum proyek digunakan di luar lingkungan demo.

## 10. Batasan yang perlu diketahui penilai

- Database demo memakai **SQLite**. Beberapa query laporan memakai fungsi `strftime` khas SQLite;
  jika ingin pindah ke MySQL, query tersebut perlu disesuaikan.
- Seluruh aset web admin (Tailwind, Chart.js, font, dan ikon) dibangun lokal melalui Vite;
  halaman admin tidak memuat CDN. Koneksi internet tetap diperlukan untuk Midtrans/OTP
  dan sinkronisasi aplikasi Android.
- Pembayaran menggunakan **Midtrans sandbox**, bukan transaksi uang nyata.
- APK yang disertakan adalah **debug build**, bukan APK release yang ditandatangani.
- OTP membutuhkan SMTP yang valid. Tanpa SMTP, kode dapat dibaca dari log email pada lingkungan lokal.
- Uji perangkat fisik Android belum terdokumentasi dalam paket ini; demo dapat memakai emulator
  atau APK pada perangkat dengan jaringan yang sama.
- UI smoke Playwright mencakup alur admin, bukan seluruh layar Android.
- Ekspor PDF, grafik, gambar seed produk, dan aset admin berjalan lokal. Pembayaran Midtrans
  tetap memerlukan internet karena memanggil layanan eksternal.

## 11. Catatan keamanan

- File `.env` berisi kredensial dan **tidak boleh** diserahkan/diunggah ke repositori publik.
  Gunakan `DOKUMENTASI/scripts/paket-submit.ps1` agar `.env` tidak ikut ke ZIP.
- `APP_KEY` dan password demo sudah dirotasi. Kredensial Midtrans/SMTP tetap harus dicabut
  dan diganti manual di dashboard layanan sebelum presentasi.
- Jangan menampilkan token API atau kode OTP di layar saat presentasi.
- Gunakan HTTPS pada deployment nyata; konfigurasi lokal masih HTTP.
