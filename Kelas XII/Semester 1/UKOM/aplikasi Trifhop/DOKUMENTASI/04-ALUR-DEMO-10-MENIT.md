# 04 — Alur Demo 10 Menit

Dokumen ini adalah naskah presentasi singkat. Sesuaikan dengan waktu yang diberikan;
bagian bertanda **wajib** adalah bukti inti yang sebaiknya selalu ditampilkan.

## 1. Persiapan 5 menit sebelum demo

- [ ] Jalankan backend: `php artisan serve --host=0.0.0.0 --port=8000`.
- [ ] Pastikan `http://127.0.0.1:8000/` menampilkan halaman login admin.
- [ ] Login admin berhasil dan dashboard menampilkan angka.
- [ ] Login customer demo di Android berhasil (atau siapkan akun baru).
- [ ] Portal admin beserta grafik dan gambar produk dapat dibuka tanpa internet; koneksi
      internet hanya diperlukan untuk Midtrans sandbox/OTP dan sinkronisasi Android.
- [ ] HP/emulator memakai IP server yang benar (bukan `localhost` jika perangkat terpisah).
- [ ] Siapkan tab: Dasbor, Pesanan, Laporan; siapkan aplikasi Android di Home.
- [ ] Catat/backup database demo sebelum presentasi.
- [ ] Siapkan satu file PDF dan CSV laporan sebagai bukti cadangan.

Jika OTP tidak masuk email:

```powershell
Get-Content storage/logs/laravel.log -Tail 80
```

Cari kode 6 digit pada log email. Jelaskan bahwa ini hanya mode pengembangan.

## 2. Naskah demo

### 0:00–1:30 — Pembukaan dan login admin (wajib)

**Yang dilakukan:** buka `/`, login `admin@trifhop.com` / `Trifhop#Admin2026`.

**Yang dikatakan:**

> “Trifhop adalah aplikasi thrift dengan web admin Laravel dan aplikasi Android Kotlin.
> Saya mulai dari dashboard admin yang merangkum pendapatan, pesanan selesai, unit
> terjual, stok, dan produk yang menunggu moderasi.”

**Bukti:** KPI terisi, grafik tampil, sidebar dan nama admin benar.

**Opsional (10 detik):** klik ikon bulan/matahari untuk menunjukkan mode gelap;
sebutkan preferensi tersimpan di browser.

### 1:30–3:00 — Katalog dan moderasi (wajib)

**Katalog:** buka **Katalog**. Tunjukkan pencarian, filter stok, dan pagination.
Buka detail/edit satu produk; tunjukkan harga, stok, kategori, kondisi, dan gambar.
Jangan menyimpan perubahan yang tidak perlu.

**Moderasi:** buka **Moderasi**. Tunjukkan produk berstatus menunggu. Buka detail,
jelaskan tombol setujui/tolak dan alasan penolakan. Jika ada produk pending, setujui
satu sebagai demonstrasi; jika tidak ada, jelaskan alurnya.

**Yang dikatakan:**

> “Produk konsinyasi tidak langsung tampil. Admin memoderasi dulu, sehingga kualitas
> katalog tetap terjaga.”

### 3:00–4:30 — Pesanan dan status (wajib)

Buka **Pesanan**. Tunjukkan filter status, pencarian invoice, dan pagination. Buka satu
pesanan; tunjukkan data customer, alamat, item, total, pembayaran, dan timeline status.

Jika ada pesanan `pending`/`packed`, ubah ke status berikutnya. Jika semua sudah selesai,
jangan mengubah data; cukup tunjukkan detail dan jelaskan alur:

> “Status mengikuti alur pending → packed → sent → finished. Perubahan status juga
> mengisi waktu proses dan memicu notifikasi ke aplikasi.”

**Fallback:** jika ingin mendemonstrasikan perubahan status, siapkan satu pesanan uji
sebelum presentasi (bukan mengubah pesanan yang sudah selesai).

### 4:30–6:00 — Laporan dan ekspor (wajib)

Buka **Laporan**. Pilih periode (misalnya bulan berjalan), klik **Terapkan filter**. Tunjukkan:

- total pendapatan dan jumlah pesanan,
- tren penjualan bulanan,
- penjualan per kategori,
- produk terlaris.

Klik **Unduh PDF** untuk menunjukkan laporan A4 siap cetak, lalu **Unduh CSV** dan buka
file di Excel. Tunjukkan ringkasan dan produk terlaris. Klik **Cetak laporan** untuk melihat
pratinjau print (tekan Esc; tidak perlu mencetak).

