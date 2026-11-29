# 07 — Catatan Penilai dan Penilaian Mandiri

> Bagian ini adalah **evaluasi mandiri** untuk persiapan, bukan nilai resmi dari penguji.
> Rubrik UKK dapat berbeda antar-sekolah; gunakan tabel ini sebagai bahan diskusi.

## 1. Tanggapan singkat jika saya menjadi penilai

Proyek ini berada di kategori **baik sampai sangat baik** untuk tugas ujian kompetensi.
Alasannya bukan karena jumlah halaman, tetapi karena ada alur yang utuh dan dapat
dipertanggungjawabkan:

- ada dua antarmuka yang benar-benar terhubung (web admin dan Android),
- ada peran, autentikasi, validasi, dan pembatasan akses,
- ada alur transaksi dari katalog → cart → checkout → pembayaran → status → laporan,
- ada fitur pendukung yang relevan (moderasi, kupon, wallet, poin, chat),
- ada pengujian otomatis dan dokumentasi teknis.

Yang membedakan proyek ini dari CRUD biasa adalah **konsistensi alur dan bukti**. Jika
demo berjalan lancar, proyek layak mendapat nilai tinggi. Risiko utamanya bukan pada
fitur, melainkan pada hal-hal operasional saat presentasi: koneksi untuk Midtrans/OTP,
pembayaran sandbox, dan kebersihan kredensial.

## 2. Estimasi kekuatan (bukan nilai resmi)

| Aspek | Bobot | Estimasi | Alasan |
|---|---:|---:|---|
| Fungsionalitas dan alur | 25 | 23 | Alur utama lengkap; beberapa fitur hanya perlu verifikasi di perangkat |
| Database dan relasi | 15 | 13 | Relasi jelas; ada tabel lama yang tidak dipakai |
| UI/UX | 15 | 14 | Konsisten, responsif, mode gelap, print, aset lokal tanpa CDN |
| Integrasi API/mobile | 15 | 14 | Sanctum, Midtrans, OTP, 71 endpoint |
| Keamanan | 10 | 8 | Hash, token, CSRF, validasi, rate limit, rotasi kredensial; lockout/2FA belum |
| Pengujian | 10 | 9 | 42 test/203 assertion + 2 UI smoke admin; Android belum E2E |
| Dokumentasi | 10 | 9 | Paket lengkap; screenshot Android belum ada |
| **Total estimasi** | **100** | **90** | Bergantung kelancaran demo dan pertanyaan penguji |

Kalibrasi realistis: **86–90/100** jika demo berjalan sesuai naskah. Jika pembayaran/OTP
gagal total dan tidak ada fallback, penilaian presentasi dapat turun.

## 3. Kekuatan yang layak ditonjolkan

1. **Alur end-to-end**, bukan mockup: data dari aplikasi masuk ke admin dan laporan.
2. **Pemisahan peran** admin/customer dengan middleware dan Sanctum.
3. **Moderasi konsinyasi** menunjukkan aturan bisnis, bukan sekadar CRUD.
4. **Perhitungan laporan konsisten** dengan pesanan `finished`; ada test khusus.
5. **UI admin dipoles**: mode gelap, responsif, empty state, print, CSV, dan PDF.
6. **Dokumentasi penilaian** memetakan fitur ke route dan bukti.
7. **Pengujian otomatis** untuk alur rawan: OTP, pembatalan, wallet, status pesanan, PDF,
   serta UI smoke admin lewat Playwright.
8. **Aset admin lokal**: Tailwind, Chart.js, font, ikon, dan gambar seed dibangun/disimpan
   lokal melalui Vite sehingga portal admin tidak bergantung pada CDN.
9. **CI dan paket submit** yang memeriksa `.env` agar tidak ikut terkirim.

## 4. Risiko yang mungkin ditanyakan penguji

| Risiko | Tingkat | Mitigasi saat ini | Saran berikutnya |
|---|---|---|---|
| Kredensial di `.env` | Tinggi | `APP_KEY` dan password demo sudah dirotasi; `.env` dikecualikan dari ZIP; CI memeriksa | Cabut key Midtrans/SMTP lama secara manual di dashboard layanan |
| `APP_DEBUG` | Sedang | Diset `false` pada `.env` demo | Pertahankan `false` saat presentasi |
| Query SQLite `strftime` | Rendah | Database demo SQLite | Porting query untuk MySQL |
| Tabel `orders`/`order_items` lama | Rendah | Alur aktif memakai `transactions` | Hapus migrasi/tabel lama jika yakin |
| Rate limit dasar ada, belum lockout/2FA | Sedang | `throttle:10,1` pada login/registrasi/OTP | Tambah lockout dan 2FA untuk admin |
| Log debug terlalu detail | Sedang | Metadata request dan token sudah dikurangi; `LOG_LEVEL=warning` | Audit seluruh `Log::info/error` |
| Pembayaran hanya sandbox | Rendah | Sudah dijelaskan | Jangan klaim transaksi nyata |
| UI E2E baru mencakup admin | Rendah | 2 smoke Playwright untuk login/laporan/PDF/CSV | Tambah Espresso untuk layar Android |

