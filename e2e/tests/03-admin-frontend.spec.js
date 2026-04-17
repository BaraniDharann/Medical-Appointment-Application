import { test, expect } from '@playwright/test';

const ADMIN_APP = 'http://localhost:5174';
const ADMIN_EMAIL = process.env.ADMIN_EMAIL || 'admin@example.com';
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || '';

async function loginAsAdmin(page) {
  await page.goto(ADMIN_APP, { waitUntil: 'networkidle' });
  // ensure Admin tab is selected
  const adminTab = page.locator('button:has-text("Admin"), p:has-text("Admin")').first();
  if (await adminTab.count()) await adminTab.click().catch(() => {});
  await page.locator('input[type="email"]').fill(ADMIN_EMAIL);
  await page.locator('input[type="password"]').fill(ADMIN_PASSWORD);
  await Promise.all([
    page.waitForResponse(r => r.url().includes('/api/admin/admin-login'), { timeout: 15000 }),
    page.locator('button[type="submit"], button:has-text("Login")').first().click(),
  ]);
  await page.waitForLoadState('networkidle');
}

test.describe('Admin frontend (port 5174)', () => {
  test('admin can login', async ({ page }) => {
    const errors = [];
    page.on('pageerror', (e) => errors.push(e.message));

    await loginAsAdmin(page);
    // After login the dashboard or sidebar should be visible (URL changes / nav appears)
    const url = page.url();
    expect(url).not.toMatch(/login$/i);

    expect(errors).toEqual([]);
  });

  test('Admin Dashboard shows counts', async ({ page }) => {
    await loginAsAdmin(page);
    // Navigate to dashboard (sidebar link)
    const dashboardLink = page.locator('a:has-text("Dashboard"), p:has-text("Dashboard")').first();
    if (await dashboardLink.count()) await dashboardLink.click();
    await page.waitForLoadState('networkidle');

    // Wait for dashboard data fetch
    await page.waitForResponse(r => r.url().includes('/api/admin/dashboard') && r.status() === 200, { timeout: 15000 }).catch(() => {});
    // Some text representing counts
    const pageText = await page.locator('body').innerText();
    expect(pageText).toMatch(/Doctors|Appointments|Patients/i);
  });

  test('Doctors List shows doctor images', async ({ page }) => {
    await loginAsAdmin(page);
    const link = page.locator('a:has-text("Doctors List"), a:has-text("All Doctors"), p:has-text("Doctors List")').first();
    if (await link.count()) await link.click();
    await page.waitForLoadState('networkidle');

    await page.waitForResponse(r => r.url().includes('/api/admin/all-doctors') && r.status() === 200, { timeout: 15000 }).catch(() => {});
    await page.waitForTimeout(1500);

    const imgs = await page.locator('img').evaluateAll(els => els.map(e => e.getAttribute('src')).filter(Boolean));
    const cloudinary = imgs.filter(s => s && s.includes('cloudinary'));
    expect(cloudinary.length, 'doctor card images load from Cloudinary').toBeGreaterThan(0);
  });

  test('All Appointments page renders without 4xx/5xx', async ({ page }) => {
    const failedResponses = [];
    page.on('response', r => {
      if (r.url().includes('/api/') && r.status() >= 400) failedResponses.push(`${r.status()} ${r.url()}`);
    });
    await loginAsAdmin(page);
    const link = page.locator('a:has-text("Appointments"), p:has-text("Appointments")').first();
    if (await link.count()) await link.click();
    await page.waitForLoadState('networkidle');
    await page.waitForResponse(r => r.url().includes('/api/admin/appoinments') && r.status() === 200, { timeout: 15000 }).catch(() => {});

    expect(failedResponses, 'no 4xx/5xx api responses').toEqual([]);
  });
});
