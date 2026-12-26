# Invoice Management System (InvoiceFlow)

**MCA Semester 1 – Mini Project 1A**  
**Student:** Suraj Pal  
**Programme:** Master of Computer Applications (MCA) – Semester 1  
**University:** University of Mumbai – CDOE  
**Project Guide:** Prof. Sufiya Ahmed  

A full-stack, GST-compliant **Invoice Management System** built with **Angular 19 + Angular Material**, **Spring Boot 3.4.5 (Java 17)**, **Spring Security (JWT + BCrypt)**, **Spring Data JPA / Hibernate**, **Flyway**, **OpenPDF**, and **MySQL 8.0**.

## Key Features

- **Authentication & Role-Based Access Control (RBAC)** — JWT authentication, BCrypt password encryption, Admin & Staff roles enforced on both Spring Security Filter Chain / `@PreAuthorize` and Angular route guards.
- **Customer Management** — Full CRUD, state selection, optional GSTIN validation, search, state/status filters, and pagination.
- **Product & Service Catalog** — HSN/SAC codes, unit pricing, configurable GST slabs (0%, 5%, 12%, 18%, 28%), active/inactive toggle (Admin write, Staff read-only).
- **Automated Indian GST Engine (`BigDecimal`)** — Automatically compares seller state (from Business Settings) and customer state to apply **Intra-State (CGST + SGST)** or **Inter-State (IGST)** — never both simultaneously. Rounding uses `RoundingMode.HALF_UP` (scale 2) with zero 1-paisa drift.
- **Sequential Unique Invoice Numbering** — Transactional pessimistic write lock on `business_settings` (`IMS-YYYY-0001`) plus database `UNIQUE` constraint.
- **Professional Tax Invoice PDFs** — Download, inline browser preview, and print support via OpenPDF with company GSTIN, Bill To, HSN/SAC, tax breakdown, Indian Rupee amount in words, bank details, and terms.
- **Payment Management** — Record partial or full payments (`CASH`, `UPI`, `BANK_TRANSFER`, `CHEQUE`, `CARD`, `OTHER`), overpayment prevention, automatic status updates (`UNPAID` → `PARTIALLY_PAID` → `PAID`, `OVERDUE`), and payment history.
- **Dashboard & Reports** — Real-time KPI cards, 6-month sales bar chart, recent invoices, Daily/Monthly/Yearly/Custom Range Sales & GST Report, and Pending/Overdue Payment Report.
- **User Management & Business Settings** — Admin-only CRUD for users/roles, company profile, GSTIN, seller state, invoice prefix, bank details, and terms.
- **Swagger / OpenAPI Documentation** — Available at `http://localhost:8080/swagger-ui.html`.

## Quick Start Commands

### 1. Database Setup (MySQL 8.0)

```sql
CREATE DATABASE invoice_management CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Copy `.env.example` to `.env` (or export environment variables):

```powershell
$env:DB_HOST="localhost"
$env:DB_PORT="3306"
$env:DB_NAME="invoice_management"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="<your-mysql-password>"
$env:SPRING_PROFILES_ACTIVE="dev"
```

Flyway automatically executes `V1__init_schema.sql` and `V2__seed_reference_data.sql` on startup. Standalone scripts are also available in [`database/schema.sql`](database/schema.sql) and [`database/seed_dev.sql`](database/seed_dev.sql).

### 2. Start Backend (Spring Boot, Java 17)

```powershell
cd backend
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
mvn spring-boot:run
```

> **Quick Demo Without MySQL Password:** You may run with the optional embedded H2 profile (MySQL compatibility mode) until MySQL credentials are configured:
> ```powershell
> $env:SPRING_PROFILES_ACTIVE="h2"
> mvn spring-boot:run
> ```

### 3. Start Frontend (Angular 19)

```powershell
cd frontend
npm install
npm start
```

Open **http://localhost:4200** in your browser.

### Development Seed Accounts (`dev` / `h2` profiles only)

| Role | Username | Default Password | Env Var Override |
| --- | --- | --- | --- |
| **Admin** | `admin` | `Admin@123` | `APP_ADMIN_USERNAME` / `APP_ADMIN_PASSWORD` |
| **Staff** | `staff` | `Staff@123` | `APP_STAFF_USERNAME` / `APP_STAFF_PASSWORD` |

> **Security Note:** Change these development passwords immediately via **Profile → Change Password** or environment variables before deploying anywhere outside localhost.

## Running Automated Tests

```powershell
# Backend (JUnit 5, Mockito, Spring Boot MockMvc)
cd backend
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
mvn test

# Frontend (Karma / Jasmine)
cd frontend
npm test -- --watch=false --browsers=ChromeHeadless

# Production Frontend Build
cd frontend
npm run build
```

## Documentation Index

- [Installation Guide](docs/INSTALLATION_GUIDE.md)
- [Database Setup Guide](docs/DATABASE_SETUP.md)
- [Application Architecture](docs/ARCHITECTURE.md)
- [ER Diagram](docs/ER_DIAGRAM.md)
- [API Documentation](docs/API_DOCUMENTATION.md)
- [User Manual](docs/USER_MANUAL.md)
- [Testing Report](docs/TESTING_REPORT.md)
- [Project Status](PROJECT_STATUS.md)
