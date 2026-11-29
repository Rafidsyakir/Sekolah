> **ARSIP:** Dokumen ini adalah README lama dan tidak dipelihara. Beberapa tautan dan
> informasi (misalnya MySQL) sudah tidak sesuai. Kredensial yang tertulis di sini sudah
> **kedaluwarsa**; jangan dipakai. Gunakan [README utama](../../README.md) dan dokumen 01–08
> sebagai sumber informasi terbaru.

# 🛍️ TRIFHOP - E-Commerce Thrift Shop System

Sistem e-commerce lengkap untuk toko thrift dengan Web Admin Panel dan Aplikasi Mobile Android.

## 📋 DESKRIPSI SISTEM

Trifhop adalah platform jual beli pakaian thrift yang terdiri dari:

1. **Backend Laravel** - API & Web Admin Panel
2. **Frontend Android** - Aplikasi Mobile untuk customer
3. **Database MySQL** - Penyimpanan data

## ✨ FITUR UTAMA

### 🌐 Web Admin Panel

#### 1. Dashboard
- Total income dari penjualan
- Jumlah pakaian terjual
- Stok pakaian available
- Pending orders
- Sales analytics chart (30 hari)
- Recent transactions

#### 2. Inventory
- Daftar produk yang dijual
- Tambah produk baru
- Edit & hapus produk
- Upload gambar produk
- Filter by category & status

#### 3. Categories
- Daftar kategori pakaian
- Jumlah produk per kategori
- CRUD categories

#### 4. Customers
- Daftar customer (pengguna aplikasi)
- Total orders per customer
- Total pembelian
- Detail customer & order history

#### 5. Orders
- Daftar semua pesanan
- Invoice, customer, shipping address
- Update status order:
  - **Pending** - Pesanan baru
  - **Packed** - Sedang dikemas
  - **Sent** - Sudah dikirim
  - **Finished** - Selesai
- View detail pesanan

#### 6. Reports
- Total revenue
- Total orders
- Products sold
- Average order value
- Monthly sales trend
- Top selling products
- Recent transactions

### 📚 DETAIL MENU WEB ADMIN

Web Admin dapat diakses melalui `http://localhost:8000` setelah backend Laravel
berjalan. Semua menu admin memerlukan login dengan akun yang memiliki role
`admin`.

#### 1. Login Admin

**Route:** `/` dan `/login`

Halaman login digunakan untuk:

- Memasukkan email dan password admin.
- Memvalidasi kredensial sebelum membuka dashboard.
- Menampilkan pesan kesalahan apabila login gagal.
- Logout melalui tombol **Sign out** pada navigasi admin.

#### 2. Dashboard / Overview

**Route:** `/admin/dashboard`

Dashboard adalah halaman ringkasan operasional marketplace. Isinya meliputi:

- Total revenue dari transaksi yang selesai.
- Total jumlah order.
- Jumlah produk yang masih tersedia.
- Total customer yang terdaftar.
- Grafik revenue atau penjualan per periode.
- Aktivitas transaksi terbaru.
- Tabel transaksi terbaru dengan invoice, customer, tanggal, nominal, dan status.
- Tautan menuju daftar order untuk melihat detail operasional.

#### 3. Product Catalog / Inventory

**Route:** `/admin/products`

Menu ini digunakan untuk mengelola produk yang tersedia di katalog. Isinya:

- Daftar produk dengan gambar, nama, SKU, kategori, harga, dan stok.
- Pencarian berdasarkan nama, kategori, atau brand.
- Pengurutan berdasarkan produk terbaru, nama, harga, atau stok.
- Filter produk:
  - Semua produk.
  - Produk dengan stok tersedia.
  - Produk dengan stok rendah.
  - Produk tanpa stok.
- Menambahkan produk baru.
- Melihat detail produk.
- Mengubah informasi produk.
- Menghapus produk.
- Mengelola gambar, deskripsi, harga, kondisi, kategori, dan status produk.

Route pendukung:

- `/admin/products/create` - Form tambah produk.
- `/admin/products/{id}/edit` - Form edit produk.
- `/admin/products/{id}` - Detail produk.

#### 4. Product Moderation / Review Submissions

**Route:** `/admin/product-moderation`

Menu ini menangani produk konsinyasi yang dikirim oleh seller sebelum tampil
di aplikasi. Isinya:

