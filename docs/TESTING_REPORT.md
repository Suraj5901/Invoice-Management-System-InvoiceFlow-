# Testing Report

**Project:** Invoice Management System (MCA Semester 1 – Mini Project 1A)  
**Student:** Suraj Pal | **Guide:** Prof. Sufiya Ahmed  
**Execution Date:** 2026-12-25  

## 1. Summary of Executed Tests

| Test Suite | Framework / Runner | Tests Executed | Passed | Failed | Status |
| --- | --- | :---: | :---: | :---: | :---: |
| GST Calculation Unit Tests | JUnit 5 (`GstCalculatorServiceTest`) | 17 | 17 | 0 | **PASS** |
| Backend API & Security Integration Tests | Spring Boot Test + MockMvc (`FullStackIntegrationTest`, `test` profile / H2 MySQL mode) | 2 comprehensive E2E workflows (covering Auth, RBAC, CRUD, GST, PDF, Payments, Reports) | 2 | 0 | **PASS** |
| Angular Frontend Unit Tests | Karma + Jasmine (`ChromeHeadless`) | 8 | 8 | 0 | **PASS** |
| Browser End-to-End Tests | Playwright Core + Chrome against live Spring Boot + production Angular SPA | 9 workflows | 9 | 0 | **PASS** |
| Live MySQL 8.0 Connection Check | MySQL 8.0 (`localhost:3306`) | — | — | — | **PENDING** (MySQL `root@localhost` password required) |

## 2. Backend Test Details (`mvn test`)

- **Command:** `cd backend; $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"; mvn test`
- **GstCalculatorServiceTest (17/17 PASS):**
  - Intra-state ₹1,000 @ 18% GST → CGST ₹90.00, SGST ₹90.00, IGST ₹0.00, Total ₹1,180.00
  - Inter-state ₹1,000 @ 18% GST → IGST ₹180.00, CGST ₹0.00, SGST ₹0.00, Total ₹1,180.00
  - Parameterized rates 0%, 5%, 12%, 18%, 28% for both Intra-State and Inter-State
  - Odd-paisa rounding consistency (`CGST + SGST == totalTax`)
  - Discount deduction before GST calculation
  - Case-insensitive & whitespace-normalized state comparison
  - Multi-item invoice aggregation
  - Validation guards (zero quantity, negative price, >28% GST rate, blank seller state)
- **FullStackIntegrationTest (2/2 PASS):**
  - Unauthenticated access returns `401 Unauthorized`; invalid credentials return `401`
  - Public `/api/health` returns `200 OK`
  - Admin creates intra-state (Maharashtra) & inter-state (Karnataka) customers and ₹1,000 @ 18% product
  - Intra-state & inter-state invoice creation with unique sequential invoice numbers
  - PDF download returns `200 OK`, `application/pdf`, `%PDF-` header, >1,000 bytes
  - Partial payment (`₹500`) transitions invoice to `PARTIALLY_PAID` with `₹680.00` balance
  - Overpayment (`₹700 > ₹680`) rejected with `400 Bad Request`
  - Final payment (`₹680`) by **Staff** transitions invoice to `PAID` with `₹0.00` balance
  - Dashboard, Sales Report, and Pending Payment Report return real aggregated data
  - Staff RBAC restrictions return `403 Forbidden` on `POST /api/products`, `DELETE /api/customers/{id}`, `GET /api/users`, `GET /api/reports/sales`, `PUT /api/settings`, `POST /api/invoices/{id}/cancel`

## 3. Frontend Unit Test Details (`npx ng test --watch=false --browsers=ChromeHeadless`)

- **8/8 PASS** across `InrPipe`, `AuthService`, `LoginComponent`, `AppComponent`, `authGuard`, and `adminGuard`.

## 4. Playwright E2E Workflow (`cd e2e; node run-e2e.mjs`)

- **9/9 PASS** (and **14 screenshots** captured in `docs/screenshots/`):
  1. Load Login screen and sign in as Admin (`01-login.png`, `02-dashboard.png`)
  2. Create and verify Customer (Maharashtra) (`03-customers.png`)
  3. Create and verify Product (₹1,000 @ 18% GST) (`04-products.png`)
  4. Create Intra-State Invoice and verify CGST ₹90 + SGST ₹90 = Total ₹1,180 (`05-create-invoice.png`, `06-invoice-detail.png`)
  5. Open inline PDF Preview and verify `.pdf` download (`07-pdf-preview.png`)
  6. Record partial payment (`₹500`) and verify `PARTIALLY PAID` & balance `₹680.00`
  7. Record remaining payment (`₹680`) and verify `PAID` & balance `₹0.00`
  8. Verify Invoices, Payments, Sales Report, Pending Payment Report, Users, and Business Settings (`08`–`13`)
  9. Login as Staff, verify restricted sidebar & `/users` redirect & Products `VIEW ONLY (STAFF)` badge (`14-staff-products-readonly.png`)

## 5. Issues Discovered & Fixed During Testing

1. **Security Filter Chain Precedence (`PUT /api/settings`):** Empty `{}` payload from Staff returned `400` instead of `403` because `@Valid` ran before `@PreAuthorize`. Added URL+HTTP-method role rules directly in `SecurityConfig` so `403 Forbidden` is always returned first.
2. **TypeScript 5.7 Field Initialization Order:** Moved `this.form = this.fb.group(...)` initialization into component constructors to satisfy `useDefineForClassFields`.
3. **Visual Polish:** Widened `HSN/SAC` PDF column header to prevent single-character wrapping, widened `Disc (%)` line-item input column, and fixed top-bar profile dropdown chevron ordering.

## 6. Pending Verification

- Live **MySQL 8.0** startup verification (Flyway `V1` + `V2` against `localhost:3306`) is pending your local MySQL `root` password. Automated integration and E2E tests were executed against H2 running in MySQL compatibility mode (`MODE=MySQL`).
