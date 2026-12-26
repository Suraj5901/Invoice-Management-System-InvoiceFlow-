# 1.5 The Proposed System

**Project Title:** Invoice Management System (InvoiceFlow)  
**Student Name:** Suraj Pal  
**Programme:** MCA – Semester I (Mini Project 1A)  
**University:** University of Mumbai – CDOE  
**Project Guide:** Prof. Sufiya Ahmed  

---

## Overview

The proposed **Invoice Management System (InvoiceFlow)** is a full-stack, web-based, GST-compliant billing and invoicing application designed to replace manual bill books and disconnected spreadsheets. Built on a modern layered architecture—**Angular 19** on the frontend, **Spring Boot 3.4.5 (Java 17)** on the backend, and a normalized **MySQL 8.0** relational database—it centralizes customers, products, automated GST invoicing, PDF generation, payment tracking, and financial analytics inside a single secure platform.

## Proposed System Workflow

```mermaid
flowchart LR
    U["Authenticated User<br/>(Admin / Staff)"] --> LOGIN["JWT Login & Role Verification"]
    LOGIN --> MASTER["Centralized Customers & Products"]
    MASTER --> INV["Create Invoice<br/>(Auto Numbering + Live GST Preview)"]
    INV --> TAX["BigDecimal GST Engine<br/>(CGST+SGST or IGST)"]
    TAX --> PDF["Instant PDF Invoice<br/>(Preview / Download / Print)"]
    TAX --> PAY["Record Partial / Full Payment<br/>(Overpayment Prevented)"]
    PAY --> STATUS["Auto Status Update<br/>(PARTIALLY_PAID / PAID / OVERDUE)"]
    STATUS --> RPT["Real-Time Dashboard &<br/>GST Sales / Pending Reports"]
```

## Core Functional Modules of the Proposed System

### 1. Authentication and Role-Based Authorization (RBAC)
- Secure login/logout powered by **Spring Security**, stateless **JWT tokens**, and **BCrypt** password hashing.
- Two clearly enforced roles applied on **both the backend API** (Security Filter Chain + `@PreAuthorize`) and **frontend routes** (`authGuard` + `adminGuard`):
  - **Admin:** Full access across users, business settings, customers, products, invoices, payments, and financial reports.
  - **Staff:** Operational access to create/edit customers, view products (read-only), create/view/issue invoices, download PDFs, and record payments; blocked from deleting master data, cancelling invoices, editing settings, managing users, or accessing sales reports.

### 2. Customer Management
- Complete CRUD directory storing customer name, email, mobile, street address, city, state, pincode, optional 15-character **GSTIN** (regex validated), and active status.
- Server-side search, state filter, status filter, and pagination. Customers linked to existing invoices cannot be accidentally deleted.

### 3. Product and Service Catalog
- Stores product name, unique product code, HSN/SAC code, description, unit price, unit of measure, configurable GST slab (`0%`, `5%`, `12%`, `18%`, `28%`), and active/inactive toggle.
- Historical invoices store line-item snapshots so future catalog price updates never alter previously issued bills.

### 4. Invoice Management with Automated Indian GST Engine
- Automatically generates **unique sequential invoice numbers** (e.g., `IMS-2026-0001`) using a transactional **pessimistic write lock** on `business_settings` combined with a database `UNIQUE` constraint.
- Supports multiple line items, quantities, unit prices, percentage discounts, invoice/due dates, notes, and lifecycle statuses: **Draft**, **Unpaid**, **Partially Paid**, **Paid**, **Overdue**, and **Cancelled**.
- **Automated GST Calculation (`GstCalculatorService`):**
  - Uses Java `BigDecimal` (`RoundingMode.HALF_UP`, scale 2) for exact financial precision.
  - Compares seller state (configured in Business Settings) against customer state:
    - **Intra-State:** Applies **CGST = Rate / 2** and **SGST = Rate / 2** (`IGST = 0.00`).
    - **Inter-State:** Applies **IGST = Rate** (`CGST = 0.00`, `SGST = 0.00`).
  - Splits odd tax amounts safely (`sgst = totalTax - cgst`) to eliminate 1-paisa drift and guarantees IGST is never combined with CGST/SGST on the same taxable value.

### 5. Professional PDF Invoice Generation
- Generates clean, print-ready A4 GST tax invoices on demand using **OpenPDF**, supporting **inline browser preview**, **one-click download**, and **printing**.
- Includes company details and GSTIN, Bill To details and customer GSTIN, invoice metadata, place of supply, GST type, itemized HSN/SAC table, CGST/SGST or IGST breakdown, grand total, Indian Rupee amount in words, bank details, payment status, paid/balance summary, and terms & conditions.

### 6. Payment Management
- Records partial or full payments with payment date, amount, method (`BANK_TRANSFER`, `UPI`, `CASH`, `CHEQUE`, `CARD`, `OTHER`), transaction reference (UTR/cheque no.), and notes.
- Locks the invoice row transactionally to prevent concurrent overpayments, rejects payments against Draft/Cancelled/Paid invoices, maintains full payment history with user attribution, and automatically transitions invoice status (`UNPAID` → `PARTIALLY_PAID` → `PAID`, or `OVERDUE` past due date).

### 7. Dashboard and Financial Reports
- **Dashboard:** Real-time KPI cards (Total Sales, Payments Received, Pending Payments, Active Customers), 6-month sales bar chart, invoice status breakdown, collection efficiency indicator, and recent invoices.
- **Sales & GST Report (Admin):** Daily, Monthly, Yearly, and custom date-range aggregations displaying Taxable Value, CGST, SGST, IGST, Gross Total, and Amount Collected.
- **Pending Payment Report (Admin):** Lists every unpaid, partially paid, or overdue invoice with customer contact details, due date, days overdue, and outstanding balance.

### 8. User Management and Business Settings (Admin)
- **Users:** Create, edit, activate/disable, assign roles, and reset passwords for Admin and Staff accounts.
- **Business Settings:** Configure company name, registered address, seller state, GSTIN, invoice prefix, default payment terms, bank details, and PDF terms & conditions.

## Scope Summary

The proposed system covers the complete end-to-end invoicing lifecycle—from master data onboarding and tax-accurate billing to PDF delivery, instalment payment settlement, and management reporting—within a single modular, maintainable full-stack web application.