**Yang dikatakan:**

> “Laporan hanya menghitung pesanan berstatus finished, sehingga pendapatan dan unit
> terjual konsisten dengan riwayat pesanan.”

### 6:00–8:30 — Aplikasi Android (wajib jika perangkat tersedia)

**Registrasi (opsional jika waktu sempit):** buka Register, isi nama/email/password,
kirim OTP, ambil kode dari email/log, verifikasi. Tunjukkan bahwa akun baru langsung masuk.

**Alur utama:**

1. Home menampilkan produk dan kategori.
2. Buka detail produk, tambahkan ke cart.
3. Buka cart, atur quantity, lanjut checkout.
4. Pilih alamat/kurir, gunakan kupon jika ada, lanjutkan.
5. Tunjukkan halaman pembayaran Midtrans sandbox (jangan menyelesaikan pembayaran nyata).
6. Buka riwayat pesanan untuk menunjukkan status dan invoice.

**Yang dikatakan:**

> “Aplikasi berkomunikasi dengan REST API memakai token Sanctum. Setelah order dibuat,
> aplikasi meminta Snap token ke backend; server key tidak pernah dikirim ke perangkat.”

**Fallback jika jaringan/pembayaran gagal:** tunjukkan produk, cart, dan riwayat pesanan
yang sudah ada; jelaskan bahwa pembayaran membutuhkan koneksi ke Midtrans sandbox.

### 8:30–9:30 — Fitur pendukung (pilih 2–3)

- **Pelanggan:** daftar, detail, jumlah pesanan.
- **Kupon:** kode, tipe diskon, minimum pembelian, masa berlaku.
- **Kategori:** ikon dan jumlah produk.
- **Pengaturan:** identitas toko dan logo.
- **Mode gelap / responsif:** kecilkan jendela atau tampilkan tablet.

### 9:30–10:00 — Penutup

> “Inti proyek ada pada alur transaksi yang utuh: katalog, moderasi, checkout, pembayaran,
> pemrosesan pesanan, dan laporan. Saya juga menyiapkan pengujian otomatis untuk alur
> kritis serta dokumentasi arsitektur, API, dan demo.”

## 3. Urutan cadangan jika waktu hanya 5 menit

1. Login admin + dashboard (1 menit).
2. Pesanan: buka detail satu pesanan (1 menit).
3. Laporan: filter + unduh PDF/CSV (1,5 menit).
4. Android: home → detail → cart → checkout (1,5 menit).

## 4. Pertanyaan yang mungkin muncul

**Mengapa memakai Laravel?**

> Laravel menyediakan routing, ORM, validasi, autentikasi Sanctum, migrasi, dan testing
> dalam satu ekosistem, sehingga alur web dan API konsisten dan cepat dikembangkan.

**Mengapa SQLite?**

> Untuk demo dan penilaian, SQLite portabel dan tidak memerlukan server database terpisah.
> Untuk produksi, proyek dapat dipindahkan ke MySQL; query laporan berbasis `strftime`
> perlu disesuaikan lebih dahulu.

**Bagaimana keamanan login dan API?**

> Password di-hash, API memakai Sanctum bearer token, web admin memakai session + CSRF +
> middleware role, input divalidasi, dan webhook pembayaran memeriksa signature. Kredensial
> sensitif disimpan di `.env` dan tidak dimasukkan ke aplikasi Android.

**Apa bagian tersulit?**

> Menjaga konsistensi stok dan status pesanan saat pembayaran, pembatalan, dan proses admin
> terjadi bersamaan, serta menangani kegagalan integrasi Midtrans/OTP dengan pesan yang jelas.

**Apa yang akan ditingkatkan?**

> Lockout/2FA admin, audit log perubahan status, pengujian Espresso untuk Android, dan
> object storage untuk gambar. Aset admin sudah dibangun lokal tanpa CDN; PDF, CI, serta
> UI smoke admin sudah tersedia.

**Apakah pembayaran benar-benar memotong uang?**

> Tidak. Konfigurasi saat ini adalah Midtrans sandbox untuk demonstrasi alur pembayaran.

## 5. Hal yang tidak perlu dilakukan saat demo

- Tidak perlu menghapus data atau menjalankan `migrate:fresh` di tengah presentasi.
- Tidak perlu membuka source code panjang; cukup tunjukkan satu controller/service jika diminta.
- Tidak perlu menampilkan file `.env`, token API, atau kode OTP di layar.
- Jangan mengubah pesanan selesai menjadi status sebelumnya hanya untuk demonstrasi.
