# Tools and Technologies to be Used

**Project Title:** Invoice Management System (InvoiceFlow)  
**Student Name:** Suraj Pal  
**Programme:** MCA – Semester I (Mini Project 1A)  
**University:** University of Mumbai – CDOE  
**Project Guide:** Prof. Sufiya Ahmed  

---

## Overview

The **Invoice Management System** uses a modern, open-source, industry-standard full-stack technology stack combining **Angular** on the frontend, **Java Spring Boot** on the backend, and **MySQL** as the relational database management system.

---

## 1. Frontend Technologies

| Tool / Technology | Version | Purpose in the Project |
| --- | --- | --- |
| **Angular** | `19.2` | Component-based Single Page Application (SPA) framework with standalone components, lazy-loaded routes, signals, and reactive forms |
| **TypeScript** | `5.7.2` | Strongly typed superset of JavaScript improving maintainability and catching errors at compile time |
| **Angular Material & CDK** | `19.2.19` | Enterprise-grade accessible UI components (tables, paginators, dialogs, snackbars, form fields, selects, sidenav, toolbars, tooltips) |
| **HTML5 & SCSS** | Modern Web Standards | Semantic markup, responsive CSS Grid/Flexbox layouts, custom design tokens, and print media styling |
| **RxJS** | `7.8` | Reactive HTTP communication, observable streams, and error handling |
| **Node.js & npm** | `22.14.0` / `11.1.0` | Frontend runtime, package management, and build tooling |

## 2. Backend Technologies

| Tool / Technology | Version | Purpose in the Project |
| --- | --- | --- |
| **Java (Amazon Corretto JDK)** | `17.0.15` (LTS) | Core backend programming language; uses `BigDecimal` for exact monetary GST calculations and Java records for DTOs |
| **Spring Boot** | `3.4.5` | Application framework simplifying configuration, embedded Tomcat server, REST APIs, and production readiness |
| **Spring Web (REST APIs)** | Managed by Boot `3.4.5` | Exposes clean JSON endpoints across all modules (`auth`, `customers`, `products`, `invoices`, `payments`, `dashboard`, `reports`, `users`, `settings`) |
| **Spring Security** | Managed by Boot `3.4.5` | Authentication, authorization, CORS configuration, and stateless filter-chain protection |
| **JJWT (`io.jsonwebtoken`)** | `0.12.6` | Creation and verification of signed JSON Web Tokens (JWT) for stateless session management |
| **BCrypt Password Encoder** | Spring Security (cost 12) | Secure one-way salted password hashing |
| **Spring Data JPA & Hibernate** | Managed by Boot `3.4.5` | Object-Relational Mapping (ORM), JPQL queries, pagination, transaction management, and pessimistic row locking |
| **Jakarta Bean Validation** | Managed by Boot `3.4.5` | Declarative server-side input validation (e.g., GSTIN pattern, email, required fields, numeric bounds) |
| **OpenPDF (`com.github.librepdf`)** | `2.0.3` | Programmatic generation of downloadable and previewable A4 GST Tax Invoice PDFs |
| **Springdoc OpenAPI (Swagger UI)** | `2.8.6` | Interactive REST API documentation available at `/swagger-ui.html` |
| **Lombok** | Managed by Boot `3.4.5` | Reduces boilerplate getters, setters, constructors, and builders |
| **Apache Maven** | `3.9.11` | Backend dependency management, compilation, test execution, and packaging |

## 3. Database & Migration Tools

| Tool / Technology | Version | Purpose in the Project |
| --- | --- | --- |
| **MySQL Server** | `8.0` | Primary relational database storing normalized tables (`users`, `roles`, `user_roles`, `customers`, `products`, `invoices`, `invoice_items`, `payments`, `business_settings`) with ACID transactions, foreign keys, and indexes |
| **MySQL Connector/J** | Managed by Boot `3.4.5` | Official JDBC driver connecting Spring Boot to MySQL 8.0 |
| **Flyway (`flyway-core`, `flyway-mysql`)** | Managed by Boot `3.4.5` | Version-controlled database schema and reference-data migrations (`V1__init_schema.sql`, `V2__seed_reference_data.sql`) |
| **H2 Database** | Managed by Boot `3.4.5` | Embedded in-memory/file database running in `MODE=MySQL` for fast isolated automated testing and optional local demo fallback |

## 4. Testing and Quality Assurance Tools

| Tool / Technology | Purpose in the Project |
| --- | --- |
| **JUnit 5** | Backend unit testing (including 17 parameterized GST calculation tests) |
| **Mockito** | Unit-level mocking support bundled with Spring Boot Test |
| **Spring Boot Test & MockMvc** | End-to-end backend API, security, RBAC, PDF, payment, and reporting integration tests |
| **Karma & Jasmine** | Angular frontend unit testing (`ChromeHeadless`) for components, pipes, services, and route guards |
| **Playwright Core** | Automated browser-based end-to-end (E2E) workflow verification and application screenshot generation |

## 5. Development, Version Control & Documentation Tools

| Tool | Purpose |
| --- | --- |
| **Visual Studio Code (VS Code)** | Primary IDE for frontend, backend, SQL, and documentation editing |
| **Git** (`2.50.1`) | Source code version control and change tracking |
| **Google Chrome** | Runtime browser, developer tools inspection, headless unit testing, and Playwright E2E execution |
| **MySQL Workbench / MySQL CLI** | Database administration, schema inspection, and query execution |
| **Markdown & Mermaid** | Structured technical documentation, architecture diagrams, and ER diagrams |

## 6. Minimum Hardware & Software Requirements

### Hardware Requirements (Development & Demo)
- **Processor:** Dual-core x64 CPU (Intel Core i3 / AMD Ryzen 3 or higher)
- **RAM:** Minimum 8 GB (16 GB recommended for running IDE + Backend + Frontend + MySQL together)
- **Storage:** At least 2 GB free disk space
- **Display:** 1366 × 768 or higher (tested at 1440 × 900)

### Software Requirements
- **Operating System:** Windows 10/11, Linux, or macOS
- **Runtime:** Java 17 LTS, Node.js 20/22 LTS, MySQL Server 8.0
- **Browser:** Modern Chromium-based browser (Google Chrome / Microsoft Edge) or Firefox
