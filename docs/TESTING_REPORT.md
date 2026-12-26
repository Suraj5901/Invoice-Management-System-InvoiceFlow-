# Testing Report

**Project:** Invoice Management System (MCA Semester 1 – Mini Project 1A)  
**Student:** Suraj Pal | **Guide:** Prof. Sufiya Ahmed  
**Last Full Re-Run:** 2026-12-26  

## 1. Summary of Executed Tests

| Test Suite | Framework / Runner | Executed | Passed | Failed | Status |
| --- | --- | :---: | :---: | :---: | :---: |
| GST Calculation Unit Tests | JUnit 5 (`GstCalculatorServiceTest`) | 17 | 17 | 0 | **PASS** |
| A.R. ENGINEERING PDF & Routing Tests | JUnit 5 (`ArEngineeringPdfTemplateTest`) | 3 | 3 | 0 | **PASS** |
| Backend API & Security Integration Tests | Spring Boot Test + MockMvc (`FullStackIntegrationTest`, `test` profile / H2 MySQL mode) | 2 workflows | 2 | 0 | **PASS** |
| Angular Production Build | Angular CLI 19 (`npm run build`) | 1 build | 1 | 0 | **PASS** |
| Angular Frontend Unit Tests | Karma + Jasmine (`ChromeHeadless`) | 8 | 8 | 0 | **PASS** |
| Live A.R. ENGINEERING vs. Standard PDF E2E | Playwright Core (`verify-ar-engineering.mjs`) | 6 checks | 6 | 0 | **PASS** |
| Full Application E2E Regression Suite | Playwright Core (`run-e2e.mjs`) | 9 workflows | 9 | 0 | **PASS** |
| Live MySQL 8.0 Connection Check | MySQL 8.0 (`localhost:3306`) | — | — | — | **PENDING** (`DB_PASSWORD` required) |

## 2. Backend Verification (`mvn test`)

- **Total:** **22/22 PASS (`BUILD SUCCESS`)**
- `GstCalculatorServiceTest` (17/17 PASS): Intra-state & inter-state slabs `0%`, `5%`, `12%`, `18%`, `28%`, discount-before-GST, odd-paisa rounding consistency, case-insensitive state normalization, multi-item aggregation, and validation guards.
- `ArEngineeringPdfTemplateTest` (3/3 PASS):
  - Customer routing by exact database ID (`app.pdf.ar-engineering-customer-id`) and exact GSTIN (`27BRJPP0821M1ZH`).
  - Single-page intra-state A.R. ENGINEERING PDF containing all `Invoice_56.pdf` sections (`GST TAX INVOICE`, `(Rule 7 / Section 31 of GST)`, company address/email/GSTIN, dynamic invoice number/date/challan, `CGST (9.0%)` / `SGST (9.0%)`, Bassein Catholic Co-operative Bank Ltd. details, Terms & Conditions 1–6, `For A.R. ENGINEERING` signature footer).
  - Inter-state `IGST` calculation on A.R. ENGINEERING template + verification that standard customers continue receiving the untouched original template.
- `FullStackIntegrationTest` (2/2 PASS): Auth (`401`), CRUD, unique sequential invoice numbering, PDF download, partial/full payments, overpayment prevention (`400`), Dashboard/Reports, and Staff RBAC (`403`).

## 3. Frontend Verification

- **`npm run build`:** **PASS** (0 errors; bundle budget warning only: 707.36 kB vs 500.00 kB).
- **`npx ng test --watch=false --browsers=ChromeHeadless`:** **8/8 PASS** (`InrPipe`, `AuthService`, `LoginComponent`, `AppComponent`, `authGuard`, `adminGuard`).

## 4. Live Browser E2E Verification

- **`e2e/verify-ar-engineering.mjs` (6/6 PASS):**
  - Created real **A.R. ENGINEERING** customer (`id=6`, GSTIN `27BRJPP0821M1ZH`) and multi-item intra-state invoice `IMS-2026-0007` (Taxable `₹2,000.00`, CGST `₹180.00`, SGST `₹180.00`, Grand Total `₹2,360.00`, Notes `Challan No: 10,11,13,14,15`).
  - Verified live downloaded PDF (`70,380` bytes, 1 page, exact `Invoice_56.pdf` layout) and standard customer PDF (`3,677` bytes, original layout untouched).
  - Verified inline browser PDF preview & download for both templates (`15-ar-engineering-pdf-preview.png`, `16-standard-customer-pdf-preview.png`).
- **`e2e/run-e2e.mjs` (9/9 PASS):** Full regression covering Admin login, Dashboard, Customers CRUD, Products CRUD, Invoice creation & GST, PDF preview/download, Partial (`PARTIALLY PAID`) & Full (`PAID`) payments, Reports/Users/Settings, and Staff RBAC read-only view.

## 5. Pending Verification

- Live **MySQL 8.0** Flyway migration (`V1`, `V2`) verification on `localhost:3306` requires your local MySQL `root` password (`DB_PASSWORD`). All integration and E2E suites ran against real Spring Boot + Spring Security + Spring Data JPA using H2 in MySQL compatibility mode (`MODE=MySQL`).
