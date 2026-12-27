import { chromium } from 'playwright-core';
import fs from 'node:fs';
import path from 'node:path';
import assert from 'node:assert/strict';

const BASE_URL = 'http://localhost:4200';
const API_URL = 'http://localhost:8080/api';
const SHOT_DIR = path.resolve('../docs/screenshots');
const CHROME_PATH = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';

fs.mkdirSync(SHOT_DIR, { recursive: true });

async function loginApi(username, password) {
  const r = await fetch(`${API_URL}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password })
  });
  assert.equal(r.status, 200, `Login failed for ${username}`);
  return (await r.json()).token;
}

// Prepare one A.R. ENGINEERING buyer (Mala Industries) and invoice via API so UI tests are crisp & clean
const arToken = await loginApi('ar_admin', 'ArAdmin@123');
const arHeaders = { 'Content-Type': 'application/json', Authorization: `Bearer ${arToken}` };
let arCust = (await (await fetch(`${API_URL}/customers?search=Mala`, { headers: arHeaders })).json()).content?.[0];
if (!arCust) {
  const cRes = await fetch(`${API_URL}/customers`, {
    method: 'POST', headers: arHeaders,
    body: JSON.stringify({
      name: 'Mala Industries', email: 'mala@example.com', mobile: '9820112233',
      address: 'Navghar Road Vasai (East)', city: 'Vasai', state: 'Maharashtra',
      pincode: '401208', gstin: '27AACPC2846A1ZD', active: true
    })
  });
  assert.equal(cRes.status, 201);
  arCust = await cRes.json();
}
let arInv = (await (await fetch(`${API_URL}/invoices?size=5`, { headers: arHeaders })).json()).content?.[0];
if (!arInv) {
  const iRes = await fetch(`${API_URL}/invoices`, {
    method: 'POST', headers: arHeaders,
    body: JSON.stringify({
      customerId: arCust.id, invoiceDate: '2026-11-15', dueDate: '2026-12-15',
      saveAsDraft: false, challanNo: '10,11,13,14,15',
      items: [
        { productName: '20x165 MM MS shafting M12', hsnSacCode: '9988', quantity: 643, unitPrice: 7.00, discountPercent: 0, gstRate: 18 },
        { productName: '10.7x108 MM MS Rubber', hsnSacCode: '9988', quantity: 9297, unitPrice: 1.00, discountPercent: 0, gstRate: 18 },
        { productName: '7x61 MM MS Rubber', hsnSacCode: '9988', quantity: 4147, unitPrice: 0.70, discountPercent: 0, gstRate: 18 },
        { productName: '22 x 27.2 mm ms bush', hsnSacCode: '9988', quantity: 5900, unitPrice: 1.80, discountPercent: 0, gstRate: 18 },
        { productName: '12x74.7 MM MS Shafting', hsnSacCode: '9988', quantity: 2420, unitPrice: 5.50, discountPercent: 0, gstRate: 18 },
        { productName: '12x74.7 MM MS Shafting', hsnSacCode: '9988', quantity: 1010, unitPrice: 5.50, discountPercent: 0, gstRate: 18 },
        { productName: '12x74.7 MM MS Shafting Taping5/16 UNC 45 MM', hsnSacCode: '9988', quantity: 900, unitPrice: 2.00, discountPercent: 0, gstRate: 18 }
      ]
    })
  });
  assert.equal(iRes.status, 201);
  arInv = await iRes.json();
}
console.log(`PASS: A.R. ENGINEERING invoice ready: ${arInv.invoiceNumber} (total=${arInv.grandTotal})`);

const browser = await chromium.launch({ executablePath: CHROME_PATH, headless: true, args: ['--no-sandbox'] });
async function shot(page, file) {
  await page.waitForTimeout(700);
  await page.screenshot({ path: path.join(SHOT_DIR, file), fullPage: true });
  console.log(`  [screenshot] ${file}`);
}
async function uiLogin(page, user, pass) {
  console.log(`  -> uiLogin(${user})`);
  await page.goto(`${BASE_URL}/login`, { waitUntil: 'domcontentloaded', timeout: 60000 });
  const userInput = page.locator('input[formControlName="username"]');
  await userInput.waitFor({ state: 'visible', timeout: 45000 });
  await userInput.fill(user);
  await page.locator('input[formControlName="password"]').fill(pass);
  await page.getByRole('button', { name: 'Sign In' }).click();
  await page.waitForURL('**/dashboard', { timeout: 60000 });
  await page.waitForTimeout(1000);
}
async function uiLogout(page) {
  console.log('  -> uiLogout()');
  await page.locator('a.logout-link').click();
  await page.waitForURL('**/login', { timeout: 30000 });
}

try {
  const ctx = await browser.newContext({ viewport: { width: 1440, height: 900 } });
  const page = await ctx.newPage();
  page.setDefaultTimeout(45000);
  page.on('pageerror', err => console.error('  [pageerror]', err.message));
  page.on('console', msg => { if (msg.type() === 'error') console.error('  [console.error]', msg.text()); });
  page.on('response', res => {
    if (res.url().includes('/api/') && res.status() >= 400) {
      console.error(`  [http ${res.status()}] ${res.url()}`);
    }
  });

  // 1. SUPER_ADMIN
  await uiLogin(page, 'admin', 'Admin@123');
  console.log('  -> on', page.url());
  await page.waitForTimeout(3000);
  try {
    await page.getByText('Total Businesses', { exact: false }).waitFor({ timeout: 60000 });
  } catch (e) {
    console.error('  [debug body]', (await page.textContent('body'))?.slice(0, 500));
    await shot(page, 'mt-debug-failure.png');
    throw e;
  }
  await shot(page, 'mt-01-superadmin-dashboard.png');
  await page.goto(`${BASE_URL}/businesses`, { waitUntil: 'domcontentloaded', timeout: 60000 });
  await page.getByText('A.R. ENGINEERING').first().waitFor({ timeout: 30000 });
  await shot(page, 'mt-02-business-management.png');
  console.log('PASS: SUPER_ADMIN dashboard & Business Management');

  // 2. Apex BUSINESS_ADMIN
  await uiLogout(page);
  await uiLogin(page, 'apex_admin', 'ApexAdmin@123');
  await page.getByText('Total Sales').waitFor({ timeout: 30000 });
  assert.ok((await page.locator('.biz-chip').textContent()).includes('Apex'));
  await shot(page, 'mt-03-apex-dashboard.png');
  await page.goto(`${BASE_URL}/invoices`, { waitUntil: 'domcontentloaded', timeout: 60000 });
  await page.getByText('IMS-2026-0001').first().waitFor({ timeout: 30000 });
  assert.ok(!(await page.textContent('body')).includes(arInv.invoiceNumber), 'Apex MUST NOT see A.R. invoice!');
  await shot(page, 'mt-07-invoice-history-filters.png');
  console.log('PASS: Apex BUSINESS_ADMIN isolated view & Invoice History');

  // 3. A.R. ENGINEERING BUSINESS_ADMIN
  await uiLogout(page);
  await uiLogin(page, 'ar_admin', 'ArAdmin@123');
  await page.getByText('Total Sales').waitFor({ timeout: 30000 });
  assert.ok((await page.locator('.biz-chip').textContent()).includes('A.R. ENGINEERING'));
  await shot(page, 'mt-04-ar-engineering-dashboard.png');

  await page.goto(`${BASE_URL}/invoices/${arInv.id}`, { waitUntil: 'domcontentloaded', timeout: 60000 });
  await page.getByText('Mala Industries').first().waitFor({ timeout: 30000 });
  const detailText = await page.textContent('.doc-sheet');
  assert.ok(detailText.includes('A.R. ENGINEERING'), 'Detail HTML MUST show seller A.R. ENGINEERING!');
  assert.ok(!detailText.includes('Apex Digital Solutions'), 'Detail HTML MUST NOT show Apex!');
  await shot(page, 'mt-05-ar-engineering-invoice-detail.png');

  await page.getByRole('button', { name: /PDF Preview/i }).click();
  await page.locator('iframe.pdf-iframe').waitFor({ timeout: 30000 });
  await page.waitForTimeout(1800);
  await shot(page, 'mt-06-ar-engineering-pdf-preview.png');
  console.log('PASS: A.R. ENGINEERING seller snapshot HTML & classic PDF preview');

  // 4. BUSINESS_STAFF
  await uiLogout(page);
  await uiLogin(page, 'staff', 'Staff@123');
  await page.getByText('Invoices Created By You').waitFor({ timeout: 30000 });
  const nav = await page.locator('nav.sidebar-nav').textContent();
  assert.ok(!nav.includes('Business Management') && !nav.includes('User Management') && !nav.includes('Reports'));
  await shot(page, 'mt-08-staff-workspace.png');
  console.log('PASS: BUSINESS_STAFF dashboard & restricted sidebar');
} finally {
  await browser.close();
}
console.log('=== MULTI-TENANT PLAYWRIGHT E2E: ALL PASS ===');
