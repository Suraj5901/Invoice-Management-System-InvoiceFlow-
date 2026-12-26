# REST API Documentation

Base URL: `http://localhost:8080/api`  
Interactive Swagger UI: `http://localhost:8080/swagger-ui.html`  
Authentication: `Authorization: Bearer <JWT_TOKEN>`

## Authentication (`/api/auth`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/login` | Public | Authenticate user and receive JWT token + user profile |
| `GET` | `/api/auth/me` | Authenticated | Fetch current authenticated user details |
| `POST` | `/api/auth/change-password` | Authenticated | Change password for current user |
| `POST` | `/api/auth/logout` | Authenticated | Acknowledge client-side logout |

## Customers (`/api/customers`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/customers?search=&state=&active=&page=0&size=10` | Admin, Staff | Paginated search & filter |
| `GET` | `/api/customers/active` | Admin, Staff | Dropdown list of active customers |
| `GET` | `/api/customers/{id}` | Admin, Staff | Customer details |
| `POST` | `/api/customers` | Admin, Staff | Create customer |
| `PUT` | `/api/customers/{id}` | Admin, Staff | Update customer |
| `DELETE` | `/api/customers/{id}` | **Admin** | Delete customer (blocked if invoices exist) |

## Products (`/api/products`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/products?search=&gstRate=&active=&page=0&size=10` | Admin, Staff | Paginated search & filter |
| `GET` | `/api/products/active` | Admin, Staff | Dropdown list of active products |
| `GET` | `/api/products/{id}` | Admin, Staff | Product details |
| `POST` | `/api/products` | **Admin** | Create product |
| `PUT` | `/api/products/{id}` | **Admin** | Update product |
| `PATCH` | `/api/products/{id}/status?active=` | **Admin** | Activate/deactivate product |
| `DELETE` | `/api/products/{id}` | **Admin** | Delete product |

## Invoices (`/api/invoices`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/invoices?search=&status=&customerId=&fromDate=&toDate=&page=0&size=10` | Admin, Staff | Paginated invoice list |
| `GET` | `/api/invoices/{id}` | Admin, Staff | Invoice details with items & payments |
| `POST` | `/api/invoices/preview-tax` | Admin, Staff | Exact backend `BigDecimal` GST preview |
| `POST` | `/api/invoices` | Admin, Staff | Create invoice (draft or issued) |
| `PUT` | `/api/invoices/{id}` | Admin, Staff | Edit unpaid/draft invoice |
| `POST` | `/api/invoices/{id}/finalize` | Admin, Staff | Issue a draft invoice |
| `POST` | `/api/invoices/{id}/cancel` | **Admin** | Cancel unpaid invoice |
| `DELETE` | `/api/invoices/{id}` | **Admin** | Delete draft invoice |
| `GET` | `/api/invoices/{id}/pdf?inline=false` | Admin, Staff | Download or inline-preview GST PDF |

## Payments (`/api/payments`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/payments?search=&invoiceId=&fromDate=&toDate=&page=0&size=10` | Admin, Staff | Paginated payment history |
| `GET` | `/api/payments/invoice/{invoiceId}` | Admin, Staff | Payments for a specific invoice |
| `POST` | `/api/payments` | Admin, Staff | Record partial/full payment |
| `DELETE` | `/api/payments/{id}` | **Admin** | Delete payment & recalculate invoice balance/status |

## Dashboard, Reports, Users & Settings

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public | Health check |
| `GET` | `/api/dashboard` | Admin, Staff | KPIs, 6-month sales, recent invoices |
| `GET` | `/api/reports/sales?groupBy=MONTHLY&fromDate=&toDate=` | **Admin** | Daily/Monthly/Yearly GST sales report |
| `GET` | `/api/reports/pending-payments` | **Admin** | Outstanding & overdue receivables report |
| `GET/POST/PUT/DELETE` | `/api/users/**` | **Admin** | User & role management CRUD |
| `GET` | `/api/settings` | Admin, Staff | Read seller/company profile |
| `PUT` | `/api/settings` | **Admin** | Update company info, GSTIN, state & prefix |