- Daftar semua pengajuan produk.
- Filter status:
  - Semua.
  - Pending review.
  - Approved.
  - Rejected.
- Pencarian berdasarkan nama produk atau seller.
- Gambar thumbnail produk.
- Nama dan kategori produk.
- Nama seller.
- Harga dan kondisi produk.
- Alasan penolakan jika pengajuan ditolak.
- Tombol **Approve** untuk menerbitkan produk.
- Tombol **Reject** untuk menolak produk.
- Form alasan penolakan agar seller mengetahui perbaikannya.
- Preview informasi produk sebelum keputusan moderasi.

Route aksi:

- `POST /admin/product-moderation/{product}/approve`
- `POST /admin/product-moderation/{product}/reject`

#### 5. Categories

**Route:** `/admin/categories`

Menu Categories digunakan untuk mengelompokkan produk. Isinya:

- Daftar kategori dalam bentuk kartu atau daftar.
- Nama kategori dan deskripsi.
- Icon kategori jika tersedia.
- Jumlah produk pada setiap kategori.
- ID kategori.
- Membuat kategori baru.
- Mengedit kategori.
- Menghapus kategori.
- Membuka daftar produk berdasarkan kategori.
- Ringkasan total kategori dan total produk.

Route pendukung:

- `/admin/categories/create` - Form tambah kategori.
- `/admin/categories/{id}/edit` - Form edit kategori.

#### 6. Coupons & Discounts

**Route:** `/admin/coupons`

Menu Coupons digunakan untuk mengatur kode promo marketplace. Isinya:

- Daftar kode kupon.
- Nilai atau tipe diskon.
- Periode berlaku kupon.
- Batas penggunaan kupon.
- Status aktif atau nonaktif.
- Membuat kupon baru.
- Mengaktifkan atau menonaktifkan kupon.
- Menghapus kupon.

Route pendukung:

- `/admin/coupons/create` - Form tambah kupon.
- `PATCH /admin/coupons/{coupon}/toggle` - Mengubah status kupon.
- `DELETE /admin/coupons/{coupon}` - Menghapus kupon.

#### 7. Customers

**Route:** `/admin/customers`

Menu Customers berisi data pengguna aplikasi. Isinya:

- Avatar atau inisial customer.
- Nama customer.
- Email customer.
- Jumlah order.
- Waktu pendaftaran.
- Statistik total customer.
- Statistik customer baru.
- Tautan untuk melihat detail customer.
- Riwayat order customer pada halaman detail.

Route pendukung:

- `/admin/customers/{id}` - Detail customer dan aktivitas order.

#### 8. Order Management

**Route:** `/admin/orders`

Menu Orders digunakan untuk memantau dan memproses seluruh transaksi. Isinya:

- Ringkasan total order.
- Jumlah order pending.
- Jumlah order selesai.
- Total gross revenue.
- Filter order:
  - Semua order.
  - Pending.
  - Completed.
- Daftar invoice.
- Data customer dan email.
- Jumlah item dalam order.
- Waktu order.
- Total pembayaran.
- Status order.
- Link detail order.
- Pagination untuk daftar order yang panjang.
- Export atau print daftar transaksi melalui browser.

Status order yang digunakan:

- `pending` - Order menunggu proses.
- `packed` - Order sedang dikemas.
- `sent` - Order sudah dikirim.
- `finished` atau `completed` - Order selesai.
- `cancelled` atau `failed` - Order dibatalkan atau gagal.

Route pendukung:

- `/admin/orders/{id}` - Detail order.
- `POST/PATCH /admin/orders/{id}/update-status` - Mengubah status order.

#### 9. Order Detail

**Route:** `/admin/orders/{id}`

Halaman detail order menampilkan:

- Nomor invoice.
- Informasi customer.
- Alamat pengiriman.
- Daftar produk yang dibeli.
- Harga dan subtotal setiap item.
- Total transaksi.
- Status pembayaran dan order.
- Informasi transaksi Midtrans jika tersedia.
- Form untuk memperbarui status order.

#### 10. Reports & Analytics

**Route:** `/admin/reports`

Menu Reports membantu admin menganalisis performa marketplace. Isinya:

- Filter periode laporan.
- Total revenue pada periode yang dipilih.
- Total order.
- Average order value.
- Jumlah produk terjual.
- Grafik tren penjualan bulanan.
- Grafik performa kategori.
- Daftar produk terlaris.
- Jumlah unit terjual dan nilai penjualan setiap produk.

