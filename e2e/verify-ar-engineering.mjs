import { chromium } from 'playwright-core';
import fs from 'node:fs';
import path from 'node:path';
import assert from 'node:assert/strict';

const BASE_URL = process.env.E2E_BASE_URL || 'http://localhost:4200';
const API_URL = process.env.E2E_API_URL || 'http://localhost:8080/api';
const SCREENSHOT_DIR = path.resolve('../docs/screenshots');
const CHROME_PATH = 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';

fs.mkdirSync(SCREENSHOT_DIR, { recursive: true });

// Authenticate via real backend API
const loginRes = await fetch(`${API_URL}/auth/login`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username: 'admin', password: process.env.APP_ADMIN_PASSWORD || 'Admin@123' })
});
assert.equal(loginRes.status, 200, 'Admin login failed');
const { token } = await loginRes.json();
const authHeaders = { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` };

// Ensure A.R. ENGINEERING customer exists (by GSTIN 27BRJPP0821M1ZH)
const custListRes = await fetch(`${API_URL}/customers?search=27BRJPP0821M1ZH&size=10`, { headers: authHeaders });
const custList = await custListRes.json();
let arCustomer = (custList.content || []).find(c => (c.gstin || '').toUpperCase() === '27BRJPP0821M1ZH');
if (!arCustomer) {
  const createCustRes = await fetch(`${API_URL}/customers`, {
    method: 'POST',
    headers: authHeaders,
    body: JSON.stringify({
      name: 'A.R. ENGINEERING',
      email: 'arengineering7387@gmail.com',
      mobile: '9820007387',
      address: 'Gala No. A-9, Navghar, Vasai (East)',
      city: 'Vasai',
      state: 'Maharashtra',
      pincode: '401208',
      gstin: '27BRJPP0821M1ZH',
      active: true
    })
  });
  assert.equal(createCustRes.status, 201, 'Failed to create A.R. ENGINEERING customer');
  arCustomer = await createCustRes.json();
}
console.log(`PASS: A.R. ENGINEERING customer ready (id=${arCustomer.id}, gstin=${arCustomer.gstin})`);

// Create multi-item intra-state invoice for A.R. ENGINEERING with Challan No in notes
const today = new Date().toISOString().substring(0, 10);
const due = new Date(Date.now() + 30 * 86400000).toISOString().substring(0, 10);
const createInvRes = await fetch(`${API_URL}/invoices`, {
  method: 'POST',
  headers: authHeaders,
  body: JSON.stringify({
    customerId: arCustomer.id,
    invoiceDate: today,
    dueDate: due,
    saveAsDraft: false,
    notes: 'Challan No: 10,11,13,14,15',
    items: [
      { productName: '20x165 MM MS shafting M12', hsnSacCode: '9988', quantity: 10, unitPrice: 100.00, discountPercent: 0, gstRate: 18 },
      { productName: '10.7x108 MM MS Rubber', hsnSacCode: '9988', quantity: 5, unitPrice: 200.00, discountPercent: 0, gstRate: 18 }
    ]
  })
});
assert.equal(createInvRes.status, 201, 'Failed to create A.R. ENGINEERING invoice');
const arInvoice = await createInvRes.json();
assert.equal(arInvoice.gstType, 'INTRA_STATE');
assert.equal(arInvoice.taxableAmount, 2000);
assert.equal(arInvoice.cgstAmount, 180);
assert.equal(arInvoice.sgstAmount, 180);
assert.equal(arInvoice.grandTotal, 2360);
console.log(`PASS: Created invoice ${arInvoice.invoiceNumber} (Taxable=2000, CGST=180, SGST=180, GrandTotal=2360)`);

// Download live PDF for A.R. ENGINEERING
const arPdfRes = await fetch(`${API_URL}/invoices/${arInvoice.id}/pdf`, { headers: authHeaders });
assert.equal(arPdfRes.status, 200);
assert.ok(arPdfRes.headers.get('content-type')?.includes('application/pdf'));
const arPdfBytes = Buffer.from(await arPdfRes.arrayBuffer());
assert.equal(arPdfBytes.subarray(0, 5).toString('ascii'), '%PDF-');
fs.writeFileSync('live-ar-engineering.pdf', arPdfBytes);
console.log(`PASS: Downloaded live A.R. ENGINEERING PDF (${arPdfBytes.length} bytes)`);

// Verify standard customer PDF (invoice #1 - Sahyadri Infotech) remains untouched
const stdPdfRes = await fetch(`${API_URL}/invoices/1/pdf`, { headers: authHeaders });
assert.equal(stdPdfRes.status, 200);
const stdPdfBytes = Buffer.from(await stdPdfRes.arrayBuffer());
assert.equal(stdPdfBytes.subarray(0, 5).toString('ascii'), '%PDF-');
fs.writeFileSync('live-standard-customer.pdf', stdPdfBytes);
console.log(`PASS: Downloaded live standard customer PDF (${stdPdfBytes.length} bytes)`);

// Browser E2E: Preview & download A.R. ENGINEERING PDF via Angular UI
const browser = await chromium.launch({
  executablePath: CHROME_PATH,
  headless: true,
  args: ['--no-sandbox', '--disable-setuid-sandbox']
});
try {
  const context = await browser.newContext({ viewport: { width: 1440, height: 900 }, acceptDownloads: true });
  const page = await context.newPage();

  await page.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
  await page.locator('input[formControlName="username"]').fill('admin');
  await page.locator('input[formControlName="password"]').fill(process.env.APP_ADMIN_PASSWORD || 'Admin@123');
  await page.getByRole('button', { name: 'Sign In' }).click();
  await page.waitForURL('**/dashboard', { timeout: 25000 });

  await page.goto(`${BASE_URL}/invoices/${arInvoice.id}`, { waitUntil: 'networkidle' });
  await page.getByRole('heading', { name: new RegExp(arInvoice.invoiceNumber) }).waitFor({ timeout: 15000 });

  const [download] = await Promise.all([
    page.waitForEvent('download'),
    page.getByRole('button', { name: /Download PDF/i }).click()
  ]);
  assert.ok(download.suggestedFilename().endsWith('.pdf'));

  await page.getByRole('button', { name: /PDF Preview/i }).click();
  await page.locator('iframe.pdf-iframe').waitFor({ timeout: 15000 });
  await page.waitForTimeout(1200);
  await page.screenshot({ path: path.join(SCREENSHOT_DIR, '15-ar-engineering-pdf-preview.png'), fullPage: true });
  console.log('PASS: Browser PDF preview & download verified (15-ar-engineering-pdf-preview.png)');

  // Also check standard customer preview screenshot doesn't break
  await page.goto(`${BASE_URL}/invoices/1`, { waitUntil: 'networkidle' });
  await page.getByRole('button', { name: /PDF Preview/i }).click();
  await page.locator('iframe.pdf-iframe').waitFor({ timeout: 15000 });
  await page.waitForTimeout(1000);
  await page.screenshot({ path: path.join(SCREENSHOT_DIR, '16-standard-customer-pdf-preview.png'), fullPage: true });
  console.log('PASS: Standard customer PDF preview verified (16-standard-customer-pdf-preview.png)');
} finally {
  await browser.close();
}
console.log('=== LIVE A.R. ENGINEERING VERIFICATION COMPLETE ===');
