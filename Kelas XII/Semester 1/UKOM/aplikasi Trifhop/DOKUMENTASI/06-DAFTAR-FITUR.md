# 06 — Daftar Fitur dan Keterlacakan

Matriks ini memetakan kebutuhan → implementasi → bukti. Gunakan saat penguji bertanya
“fitur ini ada di mana?” atau “apa buktinya?”.

| No | Fitur | Peran | Implementasi utama | Bukti |
|---|---|---|---|---|
| 1 | Login web admin | Admin | `routes/web.php`, `Admin\AuthController`, middleware `admin` | Login berhasil; uji manual |
| 2 | Dashboard KPI dan grafik | Admin | `Admin\DashboardController`, `admin/dashboard.blade.php` | KPI/grafik tampil dengan Chart.js lokal; `DashboardMetricsTest` |
| 3 | CRUD katalog produk | Admin | `Admin\ProductController`, view products | Tambah/ubah/detail produk |
| 4 | Pencarian/filter/pagination katalog | Admin | Query katalog + `AdminListFiltersTest` | Filter stok/pencarian berfungsi |
| 5 | Moderasi produk konsinyasi | Admin | `Admin\ProductModerationController` | Setujui/tolak + alasan |
| 6 | CRUD kategori | Admin | `Admin\CategoryController` | Daftar, tambah, ubah, hapus |
| 7 | Kupon diskon | Admin | `Admin\CouponController` | Buat kupon, aktif/nonaktif, hapus |
| 8 | Data pelanggan | Admin | `Admin\CustomerController` | Daftar dan detail pelanggan |
| 9 | Pesanan: filter, detail, status | Admin | `Admin\OrderController` | `AdminOrderStatusTest`; uji manual |
| 10 | Pembatalan/refund pesanan | Admin | `OrderController@cancel`, `markRefunded` | Status berubah; test pembatalan |
| 11 | Ekspor CSV pesanan | Admin | `OrderController@export` | File CSV terunduh |
| 12 | Laporan periode + grafik | Admin | `Admin\ReportController`, `AdminReportingTest` | Filter periode mengubah data |
| 13 | Cetak, ekspor CSV, dan PDF laporan | Admin | `ReportController@export`/`pdf`, print CSS | CSV berisi ringkasan; PDF A4; print bersih |
| 14 | Pengaturan toko | Admin | `Admin\SettingController` | Identitas/logo tersimpan |
| 15 | Mode gelap, responsif, aset lokal | Admin | `layouts/admin.blade.php` + Vite build | Uji 1280/1024/358; tanpa request CDN |
| 16 | Registrasi + OTP email | Customer | `Api\AuthController`, `RegistrationOtpTest` | OTP diverifikasi; akun dibuat |
| 17 | Login, logout, lupa password | Customer | `Api\AuthController`, `PasswordResetOtpTest` | Token Sanctum; reset berhasil |
| 18 | Home, katalog, pencarian, kategori | Customer | `Api\ProductController`, `CategoryController`; layar Compose | Data tampil; API 200 |
| 19 | Detail produk dan ulasan | Customer | `Api\ProductController`, review endpoints | Detail + daftar ulasan |
| 20 | Wishlist dan sinkronisasi | Customer | `Api\WishlistController` | Tambah/hapus/sync |
| 21 | Cart dan checkout | Customer | `Api\CartController`, `Api\OrderController` | Order dibuat; stok tervalidasi |
| 22 | Pembayaran Midtrans sandbox | Customer | `Api\CheckoutController`, webhook | Snap token/redirect |
| 23 | Pelacakan, batal, konfirmasi terima | Customer | `Api\OrderController` | Status/timeline; `OrderCancellationTest` |
| 24 | Chat, penawaran, notifikasi | Customer | `Api\ChatController`, `OfferController`, notifications | Daftar/kirim/baca |
| 25 | Konsinyasi dan produk seller | Customer | `Api\ProductController@store`, seller endpoints | Produk masuk moderasi |
| 26 | Wallet dan penarikan | Customer | `Api\WalletController`, `ConsignmentWalletTest` | Saldo/mutasi; kredit saat selesai |
| 27 | Poin dan referral | Customer | `Api\ReferralController`, `points_ledger` | Halaman/endpoint tersedia |
| 28 | Keamanan API | Sistem | Sanctum, validasi, middleware, signature webhook, throttle auth | 401/422 teruji; token tidak di log |
| 29 | Automated test dan CI | Pengembang | `tests/Feature`, `e2e/`, `.github/workflows/ci.yml` | 42 test/203 assertion; 2 UI smoke termasuk cek aset lokal |
| 30 | Dokumentasi dan paket submit | Pengembang | Folder `DOKUMENTASI`, `scripts/paket-submit.ps1` | Dokumen ini; ZIP tanpa `.env` |

## Catatan cakupan

- Fitur nomor 1–15 adalah **web admin**; nomor 16–27 adalah **API + aplikasi Android**.
- Nomor 28–30 adalah pendukung kualitas dan tidak tampil sebagai menu.
- Beberapa fitur memiliki lebih dari satu endpoint; daftar lengkap ada di [03-API.md](03-API.md).
- Fitur yang bertanda “tersedia” tetap perlu didemokan pada perangkat untuk membuktikan
  integrasi UI, bukan hanya endpoint API.
- Aset web admin (Tailwind, Chart.js, font, ikon) dan gambar seed produk disimpan lokal;
  Demo admin tidak memerlukan CDN, sedangkan Midtrans/OTP tetap memerlukan internet.
