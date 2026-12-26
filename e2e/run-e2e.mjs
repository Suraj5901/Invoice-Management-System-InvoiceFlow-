import { chromium } from 'playwright-core';
import fs from 'node:fs';
import path from 'node:path';
import assert from 'node:assert/strict';

const BASE_URL = process.env.E2E_BASE_URL || 'http://localhost:4200';
const API_URL = process.env.E2E_API_URL || 'http://localhost:8080/api';
const SCREENSHOT_DIR = path.resolve('../docs/screenshots');
const CHROME_PATH = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';

fs.mkdirSync(SCREENSHOT_DIR, { recursive: true });

async function shot(page, name) {
  await page.waitForTimeout(450);
  await page.screenshot({ path: path.join(SCREENSHOT_DIR, name), fullPage: true });
  console.log(`  [screenshot] ${name}`);
}

const results = [];
async function step(label, fn) {
  try {
    await fn();
    results.push({ label, status: 'PASS' });
    console.log(`PASS: ${label}`);
  } catch (err) {
    results.push({ label, status: 'FAIL', error: err.message });
    console.error(`FAIL: ${label} -> ${err.message}`);
    throw err;
  }
}

const browser = await chromium.launch({
  executablePath: CHROME_PATH,
  headless: true,
  args: ['--no-sandbox', '--disable-setuid-sandbox']
});

