# Testing Report

**Project:** Multi-Tenant Invoice Management System (MCA Semester 1 – Mini Project 1A)  
**Student:** Suraj Pal | **Guide:** Prof. Sufiya Ahmed  
**Last Full Re-Run:** 2026-12-27 (branch `upgrade/multi-tenant`)  

## 1. Summary of Executed Tests

| Test Suite | Framework / Runner | Executed | Passed | Failed | Status |
| --- | --- | :---: | :---: | :---: | :---: |
| GST Calculation Unit Tests | JUnit 5 (`GstCalculatorServiceTest`) | 17 | 17 | 0 | **PASS** |
| Seller-Based PDF Template & Snapshot Tests | JUnit 5 (`ArEngineeringPdfTemplateTest`) | 2 | 2 | 0 | **PASS** |
| Multi-Tenant API, IDOR, RBAC & Isolation Tests | Spring Boot Test + MockMvc (`FullStackIntegrationTest`, H2 MySQL mode) | 1 full suite | 1 | 0 | **PASS** |
| Angular Production Build | Angular CLI 19 (`npm run build`) | 1 build | 1 | 0 | **PASS** |
| Angular Frontend Unit Tests | Karma + Jasmine (`ChromeHeadless`) | 8 | 8 | 0 | **PASS** |
| Live Multi-Tenant Browser E2E (4 Roles) | Playwright Core (`e2e/verify-multitenant.mjs`) | 4 role flows | 4 | 0 | **PASS** |
| Live H2 Flyway V3 Migration & Hibernate Validate | Spring Boot (`h2` profile on live `ims_dev.mv.db`) | 1 migration | 1 | 0 | **PASS** |
| Live MySQL 8.0 Connection Check | MySQL 8.0 (`localhost:3306`) | — | — | — | **PENDING** (`DB_PASSWORD` required) |

*(Prior single-tenant regression runs from 2026-12-26: `run-e2e.mjs` 9/9 PASS and `verify-ar-engineering.mjs` 6/6 PASS.)*

## 2. Backend Verification (`mvn clean test`, JDK 17)

- **Total:** **20/20 PASS (`BUILD SUCCESS`, 75 source files compiled)**
- `GstCalculatorServiceTest` (17/17 PASS): Intra-state & inter-state slabs `0%`, `5%`, `12%`, `18%`, `28%`, discount-before-GST, odd-paisa rounding, state normalization, multi-item aggregation, and validation guards.
- `ArEngineeringPdfTemplateTest` (2/2 PASS): Verifies seller-based template registry routing (`AR_ENGINEERING_CLASSIC` vs `PROFESSIONAL_BLUE`), 1-page `Invoice_56.pdf` layout, dynamic `challanNo` & `IGST`/`CGST`/`SGST`, bank details, 6 terms, and **immutable seller snapshot** preservation.
- `FullStackIntegrationTest` (1/1 comprehensive PASS): `SUPER_ADMIN`, `BUSINESS_ADMIN`, `BUSINESS_STAFF` auth, inactive-business login & JWT rejection, cross-tenant IDOR protection (`404`/`403`), RBAC enforcement (`403`), per-business invoice numbering, GST calculation, partial/full payments, overpayment prevention (`400`), dashboard/report scoping, and template selection.

## 3. Live H2 Migration & Cross-Tenant API Check

- Flyway `V3__MultiTenantH2Migration` migrated the real `backend/data/ims_dev.mv.db` cleanly (backup saved at `backend/data_backup_pre_mt/ims_dev.mv.db.bak`) and passed Hibernate `ddl-auto: validate` (`businesses=2, users=5`).
- Confirmed via live REST API:
  - `admin` (`ROLE_SUPER_ADMIN`): `GET /api/dashboard` returns `scope: "SYSTEM"`, `2` active businesses, `8` total invoices, `₹3,31,418.72` total sales, `₹1,22,196.80` received, `₹2,09,221.92` pending.
  - `apex_admin` (`Apex Digital Solutions Pvt. Ltd.`): preserved all 7 pre-existing invoices (`IMS-2026-0001..0007`, including `IMS-2026-0007` billed to customer `A.R. ENGINEERING`) and 3 users (`apex_admin`, `staff`, `SurajUser`).
  - `ar_admin` (`A.R. ENGINEERING`): initially saw `0` Apex invoices / `0` Apex customers; direct `GET /api/invoices/1` returned `404` (IDOR blocked).

## 4. Frontend Verification

- **Bug Found & Fixed During E2E:**
  - `LayoutComponent.navItems()` returned a fresh array/object per change-detection cycle inside `*ngFor` without `trackBy`, alongside an inline `{ exact: ... }` literal, causing Chrome's main thread to freeze on `/dashboard`. Converted `navItems`, `roleLabel`, and `initials` to memoized `computed()` signals with `exactOptions` and `trackBy: trackByRoute`.
  - Converted method-returning `*matHeaderRowDef`/`*matRowDef` bindings (`recentCols()` in `DashboardComponent`, `displayedColumns()` in `PaymentsComponent` and `ProductsComponent`) to stable array fields.
- **`npm run build`:** **PASS** (`17.959s`, `0` errors; bundle budget warning only: `710.21 kB` vs `500.00 kB`).
- **`npx ng test --watch=false --browsers=ChromeHeadless`:** **8/8 PASS** (`0.429s`).

## 5. Multi-Tenant Playwright E2E (`e2e/verify-multitenant.mjs`, 28s)

- **`SUPER_ADMIN` (`admin`):** System dashboard (`Total Businesses: 2`, per-tenant summary table) & Business Management (`A.R. ENGINEERING`, `Apex Digital Solutions Pvt. Ltd.`). Screenshots: `mt-01-superadmin-dashboard.png`, `mt-02-business-management.png`.
- **`BUSINESS_ADMIN` (`apex_admin`):** Dashboard header badge `Apex Digital Solutions Pvt. Ltd.`, Invoice History shows `IMS-2026-0001..0007` and strictly excludes `ARE-2026-0001`. Screenshots: `mt-03-apex-dashboard.png`, `mt-07-invoice-history-filters.png`.
- **`BUSINESS_ADMIN` (`ar_admin`):** Dashboard header badge `A.R. ENGINEERING`; invoice `ARE-2026-0001` (buyer `Mala Industries`, `27AACPC2846A1ZD`, 7 items, `₹56,623.36`) renders **A.R. ENGINEERING** seller snapshot in HTML (no Apex header!) and 1-page B&W classic PDF preview. Screenshots: `mt-04-ar-engineering-dashboard.png`, `mt-05-ar-engineering-invoice-detail.png`, `mt-06-ar-engineering-pdf-preview.png`.
- **`BUSINESS_STAFF` (`staff`):** Staff Workspace (`Invoices Created By You`) with restricted 5-item sidebar (no Business Management, User Management, Reports, or Settings). Screenshot: `mt-08-staff-workspace.png`.

## 6. Pending Verification

- Live **MySQL 8.0** Flyway migration (`mysql/V1`, `V2`, `V3`) on `localhost:3306` remains pending your local MySQL `root` password (`DB_PASSWORD`). All tests above ran against real Spring Boot + Spring Security + Spring Data JPA on H2 (`MODE=MySQL`).
