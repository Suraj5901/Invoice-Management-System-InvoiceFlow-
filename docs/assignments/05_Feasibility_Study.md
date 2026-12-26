# Feasibility Study

**Project Title:** Invoice Management System (InvoiceFlow)  
**Student Name:** Suraj Pal  
**Programme:** MCA – Semester I (Mini Project 1A)  
**University:** University of Mumbai – CDOE  
**Project Guide:** Prof. Sufiya Ahmed  

---

## Introduction

A feasibility study evaluates whether a proposed software system is practical, viable, and worth building before and during development. For the **Invoice Management System (InvoiceFlow)**, feasibility was assessed across five standard dimensions: **Technical**, **Economic**, **Operational**, **Schedule**, and **Legal / Compliance**.

---

## 1. Technical Feasibility

Technical feasibility examines whether the required hardware, software, development tools, and technical skills are available to build and run the system reliably.

- **Technology Availability:** The system uses mature, widely supported open-source technologies—**Java 17 (LTS)**, **Spring Boot 3.4.5**, **Angular 19.2**, **Angular Material**, **MySQL 8.0**, **Flyway**, **OpenPDF 2.0.3**, and **Maven**.
- **Hardware Requirements:** Lightweight enough to run comfortably on any standard student or office PC (minimum 8 GB RAM, dual-core processor, ~2 GB free disk space for SDKs and dependencies).
- **Development Environment Verified:** Local inspection confirmed Amazon Corretto JDK `17.0.15`, Apache Maven `3.9.11`, Node.js `v22.14.0`, MySQL Server `8.0` service, and Google Chrome are already installed and functional.
- **Architectural Simplicity:** A modular monolithic architecture (single Spring Boot backend + Angular SPA + relational MySQL database) avoids unnecessary microservices complexity while preserving strong separation of concerns and scalability.
- **Reliability & Testability:** Automated testing is natively supported through JUnit 5, Spring Boot Test (`MockMvc`), Karma/Jasmine, and Playwright E2E automation.

**Verdict:** **Technically Feasible.**

---

## 2. Economic Feasibility

Economic feasibility evaluates the cost of development, deployment, and maintenance compared against the value delivered.

| Cost Category | Details | Estimated Cost |
| --- | --- | --- |
| **Software & Frameworks** | Java 17, Spring Boot, Angular, MySQL Community, Maven, OpenPDF, Flyway, VS Code | **₹0** (Open-source / Free) |
| **Hardware** | Uses existing developer / business computer | **₹0** (No new purchase required) |
| **Development Cost** | Academic Mini Project 1A developed in-house by student | **₹0** |
| **Testing & Documentation Tools** | JUnit 5, Mockito, Karma/Jasmine, Playwright Core, Swagger UI | **₹0** (Open-source) |
| **Optional Future Hosting** | Cloud VM / managed MySQL (only if deployed beyond localhost) | Low / pay-as-you-go |

**Benefits:** Saves hours of manual billing and report compilation every month, prevents costly GST errors and duplicate invoice numbers, reduces overdue losses through timely tracking, and eliminates recurring commercial billing-software license fees for small businesses.

**Verdict:** **Economically Feasible** (zero licensing cost and strong return on effort).

---

## 3. Operational Feasibility

Operational feasibility checks how well the proposed system fits into day-to-day workflows and whether users can adopt it easily.

- **Minimal Learning Curve:** Users interact through an intuitive, modern browser interface featuring a clear left navigation sidebar, clean tables, labeled forms, inline validation messages, search/filter bars, and confirmation dialogs.
- **Role-Aligned Experience:** Admin users see full management, analytics, and settings screens; Staff members see a focused workspace containing only the tasks they perform (Customers, read-only Products, Invoices, Payments), reducing confusion and accidental errors.
- **Workflow Fit:** Mirrors familiar Indian billing terminology (`GSTIN`, `HSN/SAC`, `CGST`, `SGST`, `IGST`, `Place of Supply`, `UPI`, `NEFT/RTGS`, `₹` Indian currency formatting), enabling immediate adoption with minimal training.
- **Support Documentation:** Accompanied by a step-by-step Installation Guide, Database Setup Guide, User Manual, and interactive Swagger API documentation.

**Verdict:** **Operationally Feasible.**

---

## 4. Schedule Feasibility

Schedule feasibility evaluates whether the project can be completed within the available MCA Semester 1 Mini Project 1A timeline.

| Phase | Key Activities | Status |
| --- | --- | --- |
| Phase 1 | Requirements, toolchain inspection & architecture design | Completed |
| Phase 2 | Normalized MySQL schema & Flyway migrations (`V1`, `V2`) | Completed |
| Phase 3 | Spring Boot backend (Auth, RBAC, CRUD, GST Engine, PDF, Payments, Reports) | Completed |
| Phase 4 | Angular 19 + Angular Material frontend (all 13 screens) | Completed |
| Phase 5 | Integration, automated testing (Unit, Integration, E2E) & debugging | Completed |
| Phase 6 | Documentation, diagrams, screenshots & final viva preparation | Completed |

Because the application adopts proven frameworks and a focused modular scope (prioritizing core GST invoicing, PDF generation, payments, and reporting without unnecessary microservices), the entire system fits comfortably within the semester project schedule.

**Verdict:** **Schedule Feasible.**

---

## 5. Legal and Compliance Feasibility

- **Software Licensing:** All dependencies use permissive or academic/commercial-friendly open-source licenses (Apache 2.0, MIT, LGPL/MPL for OpenPDF, GPL/Community for local MySQL).
- **GST Invoicing Alignment:** Supports statutory Indian tax invoice fields—supplier and recipient GSTIN, unique sequential invoice numbers, invoice date, HSN/SAC codes, taxable value, proper separation of CGST/SGST vs. IGST, and place of supply.
- **Data Protection Practices:** Uses BCrypt password hashing, JWT authentication, role-based backend authorization, parameterized JPA queries (SQL injection prevention), and environment-based configuration so production secrets are never hardcoded.

**Verdict:** **Legally Feasible.**

---

## Overall Feasibility Conclusion

| Feasibility Dimension | Result |
| --- | --- |
| Technical Feasibility | **Feasible** |
| Economic Feasibility | **Feasible** |
| Operational Feasibility | **Feasible** |
| Schedule Feasibility | **Feasible** |
| Legal / Compliance Feasibility | **Feasible** |

**Final Conclusion:** The proposed **Invoice Management System (InvoiceFlow)** is fully feasible across all technical, economic, operational, schedule, and legal dimensions and is ready for implementation, demonstration, and academic evaluation.
