# 05 — Pengujian dan Bukti Kualitas

## 1. Ringkasan hasil otomatis

Perintah:

```powershell
cd trifhop
php artisan test --compact
```

Hasil eksekusi terakhir:

```text
..........................................

Tests:    42 passed (203 assertions)
```

Pengujian memakai database SQLite in-memory sesuai `phpunit.xml`, sehingga tidak mengubah
database demo.

## 2. Cakupan automated test

| Berkas | Fokus | Status |
|---|---|---|
| `AdminListFiltersTest` | Pencarian/filter daftar admin | Lulus |
| `AdminOrderStatusTest` | Perubahan status pesanan dan validasi | Lulus |
| `AdminReportingTest` | Filter laporan, agregasi, dan halaman laporan | Lulus |
| `ConsignmentWalletTest` | Wallet konsinyasi dan kredit pesanan selesai | Lulus |
| `OrderCancellationTest` | Pembatalan, pengembalian stok, dan status | Lulus |
| `PasswordResetOtpTest` | Permintaan/reset password dengan OTP | Lulus |
| `RegistrationOtpTest` | Registrasi dan verifikasi OTP | Lulus |
| `DashboardMetricsTest` | KPI, laporan, ekspor CSV/PDF, dan konsistensi angka | Lulus |
| `ExampleTest` | Halaman dasar aplikasi | Lulus |

### 2.1 UI smoke Playwright

Dua skenario admin diuji pada browser Chrome:

- tamu yang membuka dashboard dialihkan ke login;
- admin dapat login, memuat grafik/font/aset lokal tanpa request ke host eksternal, membuka
  laporan, lalu mengunduh PDF dan CSV.

```powershell
# server Laravel harus berjalan di http://127.0.0.1:8000
$env:PLAYWRIGHT_CHANNEL='chrome'
$env:E2E_ADMIN_PASSWORD='Trifhop#Admin2026'
cd e2e
npx playwright test
```

Hasil terakhir: **2 passed** (sekitar 22 detik). Berkas uji ada di `e2e/tests/admin-smoke.spec.js`.
Workflow `.github/workflows/ci.yml` menjalankan test Laravel dan UI smoke ini secara otomatis;
workflow telah divalidasi secara lokal, tetapi belum dieksekusi di GitHub pada sesi ini.

## 3. Pengujian manual yang dilakukan

Keterangan: ✅ sesuai harapan, ⚠️ perlu verifikasi ulang saat demo, — tidak berlaku.

| No | Skenario | Hasil |
|---|---|---|
| 1 | Login admin dengan kredensial benar | ✅ Masuk ke dashboard |
| 2 | Login admin dengan password salah | ✅ Ditolak dengan pesan |
| 3 | Membuka `/admin/dashboard` tanpa login | ✅ Dialihkan ke login |
| 4 | Membuka `/login` dan `/admin/login` | ✅ Halaman login tampil |
| 5 | KPI dashboard dan grafik | ✅ Angka dan grafik tampil |
| 6 | Pencarian, filter stok, pagination katalog | ✅ Berfungsi |
| 7 | Tabel katalog pada lebar 1280 px | ✅ Tidak overflow |
| 8 | CRUD kategori dan ikon | ✅ Berfungsi |
| 9 | Moderasi produk (setujui/tolak) | ✅ Berfungsi |
| 10 | Filter dan detail pesanan | ✅ Berfungsi |
| 11 | Ubah status pesanan | ✅ Berfungsi dan tervalidasi |
| 12 | Ekspor CSV pesanan | ✅ Terunduh |
| 13 | Filter laporan per periode | ✅ Data berubah sesuai periode |
| 14 | Ekspor CSV laporan | ✅ CSV berisi ringkasan dan produk |
| 15 | Ekspor PDF laporan | ✅ PDF A4 terunduh, header dan tabel terbaca |
| 16 | Cetak laporan dan tema gelap | ✅ Print terbaca |
| 17 | Mode gelap: halaman, tabel, form, hover | ✅ Konsisten |
| 18 | Persistensi tema setelah refresh | ✅ Tersimpan |
| 19 | Responsif desktop 1280, tablet 1024, mobile 358 | ✅ Layout menyesuaikan |
| 20 | Form login mobile | ✅ Tidak overflow |
| 21 | API login dan endpoint produk | ✅ Diuji otomatis/Postman |
| 22 | Registrasi OTP dan reset password | ✅ Diuji otomatis |
| 23 | Alur Android end-to-end di perangkat fisik | ⚠️ Verifikasi saat demo |
| 24 | Pembayaran Midtrans sandbox end-to-end | ⚠️ Bergantung koneksi/kredensial |
| 25 | Aset admin tanpa CDN (Tailwind, Chart.js, font, ikon) | ✅ Semua dimuat dari origin lokal |
| 26 | Grafik dashboard dan laporan setelah aset lokal | ✅ Dua grafik laporan tampil, tanpa error |