#### 11. Settings

**Route:** `/admin/settings`

Menu Settings digunakan untuk mengatur identitas aplikasi. Isinya:

- Nama aplikasi.
- Deskripsi aplikasi.
- Upload logo aplikasi.
- Preview logo sebelum disimpan.
- Menghapus logo yang sedang digunakan.
- Menyimpan perubahan konfigurasi.
- Pesan validasi dan notifikasi hasil penyimpanan.

#### 🔐 Hak Akses dan Alur Admin

Alur kerja admin yang disarankan:

1. Login melalui halaman admin.
2. Periksa ringkasan pada Dashboard.
3. Review pengajuan produk melalui Product Moderation.
4. Kelola produk aktif melalui Product Catalog.
5. Kelola kategori dan kupon promosi.
6. Pantau order dan perbarui status pengiriman.
7. Periksa customer dan riwayat transaksinya.
8. Gunakan Reports untuk mengevaluasi performa penjualan.
9. Kelola identitas aplikasi melalui Settings.
10. Logout setelah selesai menggunakan panel admin.

### 📱 Aplikasi Android

#### 1. Authentication
- Login
- Register dengan **verifikasi kode OTP via email**
- Logout

#### 2. Home
- Produk by category
- Scroll horizontal per category
- Lihat detail produk

#### 3. Explore
- Search produk by name
- Filter by category (Hoodie, Knitwear, T-Shirt, dll)
- Grid layout

#### 4. Cart
- List produk di cart
- Total price
- Remove item
- Checkout dengan shipping address

#### 5. Profile
- User information
- Current orders (pending, packed, sent)
- Past orders (finished)
- Track order by invoice
- Edit profile
- Change password

### 📚 DETAIL MENU DAN ISI APLIKASI ANDROID

Aplikasi Android Trifhop menggunakan Jetpack Compose dengan pola MVVM.
Setelah login berhasil, pengguna diarahkan ke navigasi utama dengan lima menu
di bottom navigation: **Home**, **Explore**, **Wishlist**, **Cart**, dan
**Profile**.

#### 1. Login

**Route:** `login`

Halaman Login digunakan untuk:

- Memasukkan email pengguna.
- Memasukkan password.
- Menampilkan atau menyembunyikan password.
- Mengirim kredensial ke API login.
- Menyimpan token autentikasi setelah login berhasil.
- Mengarahkan pengguna ke Home.
- Menampilkan pesan error jika email, password, atau koneksi tidak valid.
- Membuka halaman Register untuk pengguna baru.
- Membuka fitur **Lupa Password** untuk pemulihan akun.

Fitur **Lupa Password** memiliki tiga tahap:

1. Memasukkan email terdaftar untuk menerima OTP reset password.
2. Memasukkan kode OTP 6 digit yang dikirim melalui email.
3. Membuat password baru dan konfirmasi password.

Terdapat tombol kirim ulang OTP dengan cooldown serta validasi masa berlaku dan jumlah percobaan OTP. Setelah berhasil, aplikasi mengarahkan pengguna kembali ke halaman Login.

#### 2. Register

**Route:** `register`

Halaman Register digunakan untuk membuat akun customer. Isinya meliputi:

- Nama lengkap.
- Email.
- Nomor telepon.
- Alamat.
- Password dan konfirmasi password.
- Pengiriman kode OTP melalui email.
- Verifikasi kode OTP.
- Pengiriman ulang OTP jika kode kedaluwarsa.
- Validasi input sebelum data dikirim ke server.
- Pengarahan ke Login setelah registrasi dan verifikasi berhasil.

#### 3. Home

**Route:** `home`

Home adalah halaman utama marketplace. Isinya:

- Sapaan dan informasi pengguna.
- Tombol pencarian.
- Shortcut menuju notifikasi.
- Daftar kategori produk.
- Scroll horizontal kategori.
- Produk terbaru atau produk yang tersedia.
- Kartu produk dengan gambar, nama, harga, kondisi, dan status stok.
- Navigasi ke detail produk.
- Penambahan produk ke Cart.
- Background loading atau shimmer saat data sedang dimuat.
- Pesan error dan opsi mencoba kembali jika API gagal.

#### 4. Explore

**Route:** `explore` dan `explore?categoryId={categoryId}`

