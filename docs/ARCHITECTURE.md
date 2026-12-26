# Application Architecture

## High-Level Layered Architecture

```mermaid
flowchart LR
    UI["Angular 19 SPA<br/>(Angular Material, Port 4200)"]
    SEC["Spring Security<br/>(JWT Filter + RBAC)"]
    CTRL["REST Controllers<br/>(/api/**)"]
    SVC["Service Layer<br/>(Business Logic + GST Engine + OpenPDF)"]
    REPO["Spring Data JPA<br/>Repositories"]
    DB[("MySQL 8.0 Database<br/>(Flyway Migrations)")]

    UI -->|HTTPS / JSON + Bearer JWT| SEC
    SEC --> CTRL
    CTRL --> SVC
    SVC --> REPO
    REPO --> DB
```

## Backend Package Structure (`backend/src/main/java/com/ims/`)

- `config/` — `SecurityConfig`, `OpenApiConfig`, `DataInitializer` (dev/h2 only), `OverdueStatusScheduler`
- `controller/` — Thin REST endpoints with Jakarta Bean Validation and `@PreAuthorize`
- `dto/` — Immutable Java 17 records for request/response contracts
- `entity/` — Normalized JPA entities and enums (`RoleName`, `GstType`, `InvoiceStatus`, `PaymentMethod`)
- `exception/` — Custom domain exceptions + `GlobalExceptionHandler`
- `mapper/` — Explicit `EntityMapper` converting entities to DTOs and paginated responses
- `repository/` — Spring Data JPA interfaces with JPQL search queries & pessimistic locks
- `security/` — `JwtService`, `JwtAuthenticationFilter`, `CustomUserDetailsService`, `SecurityUtils`
- `service/` — Transactional business services (`GstCalculatorService`, `InvoiceService`, `PdfInvoiceService`, `PaymentService`, `ReportService`, `CustomerService`, `ProductService`, `SettingsService`, `UserService`, `AuthService`)

## Frontend Structure (`frontend/src/app/`)

- `core/` — `models/`, `constants/`, `guards/` (`authGuard`, `adminGuard`), `interceptors/` (`authInterceptor`), `services/` (`AuthService`, `ApiService`, `NotificationService`)
- `shared/` — `components/` (`LayoutComponent`, `ConfirmDialogComponent`, `ChangePasswordDialogComponent`), `pipes/` (`InrPipe`)
- `features/` — Lazy-loaded standalone components: `auth/`, `dashboard/`, `customers/`, `products/`, `invoices/`, `payments/`, `reports/`, `users/`, `settings/`

## Role-Based Access Control Matrix

| Module / Action | `ROLE_ADMIN` | `ROLE_STAFF` |
| --- | :---: | :---: |
| Login / Logout / Change Own Password | Yes | Yes |
| Dashboard KPIs | Yes | Yes |
| Customers (View / Create / Edit) | Yes | Yes |
| Customers (Delete) | Yes | **403 Forbidden** |
| Products (View) | Yes | Yes |
| Products (Create / Edit / Toggle / Delete) | Yes | **403 Forbidden** |
| Invoices (View / Create / Edit / Issue / PDF) | Yes | Yes |
| Invoices (Cancel / Delete Draft) | Yes | **403 Forbidden** |
| Payments (View / Record) | Yes | Yes |
| Payments (Delete) | Yes | **403 Forbidden** |
| Sales & Pending Payment Reports | Yes | **403 Forbidden** |
| User Management (`/api/users/**`) | Yes | **403 Forbidden** |
| Business Settings (View) | Yes | Yes |
| Business Settings (Update) | Yes | **403 Forbidden** |

## Critical Design Decisions

1. **BigDecimal GST Engine** — All monetary math uses `BigDecimal` with `RoundingMode.HALF_UP` scale 2. For intra-state transactions, `cgst = totalTax / 2` (rounded HALF_UP) and `sgst = totalTax - cgst`, guaranteeing `CGST + SGST == totalTax` with zero 1-paisa drift.
2. **Atomic Sequential Invoice Numbers** — `SettingsService.generateNextInvoiceNumber()` acquires a `PESSIMISTIC_WRITE` row lock on `business_settings` inside a transaction, combined with a `UNIQUE` index on `invoices.invoice_number`.
3. **Concurrent Overpayment Prevention** — `PaymentService.recordPayment()` locks the target `invoices` row (`SELECT ... FOR UPDATE`) before validating `amount <= balanceAmount` and recalculating status.