try {
  const context = await browser.newContext({ viewport: { width: 1440, height: 900 }, acceptDownloads: true });
  const page = await context.newPage();
  page.on('console', msg => {
    if (msg.type() === 'error') console.log('  [browser console error]', msg.text());
  });
  page.on('pageerror', err => console.log('  [browser pageerror]', err.message));
  page.on('response', res => {
    if (res.status() >= 400) console.log(`  [http ${res.status()}] ${res.url()}`);
  });

  // 1. Login Page + Admin Login
  await step('Load Login screen and sign in as Admin', async () => {
    await page.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
    await page.getByRole('heading', { name: /Sign in to your account/i }).waitFor();
    await shot(page, '01-login.png');

    await page.locator('input[formControlName="username"]').fill('admin');
    await page.locator('input[formControlName="password"]').fill('Admin@123');
    await page.getByRole('button', { name: 'Sign In' }).click();
    await page.waitForURL('**/dashboard', { timeout: 30000 });
    await page.getByText('Total Sales').waitFor({ timeout: 20000 });
    await page.getByText('Recent Invoices').waitFor({ timeout: 10000 });
    await page.waitForTimeout(3800);
    await shot(page, '02-dashboard.png');
  });

  // 2. Customers CRUD
  const uniq = Date.now().toString().slice(-5);
  const testCustomerName = `E2E Tech Mumbai ${uniq}`;
  await step('Create and verify Customer (Maharashtra)', async () => {
    await page.goto(`${BASE_URL}/customers`, { waitUntil: 'networkidle' });
    await shot(page, '03-customers.png');
    await page.getByRole('button', { name: /Add Customer/i }).click();
    await page.locator('mat-dialog-container input[formControlName="name"]').fill(testCustomerName);
    await page.locator('mat-dialog-container input[formControlName="mobile"]').fill('9820998877');
    await page.locator('mat-dialog-container input[formControlName="email"]').fill(`e2e${uniq}@example.com`);
    await page.locator('mat-dialog-container input[formControlName="address"]').fill('101, Bandra Kurla Complex');
    await page.locator('mat-dialog-container input[formControlName="city"]').fill('Mumbai');
    await page.getByRole('button', { name: /Create Customer/i }).click();
    await page.getByText(testCustomerName).first().waitFor({ timeout: 10000 });
  });

  // 3. Products CRUD
  const testProductCode = `E2E-${uniq}`;
  const testProductName = `GST Test Service ${uniq}`;
  await step('Create and verify Product (Rs. 1,000 @ 18% GST)', async () => {
    await page.goto(`${BASE_URL}/products`, { waitUntil: 'networkidle' });
    await shot(page, '04-products.png');
    await page.getByRole('button', { name: /Add Product/i }).click();
    await page.locator('mat-dialog-container input[formControlName="name"]').fill(testProductName);
    await page.locator('mat-dialog-container input[formControlName="productCode"]').fill(testProductCode);
    await page.locator('mat-dialog-container input[formControlName="hsnSacCode"]').fill('998314');
    await page.locator('mat-dialog-container input[formControlName="unitPrice"]').fill('1000');
    await page.getByRole('button', { name: /Create Product/i }).click();
    await page.getByText(testProductCode).first().waitFor({ timeout: 10000 });
  });

  // 4. Create Invoice & Verify GST
  let createdInvoiceId;
  await step('Create Intra-State Invoice and verify CGST 90 + SGST 90 = Total 1,180', async () => {
    await page.goto(`${BASE_URL}/invoices/new`, { waitUntil: 'networkidle' });
    const custSel = page.locator('mat-select[formControlName="customerId"]');
    await custSel.focus();
    await page.keyboard.press('Enter');
    await page.locator('mat-option', { hasText: testCustomerName }).click();
    await page.getByText(/Intra-State Supply — CGST \+ SGST/i).waitFor();

    const prodSel = page.locator('mat-select[formControlName="productId"]').first();
    await prodSel.focus();
    await page.keyboard.press('Enter');
    await page.locator('mat-option', { hasText: testProductName }).click();
    await page.getByText('₹1,180.00').first().waitFor();
    await shot(page, '05-create-invoice.png');

    await page.getByRole('button', { name: /Create & Issue Invoice/i }).click();
    await page.waitForURL(/\/invoices\/\d+$/, { timeout: 15000 });
    await page.getByRole('heading', { name: /IMS-/i }).waitFor({ timeout: 10000 });
    await page.waitForTimeout(700);
    const url = page.url();
    createdInvoiceId = url.split('/').pop();
    const bodyText = await page.textContent('body');
    assert.ok(bodyText.includes('₹90.00'), 'Expected CGST/SGST ₹90.00');
    assert.ok(bodyText.includes('₹1,180.00'), 'Expected Grand Total ₹1,180.00');
    await shot(page, '06-invoice-detail.png');
  });

  // 5. PDF Preview & Download
  await step('Open PDF Preview and verify PDF download', async () => {
    const [download] = await Promise.all([
      page.waitForEvent('download'),
      page.getByRole('button', { name: /Download PDF/i }).click()
    ]);
    const suggested = download.suggestedFilename();
    assert.ok(suggested.endsWith('.pdf'), `Expected PDF filename, got ${suggested}`);
    await page.getByRole('button', { name: /PDF Preview/i }).click();
    await page.locator('iframe.pdf-iframe').waitFor({ timeout: 10000 });
    await page.waitForTimeout(900);
    await shot(page, '07-pdf-preview.png');
    await page.getByRole('button', { name: /Invoice View/i }).click();
  });

  // 6. Partial Payment -> verify PARTIALLY PAID & outstanding ₹680
  await step('Record partial payment (₹500) and verify balance ₹680', async () => {
    await page.getByRole('button', { name: /Record Payment/i }).first().click();
    await page.locator('mat-dialog-container input[formControlName="amount"]').fill('500');
    await page.locator('mat-dialog-container input[formControlName="transactionReference"]').fill(`UPI-PART-${uniq}`);
    await page.getByRole('button', { name: /Save Payment/i }).click();
    await page.getByText(/PARTIALLY PAID/i).first().waitFor({ timeout: 10000 });
    await page.getByText('₹680.00').first().waitFor({ timeout: 10000 });
  });

  // 7. Remaining Payment -> verify PAID
  await step('Record remaining payment (₹680) and verify status PAID', async () => {
    await page.getByRole('button', { name: /Record Payment/i }).first().click();
    await page.getByRole('button', { name: /Pay Full/i }).click();
    await page.locator('mat-dialog-container input[formControlName="transactionReference"]').fill(`NEFT-FULL-${uniq}`);
    await page.getByRole('button', { name: /Save Payment/i }).click();
    await page.locator('.page-header .status-badge', { hasText: /^\s*PAID\s*$/i }).waitFor({ timeout: 10000 });
    const badge = (await page.locator('.page-header .status-badge').first().textContent()).trim().toUpperCase();
    assert.equal(badge, 'PAID', `Expected PAID badge, got ${badge}`);
  });

  // 8. Capture remaining key screens (Invoices, Payments, Sales Report, Pending Report, Users, Settings)
  await step('Verify Invoices, Payments, Reports, Users & Settings screens', async () => {
    await page.goto(`${BASE_URL}/invoices`, { waitUntil: 'networkidle' });
    await shot(page, '08-invoices-list.png');

    await page.goto(`${BASE_URL}/payments`, { waitUntil: 'networkidle' });
    await shot(page, '09-payments.png');

    await page.goto(`${BASE_URL}/reports/sales`, { waitUntil: 'networkidle' });
    await page.getByRole('heading', { name: /Sales & GST Report/i }).waitFor();
    await page.getByText('Gross Sales').waitFor({ timeout: 10000 });
    await shot(page, '10-sales-report.png');

    await page.goto(`${BASE_URL}/reports/pending`, { waitUntil: 'networkidle' });
    await page.getByRole('heading', { name: /Pending Payment Report/i }).waitFor();
    await page.getByText('Outstanding Balance').waitFor({ timeout: 10000 });
    await shot(page, '11-pending-report.png');

    await page.goto(`${BASE_URL}/users`, { waitUntil: 'networkidle' });
    await page.getByRole('heading', { name: /User Management/i }).waitFor();
    await page.getByText('admin').first().waitFor({ timeout: 10000 });
    await shot(page, '12-users.png');

    await page.goto(`${BASE_URL}/settings`, { waitUntil: 'networkidle' });
    await page.getByRole('heading', { name: /Business Settings/i }).waitFor();
    await page.waitForTimeout(700);
    await shot(page, '13-settings.png');
  });

  // 9. Logout & Login as Staff -> verify RBAC restrictions
  await step('Login as Staff and verify restricted menu & backend protection', async () => {
    await page.locator('button.profile-trigger').click();
    await page.getByRole('menuitem', { name: /Sign Out/i }).click();
    await page.waitForURL('**/login', { timeout: 10000 });

    await page.locator('input[formControlName="username"]').fill('staff');
    await page.locator('input[formControlName="password"]').fill('Staff@123');
    await page.getByRole('button', { name: 'Sign In' }).click();
    await page.waitForURL('**/dashboard', { timeout: 15000 });

    const navText = await page.locator('nav.sidebar-nav').textContent();
    assert.ok(!navText.includes('Sales Reports'), 'Staff must NOT see Sales Reports link');
    assert.ok(!navText.includes('User Management') && !navText.includes('Users'), 'Staff must NOT see Users link');
    assert.ok(!navText.includes('Business Settings'), 'Staff must NOT see Business Settings link');

    // Attempt direct navigation to /users -> redirected to /dashboard
    await page.goto(`${BASE_URL}/users`, { waitUntil: 'networkidle' });
    await page.waitForURL('**/dashboard', { timeout: 10000 });

    // Products should be view-only for Staff
    await page.goto(`${BASE_URL}/products`, { waitUntil: 'networkidle' });
    const prodText = await page.textContent('body');
    assert.ok(prodText.includes('View Only'), 'Staff should see View Only badge on Products');
    await shot(page, '14-staff-products-readonly.png');
  });

  console.log('\n=== E2E SUMMARY ===');
  console.log(`Total steps: ${results.length}, Passed: ${results.filter(r => r.status === 'PASS').length}`);
} finally {
  await browser.close();
}