Explore digunakan untuk mencari dan menyaring produk. Isinya:

- Search bar berdasarkan nama produk.
- Filter berdasarkan kategori.
- Filter kategori yang dapat dibuka langsung dari Home.
- Grid produk dua kolom.
- Kartu produk dengan gambar, nama, harga, kondisi, dan stok.
- Navigasi ke Product Detail.
- Empty state ketika tidak ada produk yang sesuai.
- Loading state dan error state dari API.

#### 5. Product Detail

**Route:** `detail/{productId}`

Halaman detail menampilkan informasi lengkap suatu produk:

- Foto produk berukuran besar.
- Nama produk.
- Harga.
- Kategori.
- Kondisi barang.
- Ukuran atau informasi spesifikasi.
- Deskripsi produk.
- Status ketersediaan dan stok.
- Tombol tambah ke Cart.
- Tombol Wishlist.
- Tombol kembali ke halaman sebelumnya.
- Validasi agar produk yang sudah tidak tersedia tidak dapat dibeli.

#### 6. Wishlist

**Route:** `wishlist`

Wishlist menyimpan produk yang ingin dipantau pengguna. Isinya:

- Daftar produk favorit.
- Gambar, nama, harga, dan kondisi produk.
- Menghapus produk dari Wishlist.
- Membuka Product Detail.
- Memindahkan produk ke Cart jika masih tersedia.
- Empty state jika belum ada produk favorit.
- Sinkronisasi data Wishlist dengan akun pengguna jika tersedia.

#### 7. Cart

**Route:** `cart`

Cart berisi produk yang akan dibeli. Isinya:

- Daftar produk pilihan.
- Gambar, nama, harga, dan jumlah item.
- Menambah atau mengurangi jumlah item.
- Menghapus item dari Cart.
- Perhitungan subtotal.
- Perhitungan total harga.
- Validasi stok dan ketersediaan.
- Tombol menuju Checkout.
- Empty state jika Cart masih kosong.

#### 8. Checkout

**Route:** `checkout`

Checkout digunakan untuk menyelesaikan pesanan. Isinya:

- Ringkasan produk yang dibeli.
- Jumlah item dan subtotal.
- Total pembayaran.
- Form alamat pengiriman.
- Validasi alamat sebelum checkout.
- Pengiriman order ke API.
- Pengarahan ke halaman pembayaran Midtrans.
- Loading state selama order dibuat.
- Pesan error jika checkout gagal.

#### 9. Payment Success

**Route:** `payment_success`

Halaman ini ditampilkan setelah proses pembayaran selesai. Isinya:

- Status pembayaran berhasil.
- Informasi bahwa order telah dibuat.
- Tombol melihat status order.
- Tombol kembali ke Home.
- Navigasi ke Order History.

#### 10. Order History

**Route:** `order_history`

Order History menampilkan riwayat pembelian pengguna. Isinya:

- Daftar order aktif.
- Daftar order yang telah selesai.
- Nomor invoice.
- Tanggal order.
- Total pembayaran.
- Ringkasan item.
- Status order:
  - Pending.
  - Packed.
  - Sent.
  - Finished atau Completed.
  - Cancelled atau Failed jika tersedia.
- Tombol membuka detail atau tracking order.
- Loading, empty, dan error state.

#### 11. Order Tracking

**Route:** `order_tracking/{orderId}`

Order Tracking digunakan untuk melihat perkembangan pesanan. Isinya:

- Nomor order atau invoice.
- Status pembayaran.
- Status proses order.
- Timeline proses:
  - Order dibuat.
  - Pembayaran diproses.
  - Pesanan dikemas.
  - Pesanan dikirim.
  - Pesanan selesai.
- Informasi alamat pengiriman.
- Daftar item order.
- Tombol konfirmasi barang diterima jika order sudah sampai.
- Pesan error jika status order gagal dimuat.

#### 12. Profile

**Route:** `profile`

Profile menjadi pusat akun dan fitur pengguna. Isinya:

- Nama pengguna.
- Email dan informasi akun.
- Avatar atau inisial pengguna.
- Shortcut ke Settings.
- Shortcut ke Notifications.
- Shortcut ke Order History.
- Shortcut ke My Products.
- Shortcut ke Wallet.
- Shortcut menjual barang.
- Tombol Logout.
- Penghapusan token sesi dan pengarahan kembali ke Login setelah logout.

