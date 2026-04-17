import { test, expect } from '@playwright/test';

const USER_APP = 'http://localhost:5173';

test.describe('User frontend (port 5173)', () => {
  test('home page loads with no console errors', async ({ page }) => {
    const errors = [];
    page.on('pageerror', (e) => errors.push(e.message));
    page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });

    await page.goto(USER_APP, { waitUntil: 'networkidle' });
    await expect(page.locator('text=All Doctors').first()).toBeVisible();

    expect(errors.filter(e => !e.includes('favicon') && !e.includes('Razorpay'))).toEqual([]);
  });

  test('All Doctors page shows doctor cards with images', async ({ page }) => {
    await page.goto(`${USER_APP}/doctors`, { waitUntil: 'networkidle' });
    await page.waitForTimeout(1500); // give axios time
    const imgs = page.locator('img');
    const count = await imgs.count();
    expect(count, 'page has at least some <img>').toBeGreaterThan(2);

    // any doctor card image should have a src starting with http (cloudinary)
    const cardImages = await page.locator('.bg-blue-50').evaluateAll(els =>
      els.map(e => e.getAttribute('src')).filter(Boolean)
    );
    expect(cardImages.length, 'doctor card images present').toBeGreaterThan(0);
    expect(cardImages.some(s => s.startsWith('http')), 'a cloudinary image URL is bound').toBe(true);
  });

  test('login page works (login button visible)', async ({ page }) => {
    await page.goto(`${USER_APP}/login`, { waitUntil: 'networkidle' });
    await expect(page.locator('input[type="email"]')).toBeVisible();
    await expect(page.locator('input[type="password"]')).toBeVisible();
  });

  test('register flow works against the Java backend', async ({ page }) => {
    await page.goto(`${USER_APP}/login`, { waitUntil: 'networkidle' });
    // App default state is 'Sign Up' — form shows Name + Email + Password + Create Account button.

    const unique = Date.now();
    const email = `pw${unique}@example.com`;
    await page.locator('input[type="text"]').first().fill(`PWUser${unique}`);
    await page.locator('input[type="email"]').fill(email);
    await page.locator('input[type="password"]').fill('StrongPass1!');

    const [registerResp] = await Promise.all([
      page.waitForResponse(r => r.url().includes('/api/user/register'), { timeout: 20000 }),
      page.locator('button[type="submit"]:has-text("Create Account")').click(),
    ]);
    expect(registerResp.status()).toBe(200);
    const body = await registerResp.json();
    expect(body.success).toBe(true);
    expect(body.token).toBeTruthy();
  });
});
