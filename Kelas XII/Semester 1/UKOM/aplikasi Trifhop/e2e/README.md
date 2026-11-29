# UI Smoke Test Admin

Pengujian end-to-end ringan untuk memastikan alur admin utama tetap berjalan:

- tamu yang membuka dashboard dialihkan ke halaman login;
- admin dapat login, membuka halaman laporan, lalu mengunduh PDF dan CSV.

## Prasyarat

- Node.js 20 atau lebih baru.
- Server Laravel berjalan di `http://127.0.0.1:8000`.
- Chrome terpasang (lokal) **atau** browser Chromium Playwright (CI).

## Menjalankan

```powershell
cd e2e
npm install

# dari root proyek, di terminal lain:
# cd trifhop; php artisan serve --host=127.0.0.1 --port=8000

$env:PLAYWRIGHT_CHANNEL="chrome"
$env:E2E_ADMIN_PASSWORD="Trifhop#Admin2026"
npx playwright test
```

Untuk melihat browser: `npx playwright test --headed`. Untuk CI, biarkan
`PLAYWRIGHT_CHANNEL` kosong setelah `npx playwright install --with-deps chromium`.

Variabel opsional: `E2E_BASE_URL`, `E2E_ADMIN_EMAIL`, `E2E_ADMIN_PASSWORD`.

## Screenshot laporan

```powershell
$env:PLAYWRIGHT_CHANNEL="chrome"
npm run screenshot:reports
```

Hasil ditulis ke `../DOKUMENTASI/screenshots/reports-light.png`.

## Catatan

- Test ini tidak mengubah data; hanya membaca laporan dan mengunduh berkas.
- Database demo harus berisi akun admin dari `UserSeeder`.
- Cakupan sengaja kecil agar stabil; pengujian fitur Laravel yang lebih rinci ada di
  `trifhop/tests/Feature`.