#### 13. My Products / Barang Jualan Saya

**Route:** `my_products`

My Products menampilkan barang yang dikirim pengguna untuk dijual melalui
sistem konsinyasi. Isinya:

- Daftar produk milik pengguna.
- Gambar, nama, harga, dan kategori.
- Status moderasi:
  - `pending_review` - Menunggu pemeriksaan admin.
  - `approved` - Disetujui dan dapat tampil di katalog.
  - `rejected` - Ditolak oleh admin.
- Alasan penolakan jika tersedia.
- Status stok atau ketersediaan.
- Empty state ketika belum ada barang yang dijual.

#### 14. Sell Item / Jual Barang

**Route:** `sell_item`

Sell Item digunakan untuk mengirim produk konsinyasi baru. Isinya:

- Pemilihan atau upload foto produk.
- Nama atau judul produk.
- Kategori.
- Kondisi barang.
- Deskripsi.
- Harga jual.
- Ukuran atau informasi tambahan jika diperlukan.
- Validasi field wajib.
- Pengiriman data ke API.
- Status awal produk otomatis `pending_review`.
- Dialog sukses setelah pengajuan diterima.
- Pengarahan ke My Products setelah submit berhasil.

#### 15. Wallet / Dompet & Saldo

**Route:** `wallet`

Wallet menampilkan saldo hasil penjualan konsinyasi. Isinya:

- Saldo wallet saat ini.
- Riwayat transaksi wallet.
- Tipe transaksi credit atau debit.
- Nominal transaksi.
- Keterangan transaksi.
- Tanggal transaksi.
- Tombol withdrawal atau penarikan saldo.
- Validasi saldo sebelum penarikan.
- Loading state dan error state ketika data wallet gagal dimuat.

Saldo seller dikreditkan oleh backend setelah pembeli melakukan konfirmasi
barang diterima dan order berubah menjadi completed.

#### 16. Notifications

**Route:** `notifications`

Notifications menampilkan pemberitahuan akun dan aktivitas marketplace. Isinya
dapat meliputi:

- Update status order.
- Informasi pembayaran.
- Hasil moderasi produk.
- Informasi wallet atau withdrawal.
- Status sudah dibaca atau belum dibaca.
- Empty state jika belum ada notifikasi.

#### 17. Settings

**Route:** `settings`

Settings digunakan untuk mengatur akun pengguna. Isinya:

- Informasi profil.
- Pengaturan akun.
- Pengaturan keamanan atau password jika tersedia.
- Bantuan dan FAQ.
- Informasi aplikasi.
- Logout.
- Konfirmasi sebelum keluar dari akun.

#### 18. Bottom Navigation

Bottom navigation selalu menampilkan menu utama ketika pengguna berada pada
halaman:

- **Home** - Beranda dan produk terbaru.
- **Explore** - Pencarian dan filter produk.
- **Wishlist** - Produk favorit.
- **Cart** - Keranjang belanja.
- **Profile** - Akun, order, wallet, dan pengaturan.

Halaman detail, checkout, payment, tracking, sell item, wallet, dan settings
dibuka sebagai halaman turunan sehingga bottom navigation disembunyikan agar
pengguna dapat fokus menyelesaikan proses.

#### 🔄 Alur Pengguna Utama

Alur pembelian:

1. Pengguna login atau register.
2. Pengguna melihat produk di Home atau Explore.
3. Pengguna membuka Product Detail.
4. Produk ditambahkan ke Wishlist atau Cart.
5. Pengguna mengisi alamat pada Checkout.
6. Order dibuat dan pembayaran diproses melalui Midtrans.
7. Pengguna melihat Payment Success.
8. Pengguna memantau order melalui Order History dan Order Tracking.
9. Pengguna melakukan konfirmasi barang diterima setelah pesanan sampai.

Alur konsinyasi:

1. Pengguna membuka Profile.
2. Pengguna memilih Sell Item.
3. Pengguna mengisi data barang dan mengirim pengajuan.
4. Produk berstatus `pending_review`.
5. Admin menyetujui atau menolak produk melalui Web Admin.
6. Produk approved tampil di katalog.
7. Setelah produk terjual dan diterima pembeli, saldo seller masuk ke Wallet.
8. Seller memantau transaksi dan mengajukan withdrawal.

## 🔗 SINKRONISASI DATA

