# Menjalankan Trifhop lewat ngrok

Panduan singkat untuk menguji aplikasi Android dari internet memakai ngrok,
lengkap dengan Laravel server dan Laravel scheduler.

Semua perintah dijalankan dari folder **`aplikasi Trifhop`** (folder yang sama
dengan file `.ps1` ini).

---

## 0. Ringkasnya

```powershell
# Sekali saja
powershell -ExecutionPolicy Bypass -File .\install-ngrok.ps1
ngrok config add-authtoken <TOKEN_KAMU>

# Setiap kali mau menguji
.\run-ngrok.bat
```

Selesai. Skrip otomatis menyalakan Laravel server, scheduler, ngrok, menulis URL
ngrok ke `.env` **dan** ke `build.gradle.kts`, lalu membangun APK.

---

## 1. Pasang ngrok

### Cara A - otomatis (disarankan)

```powershell
powershell -ExecutionPolicy Bypass -File .\install-ngrok.ps1
```

Skrip mencoba `winget`, lalu mengunduh dari CDN resmi ke
`tools\ngrok\ngrok.exe`.

### Cara B - manual

1. Buka https://dashboard.ngrok.com/signup dan buat akun (gratis).
2. Unduh dari https://ngrok.com/download (Windows, amd64).
3. Ekstrak `ngrok.exe` ke `tools\ngrok\ngrok.exe` **atau** ke folder mana pun
   yang ada di `PATH`.

### Cara C - winget

```powershell
winget install --id Ngrok.Ngrok -e
```
Setelah itu **tutup dan buka lagi** terminalnya.

### Isi authtoken (wajib, sekali saja)

Ambil token di https://dashboard.ngrok.com/get-started/your-authtoken lalu:

```powershell
ngrok config add-authtoken <TOKEN_KAMU>
# atau bila ngrok ada di folder proyek:
.\tools\ngrok\ngrok.exe config add-authtoken <TOKEN_KAMU>
```

> **Token itu kredensial akunmu.**
> Jangan pernah menempelkannya di kode, di chat, atau di commit Git.
> File `.gitignore` di root sudah mengabaikan `tools/ngrok/`, `ngrok.exe`,
> dan `.devrunner-state.json`.

---

## 2. Menjalankan semuanya

| Perintah | Fungsi |
| --- | --- |
| `.\run-ngrok.bat` | Laravel server + scheduler + ngrok, lalu build APK (mode TUNNEL) |
| `.\tunnel.ps1` | Sama seperti di atas (dipanggil lewat PowerShell langsung) |
| `.\tunnel.ps1 -Lan` | Laravel server + scheduler saja, tanpa ngrok (mode LAN) |
| `.\tunnel.ps1 -NoBuild` | Seperti `-Lan`/mode ngrok tetapi tidak membangun APK |
| `.\tunnel.ps1 -Status` | Melihat alamat publik yang aktif |
| `.\tunnel.ps1 -Stop` | Menghentikan server, scheduler, dan ngrok |
| `.\tunnel.ps1 -Set https://xxxx.ngrok-free.app` | Mencatat URL ngrok manual (tanpa menyalakan server) |
| `.\update-server-ip.ps1` | Menyalakan mode LAN dan menyamakan IP laptop |

Contoh keluaran:

```
  Trifhop Dev Runner
  --------------------
  IP LAN laptop : 192.168.1.10
  Port backend  : 8000
  [OK] Laravel server PID 20320
  [OK] URL publik ngrok: https://xxxx-xx-xx-xx-xx.ngrok-free.app
  [OK] trifhop/.env  ->  TUNNEL_URL=https://xxxx.ngrok-free.app
  [OK] Android build.gradle.kts  ->  API_MODE=TUNNEL

  Siap dipakai
  --------------
  Web Admin (ngrok)    : https://xxxx.ngrok-free.app/admin
  API untuk Android    : https://xxxx.ngrok-free.app/api/
  Callback Midtrans    : https://xxxx.ngrok-free.app/api/midtrans/notification

  Hentikan semua       : .\tunnel.ps1 -Stop
```

---

## 3. Hal penting saat memakai ngrok

### URL berganti setiap ngrok dijalankan ulang

Akun ngrok gratis memberi URL acak yang **baru setiap kali** ngrok dimulai.
Karena itu, setiap kali restart:

1. Jalankan `.\run-ngrok.bat` lagi (skrip menulis URL baru sendiri), lalu
2. **build ulang APK** (skrip melakukannya otomatis) lalu install ulang di HP.

Repo ini **tidak** memakai URL statis karena berbayar. Jika nanti memakai
custom domain, cukup jalankan `.\tunnel.ps1 -Set https://domain-kamu`.

### Halaman peringatan "You are about to visit"

ngrok gratis menampilkan halaman peringatan pada permintaan browser (GET/HEAD)
yang tidak membawa header `ngrok-skip-browser-warning`.

- **Aplikasi Android tidak terpengaruh** karena Retrofit/OkHttp hanya memakai
  request API ke `https://.../api/...` — tetapi WebView Turnstile dan gambar
  Coil tetap aman karena keduanya memakai TLS + User-Agent standar.
- Kalau membuka Web Admin di browser dan muncul halaman peringatan, tekan
  **Visit Site** satu kali saja.

### Webhook Midtrans

Midtrans mengirim notifikasi ke URL yang didaftarkan saat transaksi dibuat.

- Backend sekarang otomatis memakai `TUNNEL_URL` aktif, jadi callback mengarah
  ke domain ngrok — bukan `127.0.0.1`.
- Jika `MIDTRANS_NOTIFICATION_URL` diisi manual di `.env`, nilai itu yang
  dipakai (berguna untuk produksi).
- Pastikan ngrok **masih hidup** saat menunggu pembayaran. Kalau ngrok mati,
  Midtrans tidak bisa mengirim `settlement`.
- Cek manual di dashboard Midtrans (Settings → Configuration → Notification URL)
  bila ingin memaksa satu URL.

### Scheduler tetap jalan

`php artisan schedule:work` dijalankan skrip, sehingga:

- `orders:expire` menutup pesanan yang lewat 24 jam,
- `auctions:close` menutup lelang yang waktunya habis.

Selama `run-ngrok.bat` hidup, kedua proses ini berjalan tiap menit.

---

## 4. Cara memastikan aplikasi bisa menghubungi server

1. Jalankan `.\run-ngrok.bat`.
2. Di HP, buka browser:
   `https://xxxx.ngrok-free.app/api/categories`
   → harus muncul JSON.
3. Buka aplikasi → halaman **Login** → tekan **Info Koneksi**.
   Layar menampilkan mode, base URL, hasil tes koneksi dan lama respons.

Bila gagal, layar Info Koneksi menampilkan langkah pemeriksaan yang relevan
dengan mode yang sedang dipakai.

---

## 5. Bila ada masalah

| Gejala | Penyebab & solusi |
| --- | --- |
| `ngrok: command not found` | Tutup-buka terminal setelah `winget install`, atau jalankan `install-ngrok.ps1`. |
| `ERR_NGROK_4018` | Authtoken belum diisi. Jalankan `ngrok config add-authtoken <TOKEN>`. |
| `Port 8000 sudah dipakai` | Server lama masih jalan. Jalankan `.\tunnel.ps1 -Stop`. |
| Aplikasi tetap memakai IP lama | APK belum dibangun ulang setelah URL berubah. Jalankan `.\run-ngrok.bat`. |
| Gambar produk tidak muncul | Buka `https://url-ngrok/storage/...` di browser; cek `php artisan trifhop:tunnel`. |
| Midtrans tidak mengubah status pesanan | ngrok sudah mati atau URL berubah. Restart runner lalu buat transaksi baru. |
| `php tidak ditemukan` | XAMPP/Laragon belum aktif atau `php` tidak ada di `PATH`. |

Perintah diagnostik cepat:

```powershell
.\tunnel.ps1 -Status          # alamat aktif + validasi
php artisan trifhop:tunnel --json
```

---

## 6. Log

| Berkas | Isi |
| --- | --- |
| `storage\logs\devrunner-server.log` | Output `php artisan serve` |
| `storage\logs\devrunner-scheduler.log` | Tugas terjadwal tiap menit |
| `storage\logs\devrunner-ngrok.log` | Log ngrok (termasuk URL publik) |
| `trifhop\storage\logs\laravel.log` | Error aplikasi |

---

## 7. Kembali ke mode LAN

```powershell
.\tunnel.ps1 -Lan
# atau
.\update-server-ip.ps1
```

Keduanya mengosongkan `TUNNEL_URL` dan memakai IP laptop kembali. Build ulang
APK agar aplikasi memakai alamat LAN.
