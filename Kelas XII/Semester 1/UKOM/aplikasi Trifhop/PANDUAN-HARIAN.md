# Panduan Harian: Menjalankan Trifhop

Untuk dipakai setiap hari. Ikuti satu jalur saja: **Jalur A** (dari internet,
lewat ngrok) atau **Jalur B** (satu Wi-Fi, tanpa ngrok).

---

## Ringkasan cepat

| Mau apa | Perintah | APK dipakai |
| --- | --- | --- |
| Uji dari internet (HP pakai data/Wi-Fi lain) | `.\run-ngrok.bat` | hasil build baru |
| Uji di rumah, satu Wi-Fi | `.\tunnel.ps1 -Lan -BuildApk` | hasil build baru |
| Cek apakah semuanya hidup | `.\tunnel.ps1 -Status` | - |
| Matikan semuanya | `.\tunnel.ps1 -Stop` | - |

**Aturan emas:** URL ngrok **berganti setiap kali ngrok dinyalakan ulang**.
Setiap kali Anda menjalankan ulang runner, **APK harus dibangun ulang dan
dipasang ulang**. Kalau tidak, aplikasi mencari alamat lama dan muncul
*"failed to connect"*.

---

## Jalur A - Lewat ngrok (disarankan untuk demo/pengujian jarak jauh)

### 1. Nyalakan runner

Buka PowerShell di folder `aplikasi Trifhop`, lalu:

```powershell
.\run-ngrok.bat
```

Tunggu sampai muncul:

```
  Siap dipakai
  --------------
  Web Admin (ngrok)    : https://xxxx.ngrok-free.app/admin
  API untuk Android    : https://xxxx.ngrok-free.app/api/
  Callback Midtrans    : https://xxxx.ngrok-free.app/api/midtrans/notification
```

Yang dijalankan otomatis: Laravel server, scheduler (tiap menit), ngrok,
penulisan URL ke `.env` **dan** `build.gradle.kts`, lalu build APK.

### 2. Cek kesehatan (opsional, 5 detik)

Di terminal **baru**:

```powershell
.\tunnel.ps1 -Status
```

Harus muncul dua baris `[OK]`:

```
[OK] Server lokal : hidup (port 8000 menjawab)
[OK] Terowongan   : hidup (https://xxxx.ngrok-free.app)
```

Kalau salah satu bukan `[OK]`, jangan lanjut - lihat bagian *Bila bermasalah*.

### 3. Pasang APK

Ambil dari `frontend apk\app\build\outputs\apk\debug\app-debug.apk`, lalu
install ke HP (kirim via WhatsApp/Drive/USB, atau `adb install -r`).

### 4. Verifikasi di HP sebelum menguji alur lain

Buka aplikasi -> halaman **Login** -> tekan **Info Koneksi** -> **Tes Koneksi**.

Harus tampil:
- Mode: **TUNNEL**
- Base URL: `https://xxxx.ngrok-free.app/`
- **Terhubung**, HTTP Status **200**

Baru setelah ini uji alur lain (jual barang, beli, lelang, chat).

### 5. Setelah selesai

```powershell
.\tunnel.ps1 -Stop
```

Pastikan muncul `Port 8000 & 4040 bebas.`

---

## Jalur B - Satu Wi-Fi, tanpa ngrok

Lebih cepat, tapi HP dan laptop harus di jaringan yang sama.

```powershell
.\tunnel.ps1 -Lan -BuildApk
```

APK hasil build ini menunjuk ke `http://<IP-laptop>:8000`. Pastikan di layar
**Info Koneksi** mode tertulis **LAN** dan IP-nya sama dengan IP Wi-Fi laptop.

> IP laptop bisa berubah bila pindah jaringan atau setelah router restart.
> Kalau berubah, jalankan lagi `.\tunnel.ps1 -Lan -BuildApk` (atau
> `.\update-server-ip.ps1`) lalu install ulang APK.

---

## Urutan uji yang disarankan

Uji dari yang paling dasar. Kalau satu langkah gagal, jangan lanjut.

1. **Koneksi** - Login -> Info Koneksi -> Tes Koneksi (harus 200).
2. **Registrasi** - daftar akun baru, selesaikan Slider Puzzle Captcha.
3. **Login** - akun baru dan akun lama.
4. **Web Admin** - buka `/admin`, login `admin@trifhop.com`.
5. **Jual barang** - unggah produk dari HP -> moderasi di Web Admin -> produk muncul.
6. **Beli barang (fixed price)** - checkout -> Midtrans Snap -> bayar di sandbox.
   Setelah bayar, status pesanan di Web Admin harus berubah sendiri.
7. **Lelang** - pasang penawaran -> tunggu penutupan oleh scheduler.
8. **Pengiriman** - Web Admin isi nomor resi -> terlihat di aplikasi.
9. **Konfirmasi** - "Konfirmasi Barang Diterima" di HP -> saldo wallet dan poin bertambah.
10. **Batas 24 jam** - pesanan belum dibayar otomatis kedaluwarsa oleh `orders:expire`.

Untuk langkah 6, **ngrok harus tetap hidup** sampai pembayaran selesai. Kalau
runner dimatikan di tengah jalan, Midtrans tidak bisa mengirim notifikasi.

---

## Hal yang paling sering membuat "failed"

| Penyebab | Tanda | Solusi |
| --- | --- | --- |
| APK lama, URL ngrok sudah berganti | Info Koneksi gagal, mode TUNNEL tapi URL beda | Jalankan ulang `.\run-ngrok.bat`, install ulang APK |
| Runner dimatikan | Info Koneksi gagal total | Nyalakan lagi, build & install ulang |
| Port tertahan proses lama | `Port 8000 dipakai` | `.\tunnel.ps1 -Stop`, lalu nyalakan lagi |
| HP di jaringan lain pada mode LAN | gagal di Info Koneksi, mode LAN | Pakai Jalur A (ngrok), atau sambungkan HP ke Wi-Fi yang sama |
| IP laptop berubah (mode LAN) | gagal, IP di APK tidak cocok | `.\tunnel.ps1 -Lan -BuildApk` |
| `php` tidak ditemukan | runner langsung error | Nyalakan XAMPP/Apache, atau pastikan `php` ada di PATH |

**Catatan ngrok gratis:** kalau membuka Web Admin di browser dan muncul halaman
peringatan ngrok, tekan **Visit Site** sekali. Aplikasi Android tidak terpengaruh.

---

## Yang TIDAK perlu dilakukan setiap hari

- Mengisi authtoken ngrok (sudah tersimpan, sekali saja).
- Mengunduh/menginstal ngrok.
- Mengubah `.env` atau `build.gradle.kts` secara manual - semuanya diurus runner.
- Menjalankan `php artisan serve` / `schedule:work` terpisah - sudah termasuk.

---

## Kalau semuanya terasa aneh

Ulangi dari nol. Ini selalu aman:

```powershell
.\tunnel.ps1 -Stop
.\run-ngrok.bat
```

Lalu install ulang APK. Jangan lupa cek layar **Info Koneksi** dulu sebelum
menyimpulkan aplikasi bermasalah - layar itu menunjukkan alamat yang dipakai
APK dan apakah server benar-benar menjawab.