| Aplikasi Mobile | Web Admin Panel |
|-----------------|-----------------|
| Register user → | Customers |
| Browse products ← | Inventory |
| Checkout order → | Orders |
| Track order ← | Update status |
| Completed order → | Dashboard & Reports |

## 🚀 QUICK START

### 1. Setup Backend

```bash
cd trifhop
composer install
npm install
cp .env.example .env
# Edit .env (database config)
php artisan key:generate
php artisan migrate

# Buat admin user
php artisan tinker
# Lihat QUICK_START.md untuk detail
```

### 2. Jalankan Backend

```bash
# Terminal 1
php artisan serve

# Terminal 2
npm run dev
```

### 3. Login Web Admin

```
URL: http://localhost:8000
Email: admin@trifhop.com
Password: [password lama — sudah tidak berlaku]
```

### 4. Setup Android

1. Buka "frontend apk" di Android Studio
2. Update `BASE_URL` di `app/src/main/java/com/example/trifhop/data/network/ApiConfig.kt`
3. Sync Gradle
4. Run aplikasi

> **Penting:** HP dan laptop harus berada di jaringan WiFi yang sama.
> Jalankan backend dengan `php artisan serve --host=0.0.0.0 --port=8000`
> agar bisa diakses dari HP (bukan hanya `localhost`).

**Pembayaran Midtrans:** halaman pembayaran Snap sekarang ditampilkan
langsung di dalam aplikasi (WebView full-screen), tidak lagi membuka
browser/web eksternal.

Lihat **[QUICK_START.md](QUICK_START.md)** untuk panduan lengkap!

## 📚 DOKUMENTASI

- **[OTP_REGISTRASI.md](OTP_REGISTRASI.md)** - Verifikasi kode OTP registrasi & setup SMTP
- **[QUICK_START.md](QUICK_START.md)** - Panduan cepat memulai
- **[PANDUAN_LENGKAP.md](PANDUAN_LENGKAP.md)** - Tutorial lengkap setup & testing
- **[RINGKASAN_SISTEM.md](RINGKASAN_SISTEM.md)** - Overview sistem
- **[ANDROID_DOCUMENTATION.md](frontend%20apk/ANDROID_DOCUMENTATION.md)** - Dokumentasi Android
- **[STRUKTUR_FILE.md](STRUKTUR_FILE.md)** - Struktur file lengkap

## 🛠️ TEKNOLOGI

### Backend
- **Laravel 11** - PHP Framework
- **MySQL** - Database
- **Sanctum** - API Authentication
- **Tailwind CSS** - Styling

### Frontend
- **Kotlin** - Programming Language
- **Jetpack Compose** - UI Framework
- **Retrofit** - HTTP Client
- **MVVM** - Architecture Pattern
- **Coroutines** - Asynchronous Programming

## 📊 DATABASE SCHEMA

```
users
├── id
├── name
├── email
├── password
└── role (admin/customer)

registration_otps        # registrasi pending (belum terverifikasi)
├── id
├── name, email, password (hash), phone, address
├── otp_hash
├── attempts
├── expires_at
└── last_sent_at

categories
├── id
└── name

products
├── id
├── category_id (FK → categories)
├── name
├── price
├── description
├── condition
├── size
├── image_url
└── status (available/sold)

transactions
├── id
├── user_id (FK → users)
├── invoice_code
├── total_price
├── status (pending/packed/sent/finished)
└── shipping_address

transaction_details
├── id
├── transaction_id (FK → transactions)
├── product_id (FK → products)
└── price_at_purchase
```

## 🎯 USE CASE

### Scenario 1: Customer Membeli Produk

1. Customer register di aplikasi
2. Browse produk di Home
3. Search produk di Explore
4. Add to cart
5. Checkout dengan shipping address
6. Admin lihat pesanan di Orders (status: Pending)
7. Admin update status: Packed → Sent → Finished
8. Customer track order di aplikasi
9. Dashboard & Reports terupdate

### Scenario 2: Admin Mengelola Produk

1. Admin login ke web panel
2. Tambah produk baru di Inventory
3. Upload gambar & set price
4. Produk muncul di aplikasi
5. Customer beli produk
6. Status produk berubah: available → sold
7. Analytics di Dashboard update

## 📝 API ENDPOINTS

