const { chromium } = require('@playwright/test');
const path = require('node:path');

(async () => {
  const browser = await chromium.launch({ channel: process.env.PLAYWRIGHT_CHANNEL || 'chrome', headless: true });
  const baseURL = process.env.E2E_BASE_URL || 'http://127.0.0.1:8000/';
  const context = await browser.newContext({ baseURL, viewport: { width: 1280, height: 800 }, deviceScaleFactor: 1 });
  const page = await context.newPage();
  await page.goto('/', { waitUntil: 'domcontentloaded' });
  await page.fill('#email', process.env.E2E_ADMIN_EMAIL || 'admin@trifhop.com');
  await page.fill('#passwordInput', process.env.E2E_ADMIN_PASSWORD || 'Trifhop#Admin2026');
  await Promise.all([
    page.waitForURL(/\/admin\/dashboard/),
    page.locator('button[type="submit"]').click(),
  ]);
  await page.goto('/admin/reports', { waitUntil: 'domcontentloaded' });
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(800);
  const target = path.resolve(__dirname, '../../DOKUMENTASI/screenshots/reports-light.png');
  await page.screenshot({ path: target });
  await browser.close();
  console.log('Screenshot:', target);
})().catch((error) => { console.error(error); process.exit(1); });
