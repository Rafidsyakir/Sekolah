# 03 — Dokumentasi API

## 1. Dasar

| Item | Nilai |
|---|---|
| Base URL lokal | `http://127.0.0.1:8000/api` |
| Format | JSON (`Accept: application/json`) |
| Autentikasi | `Authorization: Bearer <token>` dari Sanctum |
| Login | `POST /api/login` |
| Total endpoint | 71 route API (lihat tabel di bawah) |

Response mengikuti pola umum:

```json
{
  "success": true,
  "message": "Deskripsi singkat",
  "data": {}
}
```

Error validasi mengembalikan HTTP `422` dengan `errors`, sedangkan token tidak valid
mengembalikan `401`. Endpoint autentikasi dibatasi **10 permintaan/menit**; jika terlampaui,
API mengembalikan HTTP `429`. Perhatikan bahwa sebagian pesan masih berbahasa Inggris;
kontrak utamanya adalah `success` dan HTTP status.

## 2. Endpoint publik

| Method | Path | Keterangan |
|---|---|---|
| POST | `/api/register` | Registrasi, mengirim OTP ke email |
| POST | `/api/register/verify-otp` | Verifikasi OTP dan membuat akun |
| POST | `/api/register/resend-otp` | Kirim ulang OTP |
| POST | `/api/login` | Login email/password, menghasilkan token |
| POST | `/api/auth/google` | Login dengan Google ID token |
| POST | `/api/forgot-password/request` | Minta kode reset password |
| POST | `/api/forgot-password/resend` | Kirim ulang kode reset |
| POST | `/api/forgot-password/reset` | Reset password dengan kode |
| GET | `/api/products` | Daftar produk (filter/pencarian/pagination) |
| GET | `/api/products/{id}` | Detail produk |
| GET | `/api/products/category/{categorySlug}` | Produk per kategori |
| GET | `/api/products/{id}/reviews` | Ulasan produk |
| GET | `/api/categories` | Daftar kategori |
| GET | `/api/categories/{id}` | Detail kategori |
| GET | `/api/sellers/{id}` | Profil penjual |
| POST | `/api/midtrans/notification` | Webhook pembayaran (dipanggil Midtrans) |

## 3. Endpoint terautentikasi

### Akun

| Method | Path | Keterangan |
|---|---|---|
| GET | `/api/me` | Profil pengguna saat ini |
| GET | `/api/user` | Alias profil pengguna |
| PUT | `/api/user/profile` | Perbarui nama/telepon/alamat |
| POST | `/api/user/change-password` | Ubah password |
| POST | `/api/logout` | Cabut token saat ini |

### Alamat

| Method | Path | Keterangan |
|---|---|---|
| GET | `/api/addresses` | Daftar alamat |
| POST | `/api/addresses` | Tambah alamat |
| PUT | `/api/addresses/{id}` | Ubah alamat |
| DELETE | `/api/addresses/{id}` | Hapus alamat |
| POST | `/api/addresses/{id}/default` | Jadikan alamat utama |

### Cart dan wishlist

| Method | Path | Keterangan |
|---|---|---|
| GET | `/api/cart` | Isi keranjang |
| POST | `/api/cart` | Tambah produk ke keranjang |
| PUT | `/api/cart/{productId}` | Ubah jumlah |
| DELETE | `/api/cart/{productId}` | Hapus item |
| DELETE | `/api/cart` | Kosongkan keranjang |
| POST | `/api/cart/sync` | Sinkronisasi keranjang lokal |
| GET | `/api/wishlist` | Daftar wishlist |
| POST | `/api/wishlist` | Tambah wishlist |
| POST | `/api/wishlist/sync` | Sinkronisasi wishlist |
| DELETE | `/api/wishlist/{productId}` | Hapus wishlist |

### Pesanan dan pembayaran

| Method | Path | Keterangan |
|---|---|---|
| POST | `/api/orders` | Buat pesanan dari produk (checkout) |
| GET | `/api/orders/current` | Pesanan aktif |
| GET | `/api/orders/past` | Riwayat pesanan |
| GET | `/api/orders/{id}` | Detail pesanan |
| GET | `/api/orders/track/{invoiceCode}` | Lacak berdasarkan invoice |
| POST | `/api/orders/{id}/cancel` | Batalkan pesanan |
| POST | `/api/orders/{id}/confirm-received` | Konfirmasi barang diterima |
| GET | `/api/orders/{id}/payment-status` | Cek status pembayaran |
| POST | `/api/checkout` | Buat Snap token/redirect Midtrans |
| POST | `/api/coupons/validate` | Validasi kupon |
| POST | `/api/shipping/cost` | Hitung ongkos kirim |