## 5. Yang sudah diperbaiki pada siklus penilaian ini

- **Konsistensi metrik:** “Produk terjual” dan pendapatan sekarang dihitung dari pesanan
  `finished` dan kuantitas detail, bukan dari status produk.
- **Laporan:** produk terlaris memakai harga saat pembelian dan kuantitas aktual.
- **Ekspor CSV laporan:** ringkasan, tren bulanan, kategori, dan produk terlaris.
- **Akses login:** `/login` dan `/admin/login` tersedia sebagai alias.
- **Bahasa:** pesan middleware admin dan identitas aplikasi menggunakan Bahasa Indonesia.
- **Privasi log:** header/token, token Snap, dan data alamat tidak lagi ditulis ke log pesanan.
- **Rate limit dasar:** login, registrasi, dan permintaan OTP dibatasi 10 permintaan/menit.
- **Dokumentasi:** paket penilaian, ERD, API, demo, pengujian, Postman, dan panduan submit.
- **Ekspor PDF laporan:** Dompdf dengan font DejaVu Sans, tanpa ketergantungan CDN.
- **Aset admin lokal:** Tailwind/Chart.js/font/ikon dibangun dengan Vite; seed produk memakai
  gambar lokal; UI smoke memastikan tidak ada request ke host eksternal.
- **CI:** workflow GitHub Actions untuk 42 test Laravel dan 2 UI smoke Playwright, termasuk
  langkah `npm ci` dan `npm run build`.
  Workflow sudah divalidasi secara lokal tetapi belum dieksekusi di GitHub pada sesi ini.
- **Keamanan submit:** `APP_KEY`/password demo dirotasi, `.env` dikecualikan, dan script
  `DOKUMENTASI/scripts/paket-submit.ps1` memeriksa isi ZIP.

## 6. Saran yang belum dikerjakan (jujur)

1. Lockout percobaan login, rate limit berbasis email, dan 2FA untuk admin (rate limit dasar sudah ada).
2. Audit log perubahan status pesanan dan produk (siapa, kapan, dari status apa).
3. Pengujian Espresso untuk layar Android; UI smoke Playwright baru mencakup admin.
4. Pemisahan role yang lebih rinci (admin, operator, seller) jika skala toko membesar.
5. Penyimpanan gambar di object storage dan optimasi gambar.
6. Screenshot Android dan video demo sebagai lampiran tambahan.
7. Rotasi key Midtrans/SMTP di dashboard eksternal; tidak dapat dilakukan dari kode.

## 7. Checklist sebelum menyerahkan/menilai

- [ ] Jalankan `php artisan test --compact` dan pastikan semua lulus.
- [ ] Jalankan `npm --prefix e2e test` saat server aktif.
- [ ] Setelah mengubah Blade/CSS/JS, jalankan `npm ci && npm run build` di folder `trifhop`.
- [ ] Buat paket dengan `DOKUMENTASI/scripts/paket-submit.ps1` dan pastikan tidak ada `.env`.
- [ ] Jalankan `php artisan config:clear` setelah mengubah `.env`.
- [ ] Pastikan `APP_DEBUG=false` untuk demo.
- [ ] Jangan sertakan `.env` berisi kredensial asli.
- [ ] Ganti password demo jika proyek dipublikasikan.
- [ ] Backup `database.sqlite` sebelum presentasi.
- [ ] Pastikan server dan Android memakai alamat IP yang sama.
- [ ] Uji login admin, login customer, checkout, dan laporan satu kali.
- [ ] Siapkan kode OTP cadangan dari log email.
- [ ] Buka tab Dasbor, Pesanan, dan Laporan sebelum mulai.
- [ ] Siapkan file CSV dan PDF hasil ekspor sebagai bukti cadangan.

## 8. Kalimat penutup yang disarankan

> “Proyek ini tidak hanya menampilkan halaman, tetapi menyelesaikan alur thrift dari
> pengajuan produk, moderasi, pembelian, pembayaran, pemrosesan, sampai laporan. Saya juga
> menyiapkan pengujian dan dokumentasi agar hasilnya dapat diverifikasi, bukan hanya dilihat.”
