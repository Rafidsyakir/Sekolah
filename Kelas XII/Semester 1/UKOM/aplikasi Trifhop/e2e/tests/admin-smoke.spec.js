const { test, expect } = require('@playwright/test');
const fs = require('node:fs');

const adminEmail = process.env.E2E_ADMIN_EMAIL || 'admin@trifhop.com';
const adminPassword = process.env.E2E_ADMIN_PASSWORD || 'Trifhop#Admin2026';

test.describe('Portal admin Trifhop', () => {
  test('guest diarahkan ke halaman login', async ({ page }) => {
    await page.goto('/admin/dashboard', { waitUntil: 'domcontentloaded' });
    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByRole('heading', { name: 'Selamat datang kembali' })).toBeVisible();
  });

  test('admin dapat login, memuat aset lokal, membuka laporan, dan mengunduh PDF/CSV', async ({ page }) => {
    const externalRequests = [];
    const pageErrors = [];
    page.on('request', (request) => {
      const url = new URL(request.url());
      if (url.protocol.startsWith('http') && !['127.0.0.1', 'localhost'].includes(url.hostname)) {
        externalRequests.push(request.url());
      }
    });
    page.on('pageerror', (error) => pageErrors.push(error.message));

    await page.goto('/', { waitUntil: 'domcontentloaded' });
    await expect(page.getByRole('heading', { name: 'Selamat datang kembali' })).toBeVisible();

    await page.fill('#email', adminEmail);
    await page.fill('#passwordInput', adminPassword);
    await Promise.all([
      page.waitForURL(/\/admin\/dashboard/),
      page.locator('button[type="submit"]').click(),
    ]);

    await expect(page.getByRole('heading', { name: 'Ringkasan dasbor' })).toBeVisible();
    await expect.poll(() => page.evaluate(() => Boolean(window.Chart && Chart.getChart('salesChart')))).toBe(true);

    const stylesheetHosts = await page.evaluate(() => [...document.querySelectorAll('link[rel="stylesheet"]')]
      .map((link) => new URL(link.href).hostname));
    expect(stylesheetHosts.every((host) => ['127.0.0.1', 'localhost'].includes(host))).toBe(true);
    const bodyFont = await page.evaluate(() => getComputedStyle(document.body).fontFamily);
    expect(bodyFont).toContain('Inter');

    await page.goto('/admin/reports', { waitUntil: 'domcontentloaded' });
    await expect(page.getByRole('heading', { name: 'Laporan & Analitik', level: 1 })).toBeVisible();
    await expect.poll(() => page.evaluate(() => Boolean(window.Chart && Chart.getChart('salesChart') && Chart.getChart('categoryChart')))).toBe(true);

    const pdfPromise = page.waitForEvent('download');
    await page.getByRole('link', { name: /Unduh PDF/ }).click();
    const pdf = await pdfPromise;
    expect(pdf.suggestedFilename()).toMatch(/^laporan-trifhop-.*\.pdf$/);
    const pdfPath = await pdf.path();
    const descriptor = fs.openSync(pdfPath, 'r');
    const signature = Buffer.alloc(5);
    fs.readSync(descriptor, signature, 0, 5, 0);
    fs.closeSync(descriptor);
    expect(signature.toString()).toBe('%PDF-');

    const csvPromise = page.waitForEvent('download');
    await page.getByRole('link', { name: /Unduh CSV/ }).click();
    const csv = await csvPromise;
    expect(csv.suggestedFilename()).toMatch(/^laporan-trifhop-.*\.csv$/);
    const csvText = fs.readFileSync(await csv.path(), 'utf8');
    expect(csvText).toContain('Laporan Trifhop');
    expect(csvText).toContain('Ringkasan');
    expect(csvText).toContain('Penjualan Bulanan');

    expect(externalRequests).toEqual([]);
    expect(pageErrors).toEqual([]);
  });
});