### Public
- `POST /api/register` - Registrasi langkah 1 (kirim kode OTP ke email)
- `POST /api/register/verify-otp` - Registrasi langkah 2 (verifikasi OTP, buat akun)
- `POST /api/register/resend-otp` - Kirim ulang kode OTP
- `POST /api/forgot-password/request` - Kirim kode OTP lupa password
- `POST /api/forgot-password/resend` - Kirim ulang kode OTP lupa password
- `POST /api/forgot-password/reset` - Verifikasi OTP dan buat password baru
- `POST /api/login` - Login user (tetap email + password)
- `GET /api/products` - List products
- `GET /api/categories` - List categories

### Private (Auth Required)
- `POST /api/logout` - Logout
- `GET /api/user` - Get profile
- `POST /api/orders` - Checkout
- `GET /api/orders/current` - Current orders
- `GET /api/orders/past` - Past orders
- `GET /api/orders/track/{invoice}` - Track order

Lihat **[ANDROID_DOCUMENTATION.md](frontend%20apk/ANDROID_DOCUMENTATION.md)** untuk detail lengkap!

## 🧪 TESTING

### Manual Testing Checklist

Backend:
- [ ] Login web admin
- [ ] Tambah produk
- [ ] Tambah kategori
- [ ] Lihat customers
- [ ] Lihat orders
- [ ] Update status order
- [ ] Lihat dashboard
- [ ] Lihat reports

Frontend:
- [ ] Register account (isi form registrasi)
- [ ] Terima & verifikasi kode OTP dari email
- [ ] Login
- [ ] Lupa password dan terima kode OTP
- [ ] Verifikasi OTP lalu buat password baru
- [ ] Browse products
- [ ] Search & filter
- [ ] Add to cart
- [ ] Checkout
- [ ] View current orders
- [ ] Track order
- [ ] View profile

Sinkronisasi:
- [ ] User register → muncul di Customers
- [ ] Checkout → muncul di Orders
- [ ] Update status di admin → update di app
- [ ] Order finished → analytics update

## 🐛 TROUBLESHOOTING

### Backend tidak jalan
```bash
php artisan cache:clear
php artisan config:clear
php artisan serve
```

### Aplikasi tidak connect
- Cek IP laptop dengan `ipconfig` (bagian Wi-Fi IPv4)
- Update `BASE_URL` di `app/src/main/java/com/example/trifhop/data/network/ApiConfig.kt`
- Pastikan Laravel server running dengan host `0.0.0.0`:
  ```bash
  php artisan serve --host=0.0.0.0 --port=8000
  ```
- Pastikan HP & laptop di WiFi yang sama, dan port 8000 diizinkan firewall
- Test dari HP: buka `http://IP_LAPTOP:8000/api/products` di browser HP
- Test dari laptop: `curl http://localhost:8000/api/products`

### Login gagal
```bash
php artisan tinker
# Reset password admin
```

Lihat **[PANDUAN_LENGKAP.md](PANDUAN_LENGKAP.md)** untuk troubleshooting lengkap!

## 👨‍💻 PENGEMBANGAN

### Struktur Project

```
trifhop/                    # Backend Laravel
├── app/
│   ├── Http/Controllers/
│   │   ├── Api/           # API Controllers
│   │   └── Admin/         # Web Admin Controllers
│   └── Models/            # Models
├── database/migrations/   # Database schema
├── resources/views/       # Web admin views
└── routes/
    ├── api.php           # API routes
    └── web.php           # Web routes

frontend apk/              # Aplikasi Android
└── app/src/main/java/com/example/trifhop/
    ├── data/             # Data layer (API, Models, Repository)
    ├── ui/               # UI layer (Screens, ViewModel)
    └── utils/            # Utilities
```

## 📄 LICENSE

Project ini dibuat untuk keperluan ujian kompetensi.

## 🤝 KONTRIBUTOR

- Backend Developer: System
- Frontend Developer: System
- Database Design: System
- Documentation: System

---

## 📞 SUPPORT

Jika ada pertanyaan atau masalah, lihat dokumentasi:
- [QUICK_START.md](QUICK_START.md)
- [PANDUAN_LENGKAP.md](PANDUAN_LENGKAP.md)
- [TROUBLESHOOTING section in PANDUAN_LENGKAP.md](PANDUAN_LENGKAP.md#troubleshooting)

---

**Dibuat dengan ❤️ untuk Ujian Kompetensi UKOM**

Sistem siap digunakan! 🚀
