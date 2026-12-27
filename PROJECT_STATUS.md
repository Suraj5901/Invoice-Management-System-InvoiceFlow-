# PROJECT_STATUS.md

**Project:** Multi-Tenant Invoice Management System (MCA Semester 1 – Mini Project 1A)  
**Student:** Suraj Pal  
**University:** University of Mumbai – CDOE  
**Project Guide:** Prof. Sufiya Ahmed  
**Git Branch:** `upgrade/multi-tenant` (rollback tag: `pre-multitenant-checkpoint` / commit `4627cbb`)  
**Last Updated:** 2026-12-27  

## Environment Summary

| Tool | Version / Status | Notes |
| --- | --- | --- |
| Java (`JAVA_HOME`) | Amazon Corretto `17.0.15_6` | Used for Maven build & run |
| Java (`PATH`) | OpenJDK Temurin `25.0.1` | Scripts explicitly prepend `JAVA_HOME\bin` |
| Apache Maven | `3.9.11` | Spring Boot `3.4.5` |
| Node.js / npm | `v22.14.0` / `11.1.0` | Angular `19.2.x` + Angular Material `19.2.x` |
| H2 File Database | `backend/data/ims_dev.mv.db` (`MODE=MySQL`) | Live migrated to Flyway V3 (`ddl-auto: validate`) |
| Pre-Migration Backup | `backend/data_backup_pre_mt/ims_dev.mv.db.bak` | Untouched rollback copy |
| MySQL Server | `8.0` service `MySQL80` | `root@localhost` requires `DB_PASSWORD` for live check |
| Browser | Google Chrome | Used for Karma & Playwright E2E + 24 screenshots |

## Multi-Tenant Tenants & Dev Accounts

> Development bootstrap accounts are seeded idempotently via `DataInitializer` and configurable via env vars (`APP_ADMIN_PASSWORD`, `APP_APEX_ADMIN_PASSWORD`, `APP_AR_ADMIN_PASSWORD`, `APP_STAFF_PASSWORD`). **No public business registration exists.**

| Username | Role | Business | Default Dev Password |
| --- | --- | --- | --- |
| `admin` | `ROLE_SUPER_ADMIN` | Platform-wide (`business_id = NULL`) | `Admin@123` |
| `apex_admin` | `ROLE_BUSINESS_ADMIN` | Apex Digital Solutions Pvt. Ltd. (`id=1`, prefix `IMS`, template `PROFESSIONAL_BLUE`) | `ApexAdmin@123` |
| `ar_admin` | `ROLE_BUSINESS_ADMIN` | A.R. ENGINEERING (`id=2`, prefix `ARE`, template `AR_ENGINEERING_CLASSIC`) | `ArAdmin@123` |
| `staff` | `ROLE_BUSINESS_STAFF` | Apex Digital Solutions Pvt. Ltd. (`id=1`) | `Staff@123` |
| `SurajUser` | `ROLE_BUSINESS_STAFF` | Apex Digital Solutions Pvt. Ltd. (`id=1`, preserved) | *(existing user password preserved)* |

## Phase Checklist

- [x] Phase 1: Git checkpoint (`pre-multitenant-checkpoint`), H2 backup, architecture & migration analysis
- [x] Phase 2: `Business` & `AuditLog` entities, `business_id` FK & composite unique constraints, seller snapshot columns, Flyway migrations (`mysql/V3__multi_tenant_schema.sql` + idempotent `h2/V3__MultiTenantH2Migration.java`)
- [x] Phase 3: `ROLE_SUPER_ADMIN`, `ROLE_BUSINESS_ADMIN`, `ROLE_BUSINESS_STAFF`, JWT `businessId` claim, inactive-business login/token blocking, `SecurityUtils` anti-IDOR helpers
- [x] Phase 4: Strict backend tenant isolation across all repositories, services, and controllers + live H2 data migration verified (`businesses=2, users=5`, all 7 original Apex invoices `IMS-2026-0001..0007` preserved)
- [x] Phase 5: Business Management UI (`SUPER_ADMIN` only, logo upload, template selector, initial admin creation, activate/deactivate)
- [x] Phase 6: Tenant-scoped User Management + password reset + role-based sidebar & header business badge
- [x] Phase 7: Seller-based `InvoiceTemplateRegistry` (`PROFESSIONAL_BLUE`, `AR_ENGINEERING_CLASSIC`) + immutable seller snapshot rendered in both PDF and HTML invoice detail views
- [x] Phase 8: Invoice History (date presets, GSTIN search, payment/invoice status filters, server-side sorting, `SUPER_ADMIN` business filter) + 3 role-specific dashboards (`SYSTEM`, `BUSINESS`, `STAFF`)
- [x] Phase 9: Testing & verification — Backend `mvn clean test` `20/20 PASS`, Angular `npm run build` `PASS`, Karma `8/8 PASS`, Playwright `verify-multitenant.mjs` **ALL PASS** (plus caught & fixed `LayoutComponent.navItems()` + `mat-table` infinite change-detection bugs!)

## Remaining Item Requiring User Input

- Provide your local MySQL 8.0 password (or set `DB_PASSWORD` in your environment) to execute Flyway migrations (`mysql/V1`–`V3`) and verify live MySQL connectivity on `localhost:3306`.
