# PROJECT_STATUS.md

**Project:** Invoice Management System (MCA Semester 1 – Mini Project 1A)  
**Student:** Suraj Pal  
**University:** University of Mumbai – CDOE  
**Project Guide:** Prof. Sufiya Ahmed  
**Last Updated:** 2026-12-26  

## Environment Summary

| Tool | Version / Status | Notes |
| --- | --- | --- |
| Java (`JAVA_HOME`) | Amazon Corretto `17.0.15_6` | Used for Maven build & run |
| Java (`PATH`) | OpenJDK Temurin `25.0.1` | Scripts explicitly prepend `JAVA_HOME\bin` |
| Apache Maven | `3.9.11` | Spring Boot `3.4.5` |
| Node.js / npm | `v22.14.0` / `11.1.0` | Angular `19.2.x` + Angular Material `19.2.x` |
| MySQL Server | `8.0` service `MySQL80` Running on port `3306` | `root@localhost` requires password (pending user input for live MySQL check) |
| Browser | Google Chrome | Used for Karma & Playwright E2E + 14 screenshots |

## Phase Checklist

- [x] Phase 1: Workspace & toolchain inspection
- [x] Phase 2: Architecture, normalized MySQL schema & Flyway migrations (`V1`, `V2`, `database/*.sql`)
- [x] Phase 3: Spring Boot backend (61 source files, Auth/JWT/BCrypt, RBAC, Customers, Products, BigDecimal GST Engine, Invoices, OpenPDF, Payments, Dashboard, Reports, Users, Settings, Swagger)
- [x] Phase 4: Angular 19 + Angular Material frontend (all 13 screens, lazy-loaded standalone components, guards, interceptor)
- [x] Phase 5: Integration & live server startup (verified on ports 8080 & 4200 with H2 MySQL-mode demo profile)
- [x] Phase 6: Automated testing — Backend `22/22 PASS` (incl. `ArEngineeringPdfTemplateTest`), Angular build `PASS`, Angular unit `8/8 PASS`, Playwright E2E `9/9 PASS` + live A.R. ENGINEERING PDF check `6/6 PASS`
- [x] Phase 7: 16 application screenshots captured in `docs/screenshots/` & complete MCA documentation + 6 assignment documents in `docs/assignments/`
- [x] Enhancement: Customer-specific **A.R. ENGINEERING** PDF template matching `Invoice_56.pdf` (by DB ID or GSTIN `27BRJPP0821M1ZH`), all other customers unchanged

## Remaining Item Requiring User Input

- Provide your local MySQL 8.0 password (or set `DB_PASSWORD` in your environment) to execute Flyway migrations and verify live MySQL connectivity on `localhost:3306`.
