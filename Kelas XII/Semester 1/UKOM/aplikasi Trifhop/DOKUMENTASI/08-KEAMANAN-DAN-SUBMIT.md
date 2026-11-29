# Keamanan dan Paket Submit

Dokumen ini menjelaskan langkah pengamanan yang sudah diterapkan dan cara menyiapkan
paket proyek tanpa membocorkan kredensial.

## Yang sudah dirotasi

| Kredensial | Tindakan | Bukti |
|---|---|---|
| `APP_KEY` Laravel | Diganti dengan key baru | `php artisan key:generate --force` |
| Password admin demo | Diganti dari password lama | `UserSeeder` dan database demo |
| Password customer demo | Diganti dari password lama | `UserSeeder` dan database demo |

Kredensial demo saat ini:

| Peran | Email | Password |
|---|---|---|
| Admin | `admin@trifhop.com` | `Trifhop#Admin2026` |
| Customer | `customer@test.com` | `Trifhop#Customer2026` |

> Ganti lagi sebelum presentasi jika proyek pernah dibagikan. Jangan memakai kredensial
> ini untuk produksi.

## Yang tidak dapat dirotasi dari kode

Kunci Midtrans dan password aplikasi SMTP berada di akun layanan eksternal. Saya tidak
memiliki akses ke dashboard layanan tersebut, jadi kunci itu **tidak bisa diganti hanya
dengan mengubah kode**. Pemilik proyek harus:

1. Masuk ke dashboard Midtrans sandbox, membuat **Server Key/Client Key baru**, lalu
   menonaktifkan key lama.
2. Masuk ke pengaturan akun email, mencabut **app password** lama, membuat app password
   baru, lalu memperbaruinya di `.env` lokal.
3. Membersihkan riwayat tangkapan layar/chat yang pernah menampilkan key tersebut.

Jika key lama pernah dibagikan, anggap key tersebut sudah bocor sampai benar-benar dicabut.

## Aturan `.env`

`.env` berisi rahasia dan **tidak boleh** ikut paket submit, repository, atau file ZIP.
`trifhop/.gitignore` sudah mengabaikan `.env`; workflow CI juga memeriksa agar file itu tidak
terlacak.

Untuk mesin baru:

```powershell
cd trifhop
Copy-Item .env.example .env
php artisan key:generate
New-Item -ItemType File database/database.sqlite -Force
# isi kredensial Midtrans/SMTP secara lokal bila diperlukan
php artisan migrate --seed
php artisan storage:link
```

Gunakan `APP_DEBUG=false` dan `LOG_LEVEL=warning` pada saat demo. Untuk pengembangan lokal,
`APP_DEBUG=true` boleh dipakai sementara, tetapi jangan pernah disertakan saat submit.

## Membuat paket submit

Jalankan dari root proyek:

```powershell
powershell -ExecutionPolicy Bypass -File .\DOKUMENTASI\scripts\paket-submit.ps1
```

Hasil default: `DOKUMENTASI/submission/Trifhop-UKK.zip`. Script:

- menyalin proyek ke folder sementara,
- membuang `.env`, `vendor`, `node_modules`, cache, log, database runtime, dan build Android,
- menyertakan aset admin yang sudah dibangun di `public/build` beserta gambar seed produk,
- menambahkan APK debug bila tersedia,
- memeriksa isi ZIP agar tidak ada `.env`,
- gagal bila file rahasia ikut masuk.

Opsi:

```powershell
# sertakan vendor agar bisa langsung dijalankan tanpa composer install
.\DOKUMENTASI\scripts\paket-submit.ps1 -IncludeVendor

# sertakan database demo (berisi data contoh; jangan dipakai untuk data nyata)
.\DOKUMENTASI\scripts\paket-submit.ps1 -IncludeDatabase
```

Sebelum membuat paket, jalankan `npm ci` dan `npm run build` di folder `trifhop` jika Blade,
CSS, atau JS baru saja diubah. ZIP menyertakan `public/build`, tetapi tidak menyertakan
`node_modules`.

## Checklist sebelum menyerahkan

- [ ] `.env` tidak ada di ZIP; hanya `.env.example`.
- [ ] `APP_KEY` baru dan tidak dibagikan di chat.
- [ ] Password admin/customer demo sudah diganti.
- [ ] Kunci Midtrans/SMTP lama sudah dicabut di dashboard layanan.
- [ ] `php artisan test --compact` lulus.
- [ ] `npm --prefix e2e test` lulus dengan server berjalan.
- [ ] `public/build` terbaru dan `npm run build` sudah dijalankan setelah perubahan UI.
- [ ] APK diuji di perangkat/emulator.
- [ ] File crash log dan backup lama tidak ikut.
- [ ] Dokumen `DOKUMENTASI/README.md` dibuka dan tautannya diperiksa.
