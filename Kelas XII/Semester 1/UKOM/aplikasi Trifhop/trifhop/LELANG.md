# Fitur Lelang Trifhop

Dokumen ini merangkum alur, aturan, endpoint, dan cara menguji fitur lelang.

## Ringkasan

Lelang adalah jenis penjualan kedua di Trifhop. Produk lelang tidak muncul di katalog, kategori, toko, maupun rekomendasi biasa, dan backend menolak produk lelang yang dicoba dimasukkan ke keranjang atau checkout normal. Satu lelang hanya untuk satu barang.

- Pembeli: melihat daftar lelang, detail, countdown, riwayat bid, memasang bid, buyout, menonton lelang, dan membayar pesanan jika menang.
- Penjual: mengirim lelang untuk moderasi, memantau lelang dan bid, membatalkan lelang yang belum tayang.
- Admin: membuka menu `Lelang` untuk menyetujui, menolak, dan menutup paksa lelang. Halaman detail lelang menampilkan produk, penjual, jadwal, seluruh bid terbaru, jumlah pemantau, pemenang, dan pesanan terkait.
- Admin juga memiliki menu `Poin` untuk memantau poin beredar, aturan poin, saldo pelanggan, dan riwayat ledger.
- Pemenang: mendapatkan pesanan otomatis dengan total harga bid + estimasi ongkir Rp20.000 dan batas bayar 24 jam.

## Aturan Lelang

1. Harga awal dan kelipatan bid ditentukan penjual. Bid harus naik minimal sebesar kelipatan.
2. Penjual tidak boleh memasang bid pada lelangnya sendiri.
3. Pemenang sementara tidak boleh menaikkan bidnya sendiri sampai ada penantang.
4. Buyout (opsional) langsung menutup lelang dan membuat pesanan pemenang.
5. Anti-sniping: bid pada 2 menit terakhir memperpanjang lelang 2 menit, maksimal 5 kali (10 menit total).
6. Setelah waktu habis, bid tertinggi menang dan pesanan otomatis dibuat.
7. Jika pemenang tidak membayar dalam 24 jam, pesanan dibatalkan, lelang menjadi tidak terjual, dan barang dikembalikan ke penjual.
8. Lelang yang belum disetujui admin tidak tayang. Lelang yang ditolak menampilkan alasan penolakan.

## Status

| Status | Arti |
| --- | --- |
| `pending_review` | Menunggu persetujuan admin |
| `active` | Tayang dan menerima bid |
| `ended` | Waktu habis, pesanan pemenang sudah dibuat |
| `sold` | Terjual melalui buyout |
| `unsold` | Habis tanpa pemenang atau pemenang tidak membayar |
| `cancelled` | Dibatalkan penjual/admin |
| `rejected` | Ditolak admin |

## Halaman Android

- `Lelang` di bottom navigation: daftar lelang aktif, segera berakhir, dan riwayat.
- Detail lelang: countdown server, harga, bid minimum, riwayat bid, penjual, buyout, dan tombol bayar untuk pemenang. Data detail disegarkan otomatis tiap 20 detik saat lelang aktif agar bid dan perpanjangan waktu tetap terbaru.
- Pemenang dapat melihat alamat pengiriman pada kartu hasil lelang dan menggantinya sebelum pembayaran melalui tombol `Ubah alamat`.
- `Profil -> Lelang Saya`: tab lelang milik sendiri dan tab bid yang pernah dipasang.
- `Jual -> Lelang`: formulir pengajuan lelang dengan foto, kategori, harga awal, kelipatan, buyout, dan durasi.
- Detail produk lelang menampilkan tombol `Ikut Lelang` yang membuka detail lelang.

## Endpoint API

Publik:

- `GET /api/auctions?status=active|ending|history`
- `GET /api/auctions/{id}`

Perlu token Sanctum:

- `POST /api/auctions` (multipart)
- `POST /api/auctions/{id}/bids` body `{ "amount": 130000 }`
- `POST /api/auctions/{id}/buyout`
- `POST /api/auctions/{id}/watch`
- `POST /api/auctions/{id}/cancel`
- `PATCH /api/auctions/{id}/shipping-address` body `{ "address_id": 3 }` (khusus pemenang, sebelum pembayaran)
- `GET /api/my-auctions`
- `GET /api/my-bids`

Pembayaran pemenang memakai endpoint checkout yang sudah ada: `POST /api/checkout` dengan body `{ "order_id": 27 }`.

## Perintah

```bash
php artisan migrate
php artisan db:seed --class=AuctionSeeder
php artisan auctions:close
php artisan schedule:work
```

`auctions:close` menutup lelang yang waktunya habis dan membatalkan pesanan pemenang yang melewati batas bayar. Penjadwalan berjalan setiap menit melalui `routes/console.php`.

## Akun Demo

- Admin: `admin@trifhop.com` / `Trifhop#Admin2026`
- Penjual demo: user `Rafidd` (id 4)

`AuctionSeeder` membuat tiga lelang aktif dan satu lelang `pending_review` untuk contoh antrean moderasi admin.

## Checklist Uji Manual

1. Jalankan backend `php artisan serve --host=0.0.0.0 --port=8000` dan `php artisan schedule:work`.
2. Login sebagai penjual, buka `Jual`, pilih jenis lelang, isi formulir, lalu kirim.
3. Login admin, buka `Admin -> Lelang`, buka detail lelang, lalu setujui lelang baru. Periksa halaman `Admin -> Poin` untuk memastikan saldo dan ledger poin tampil.
4. Login pembeli, buka `Lelang`, pilih barang, pasang bid di atas bid minimum.
5. Coba bid di bawah minimum, bid oleh penjual, dan bid oleh pemenang sementara; semuanya harus ditolak dengan pesan jelas.
6. Uji buyout pada lelang yang punya harga buyout; pesanan pemenang harus muncul.
7. Dari detail lelang pemenang, ubah alamat pengiriman, lalu tekan bayar; dialog Midtrans harus terbuka dan alamat pada pesanan ikut berubah.
8. Set `payment_deadline` ke masa lalu, jalankan `php artisan auctions:close`, lalu pastikan pesanan `cancelled`, pembayaran `EXPIRED`, lelang `unsold`, dan stok kembali 1.
9. Coba tambahkan produk lelang ke keranjang atau checkout normal lewat API; backend harus menolak dengan HTTP 422.

## Catatan Teknis

- Tabel: `auctions`, `auction_bids`, `auction_watchers`; kolom baru `products.sale_type`, `transactions.order_type`, `transactions.auction_id`.
- Lelang memakai `Transaction` dan `TransactionDetail` yang sama dengan checkout biasa, sehingga riwayat pesanan, pembayaran, dan escrow tetap konsisten.
- Countdown memakai `ends_at_epoch` dan `server_time` dari server agar tidak bergantung pada jam perangkat.
- Semua aksi bid, buyout, dan penutupan lelang memakai transaksi database dan `lockForUpdate` untuk menghindari benturan bid bersamaan.
- Produk dengan `sale_type = auction` dikecualikan dari katalog, kategori, toko, keranjang, sinkronisasi keranjang, dan pembuatan pesanan biasa. Pembelian hanya lewat bid/buyout agar tidak ada bypass harga.
- Pesanan pemenang awalnya memakai alamat utama pembeli saat lelang ditutup. Jika belum ada alamat, alamat ditandai untuk dikonfirmasi. Pemenang dapat memilih alamat lain melalui `PATCH /api/auctions/{id}/shipping-address` selama pesanan belum dibayar atau dibatalkan.
- Menu admin modern memakai `layouts.admin` dan komponen `components/admin/sidebar.blade.php`. Badge lelang menunggu review dihitung dari `Auction::where('status', 'pending_review')`.