## 4. Bukti non-fungsional

### Responsif

- Desktop 1280×800: sidebar tetap, KPI empat kolom, tabel katalog muat dalam wrapper.
- Tablet 1024×800: KPI menjadi 2×2, sidebar tetap, konten tidak terpotong.
- Mobile 358×605: sidebar menjadi drawer, tombol dan form dapat digunakan.

### Tema

- Mode terang dan gelap tersedia di seluruh halaman admin.
- Preferensi disimpan di `localStorage` dan mengikuti `prefers-color-scheme` jika belum dipilih.
- Grafik menyesuaikan warna teks/grid saat tema berubah.

### Cetak

- Tombol **Cetak laporan** menyembunyikan kontrol yang tidak perlu.
- Warna grafik dikembalikan ke palet terang saat print agar tetap terbaca.

### Aset lokal dan offline

- Tailwind, Chart.js, font Inter/Plus Jakarta Sans, dan Material Symbols dibangun dengan Vite
  ke `public/build`; tidak ada permintaan ke CDN saat halaman admin dibuka.
- Gambar seed produk disimpan di `public/images/products` sehingga laporan dan katalog tidak
  bergantung pada Unsplash.
- UI smoke mencatat semua request HTTP dan gagal jika ada request ke host selain localhost.

### Aksesibilitas dasar

- Tombol ikon penting memiliki `aria-label`/`title`.
- Navigasi memiliki `aria-current` untuk halaman aktif.
- Fokus keyboard diberi outline yang terlihat, termasuk pada mode gelap.

## 5. Batasan pengujian

- UI smoke baru mencakup alur admin (login, aset lokal, grafik, laporan, PDF/CSV); layar
  Android belum diuji dengan Espresso.
- Belum ada load test atau pengujian konkurensi checkout dalam skala besar.
- Pembayaran hanya diuji pada lingkungan sandbox; tidak ada transaksi uang nyata.
- Tampilan Android belum disertakan sebagai screenshot di paket ini karena verifikasi
  akhir dilakukan pada perangkat/emulator saat demo.

## 6. Cara mengulang pengujian

```powershell
cd trifhop
php artisan test --compact
php artisan test --filter=DashboardMetricsTest

# Setelah mengubah Blade/CSS/JS, bangun ulang aset
npm ci
npm run build

# UI smoke (terminal lain, server tetap berjalan)
cd ..\e2e
$env:PLAYWRIGHT_CHANNEL='chrome'
npx playwright test
```

Untuk memeriksa route:

```powershell
php artisan route:list --except-vendor
php artisan route:list --path=api
```

## 7. Lampiran visual

Lihat folder [screenshots/](screenshots/) untuk tangkapan layar dashboard, katalog, dan
halaman login. Screenshot bersifat ilustrasi; angka dapat berubah mengikuti database demo.
