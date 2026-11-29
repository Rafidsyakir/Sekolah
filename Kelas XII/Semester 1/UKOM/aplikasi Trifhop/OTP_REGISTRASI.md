# 🔐 Verifikasi Kode OTP Registrasi

Fitur ini menambahkan **verifikasi kode OTP (6 digit) yang dikirim ke email** saat
user melakukan registrasi di aplikasi Android.

Login **tidak berubah** (tetap email + password), sehingga akun maupun admin yang
sudah ada tetap bisa login seperti biasa tanpa terkendala.

---

## 🔄 Alur Registrasi

```
[App] Isi form (nama, email, password)
        │
        ▼
POST /api/register ─────────► Buat kode OTP (6 digit), simpan sementara di
        │                      tabel `registration_otps`, kirim ke email.
        │                      ⚠️ User BELUM dibuat di tabel `users`.
        ▼
[App] Layar "Verify Email" (masukkan 6 digit kode)
        │
        ▼
POST /api/register/verify-otp ► Cocokkan kode.
        │                       Jika benar: buat user + token (langsung login).
        ▼
[App] Masuk ke Home
```

Keuntungan pendekatan ini:

- User yang **belum** verifikasi tidak pernah masuk ke tabel `users`, jadi
  tidak bisa login dengan cara bypass.
- Alur login & data user lama sama sekali tidak tersentuh.
- Password tetap disimpan dalam bentuk hash di tabel sementara.

---

## ⚙️ Konfigurasi (WAJIB: SMTP)

Secara default proyek ini memakai `MAIL_MAILER=log`, artinya email **tidak benar-benar
terkirim** dan kode OTP hanya tercatat di `trifhop/storage/logs/laravel.log`.
Agar kode OTP terkirim ke email, atur SMTP di file `trifhop/.env`.

### Contoh konfigurasi Gmail

1. Aktifkan **2-Step Verification** di akun Google.
2. Buat **App Password** (16 digit): <https://myaccount.google.com/apppasswords>
3. Isi `trifhop/.env`:

```env
MAIL_MAILER=smtp
MAIL_SCHEME=tls
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
MAIL_USERNAME=emailanda@gmail.com
MAIL_PASSWORD=16digitapppassword
MAIL_FROM_ADDRESS=emailanda@gmail.com
MAIL_FROM_NAME="Trifhop"
```

4. Bersihkan cache config:

```bash
cd trifhop
php artisan config:clear
```

> Tips: bila pengiriman gagal (mis. kredensial salah), API akan mengembalikan pesan
> yang jelas ke aplikasi (`Kode OTP gagal dikirim ke email...`), bukan error 500 tanpa penjelasan.

### Pengaturan OTP (opsional)

```env
OTP_LENGTH=6                      # jumlah digit
OTP_EXPIRES_IN_MINUTES=10         # masa berlaku kode
OTP_MAX_ATTEMPTS=5                # batas salah memasukkan kode
OTP_RESEND_COOLDOWN_SECONDS=60    # jeda minimal kirim ulang
```

---

## 🚀 Menjalankan

```bash
cd trifhop
php artisan migrate        # membuat tabel registration_otps + cache
php artisan serve          # jalankan backend
```

Lalu build & jalankan aplikasi Android (`frontend apk`).
Pastikan `BASE_URL` di `ApiConfig.kt` sudah menunjuk ke IP server Laravel.

---

## 🧪 Testing Tanpa SMTP

Jika belum sempat menyiapkan SMTP, kode OTP tetap bisa dilihat (untuk keperluan uji)
di file log email:

```bash
cd trifhop
Get-Content storage\logs\laravel.log -Tail 100   # Windows PowerShell
# atau: tail -n 100 storage/logs/laravel.log     # Linux/Mac
```

Cari baris berisi `<span ...>123456</span>` pada email yang terkirim.

Jalankan juga test otomatis:

```bash
php artisan test --filter=RegistrationOtpTest
```

---

## 🔌 Endpoint API

| Method | Endpoint | Body | Keterangan |
|--------|----------|------|------------|
| POST | `/api/register` | `name`, `email`, `password`, `phone?`, `address?` | Validasi data & kirim OTP. Mengembalikan `data.email`, `data.expires_in_seconds`, `data.resend_cooldown_seconds`. |
| POST | `/api/register/verify-otp` | `email`, `otp` | Verifikasi kode. Jika berhasil: `data.user` + `data.token` (auto-login). |
| POST | `/api/register/resend-otp` | `email` | Kirim ulang kode (mengikuti cooldown). |
| POST | `/api/login` | `email`, `password` | **Tidak berubah.** |

### Contoh response

**Minta OTP (200)**

```json
{
  "success": true,
  "message": "Kode OTP telah dikirim ke email Anda...",
  "data": {
    "email": "budi@example.com",
    "requires_verification": true,
    "expires_in_seconds": 600,
    "resend_cooldown_seconds": 60
  }
}
```

**Verifikasi berhasil (201)**

```json
{
  "success": true,
  "message": "Verifikasi berhasil. Akun Anda sudah aktif.",
  "data": {
    "user": { "id": 5, "name": "Budi", "email": "budi@example.com", "role": "customer" },
    "token": "1|xxxxxxxx"
  }
}
```

**Verifikasi gagal (422)**

```json
{
  "success": false,
  "message": "Kode OTP salah. Sisa percobaan: 4.",
  "remaining_attempts": 4
}
```

---

## 🛡️ Keamanan

- Kode OTP disimpan sebagai **hash** (bcrypt), bukan teks biasa.
- Masa berlaku + batas percobaan + jeda kirim ulang.
- Endpoint OTP diberi **rate limit** (`throttle`) per IP.
- Email dinormalisasi (huruf kecil) dan dicek duplikat tanpa memandang besar/kecil huruf.
- Baris OTP kedaluwarsa dibersihkan otomatis saat registrasi baru.

---

## 🧯 Troubleshooting

| Masalah | Solusi |
|---------|--------|
| Tidak menerima email OTP | Pastikan `MAIL_MAILER=smtp` dan kredensial benar; cek folder **Spam**; jalankan `php artisan config:clear`. |
| `no such table: cache` | Jalankan `php artisan migrate` (membuat tabel `cache` untuk rate limit). |
| Kode selalu dianggap salah | Pastikan clock server & waktu kode belum kedaluwarsa (default 10 menit). |
| Gagal kirim dari Gmail | Gunakan **App Password**, bukan password akun; `MAIL_FROM_ADDRESS` sebaiknya sama dengan `MAIL_USERNAME`. |
| Ingin ubah masa berlaku kode | Ubah `OTP_EXPIRES_IN_MINUTES` di `.env` lalu `php artisan config:clear`. |
