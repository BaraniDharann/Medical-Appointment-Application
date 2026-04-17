import { test, expect, request } from '@playwright/test';

const API = 'http://localhost:4000';
const ADMIN_EMAIL = process.env.ADMIN_EMAIL || 'admin@example.com';
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || '';

test.describe('Backend API health', () => {
  test('root', async () => {
    const ctx = await request.newContext();
    const r = await ctx.get(`${API}/`);
    expect(r.status()).toBe(200);
    expect(await r.text()).toContain('API WORKING');
  });

  test('admin login + protected endpoints', async () => {
    const ctx = await request.newContext();
    const login = await ctx.post(`${API}/api/admin/admin-login`, {
      data: { email: ADMIN_EMAIL, password: ADMIN_PASSWORD },
    });
    expect(login.status()).toBe(200);
    const lb = await login.json();
    expect(lb.success).toBe(true);
    const atoken = lb.token;

    for (const ep of ['/api/admin/all-doctors', '/api/admin/appoinments', '/api/admin/dashboard']) {
      const r = await ctx.get(`${API}${ep}`, { headers: { atoken } });
      expect(r.status(), ep).toBe(200);
      const b = await r.json();
      expect(b.success, ep).toBe(true);
    }
  });

  test('public doctor list returns _id and Image', async () => {
    const ctx = await request.newContext();
    const r = await ctx.get(`${API}/api/doctor/list`);
    expect(r.status()).toBe(200);
    const b = await r.json();
    expect(b.success).toBe(true);
    expect(b.doctors.length).toBeGreaterThan(0);
    const d = b.doctors[0];
    expect(d._id, '_id present').toBeTruthy();
    expect(d.Image, 'Image present').toBeTruthy();
    expect(d.slots_booked, 'slots_booked present').toBeDefined();
  });
});