### Penjual dan konsinyasi

| Method | Path | Keterangan |
|---|---|---|
| POST | `/api/products` | Ajukan produk baru |
| GET | `/api/my-products` | Produk milik pengguna |
| GET | `/api/seller/products` | Produk seller |
| GET | `/api/seller/orders` | Pesanan yang berisi produk seller |
| GET | `/api/seller/stats` | Statistik seller |
| GET | `/api/seller/earnings` | Pendapatan seller |
| POST | `/api/seller/orders/{id}/packed` | Tandai sudah dikemas |
| POST | `/api/seller/orders/{id}/shipping` | Tandai dikirim |
| GET | `/api/wallet` | Saldo dan mutasi wallet |
| POST | `/api/wallet/withdraw` | Ajukan penarikan saldo |
| GET | `/api/referral` | Informasi referral |

### Interaksi

| Method | Path | Keterangan |
|---|---|---|
| POST | `/api/products/{productId}/reviews` | Tulis ulasan |
| DELETE | `/api/products/{productId}/reviews` | Hapus ulasan |
| GET | `/api/notifications` | Daftar notifikasi |
| GET | `/api/notifications/unread-count` | Jumlah belum dibaca |
| POST | `/api/notifications/{id}/read` | Tandai satu sudah dibaca |
| POST | `/api/notifications/read-all` | Tandai semua sudah dibaca |
| GET | `/api/chats` | Daftar percakapan |
| POST | `/api/chats` | Mulai percakapan |
| GET | `/api/chats/{id}` | Detail percakapan |
| POST | `/api/chats/{id}/messages` | Kirim pesan |
| GET | `/api/chats/unread-count` | Jumlah chat belum dibaca |
| GET | `/api/offers/mine` | Penawaran milik pengguna |
| POST | `/api/offers/{id}/respond` | Terima/tolak penawaran |

## 4. Contoh alur login

```http
POST /api/login HTTP/1.1
Host: 127.0.0.1:8000
Content-Type: application/json
Accept: application/json

{
  "email": "customer@test.com",
  "password": "Trifhop#Customer2026"
}
```

Respons `200`:

```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "user": { "id": 2, "name": "Customer Test", "role": "customer" },
    "token": "1|contoh-token-sanctum"
  }
}
```

Gunakan token tersebut pada request berikutnya:

```http
GET /api/orders/current HTTP/1.1
Authorization: Bearer 1|contoh-token-sanctum
Accept: application/json
```

## 5. Contoh membuat pesanan

Ambil `id` produk dari `GET /api/products`, lalu:

```http
POST /api/orders HTTP/1.1
Authorization: Bearer <token>
Content-Type: application/json
Accept: application/json

{
  "products": [
    { "id": 1, "quantity": 1 }
  ],
  "address_id": 1,
  "shipping_fee": 0,
  "courier": "jne",
  "courier_service": "REG",
  "client_order_id": "demo-order-001"
}
```

Respons `201` berisi objek transaksi, termasuk `id` dan `invoice_code`. Untuk membuat
pembayaran Midtrans:

```http
POST /api/checkout HTTP/1.1
Authorization: Bearer <token>
Content-Type: application/json

{ "order_id": 1 }
}
```

Respons berisi `snap_token`, `redirect_url`, dan `payment_url` yang dapat dibuka aplikasi.

## 6. Koleksi Postman

Impor file [postman/Trifhop-API.postman_collection.json](postman/Trifhop-API.postman_collection.json).
Koleksi memakai variabel:

| Variabel | Default | Fungsi |
|---|---|---|
| `base_url` | `http://127.0.0.1:8000` | Alamat server |
| `token` | (kosong) | Diisi otomatis setelah request Login sukses |
| `product_id` | `1` | Contoh produk untuk detail/cart |

Jalankan request **Auth → Login** terlebih dahulu. Script test pada request tersebut
menyimpan `data.token` ke variabel koleksi.

## 7. Catatan OTP dan keamanan

- Saat `MAIL_MAILER=log`, kode OTP dicatat di `storage/logs/laravel.log`, bukan dikirim ke email.
  Ini hanya untuk pengembangan lokal.
- Jangan menaruh server key Midtrans di aplikasi Android; server key hanya berada di `.env` backend.
- Token Sanctum bersifat rahasia. Jangan menempelkannya di laporan, screenshot, atau repositori.
- Webhook Midtrans diverifikasi dengan signature sebelum status pembayaran diubah.
