# 1.4 Limitations of the Current System

**Project Title:** Invoice Management System (InvoiceFlow)  
**Student Name:** Suraj Pal  
**Programme:** MCA – Semester I (Mini Project 1A)  
**University:** University of Mumbai – CDOE  
**Project Guide:** Prof. Sufiya Ahmed  

---

## Overview

While paper bill books and standalone spreadsheet templates can serve a business with only a handful of monthly transactions, they become unreliable, slow, and error-prone as transaction volume grows. The major limitations observed in the current system are detailed below.

## Key Limitations

### 1. High Risk of Human Error in Calculations
Manually computing discounts, taxable amounts, GST splits, and grand totals frequently results in arithmetic mistakes, broken spreadsheet formulas, or inconsistent rounding (for example, 1-paisa mismatches between `CGST + SGST` and total GST).

### 2. Incorrect GST Classification (CGST/SGST vs. IGST)
Determining whether a transaction is intra-state or inter-state depends on accurately comparing the seller's state against the customer's place of supply. In the manual system, staff can mistakenly apply IGST to an intra-state sale, apply CGST/SGST to an inter-state sale, or apply both simultaneously, leading to GST compliance issues and filing mismatches.

### 3. Duplicate or Missing Invoice Numbers
Because invoice numbers are assigned manually by referencing older files or paper stubs, two staff members working simultaneously can accidentally generate duplicate invoice numbers or leave unexplained gaps in the sequential series—violating statutory invoicing requirements.

### 4. Weak Payment Tracking and Overpayment Risks
Payments received in instalments are tracked separately from the invoice itself. Without automated balance computation, businesses face:
- Delayed detection of **overdue** invoices, impacting cash flow.
- Difficulty distinguishing **Unpaid**, **Partially Paid**, and **Paid** invoices at a glance.
- Risk of recording invalid payments, duplicate entries, or **overpayments** exceeding the remaining invoice balance.

### 5. No Centralized Database or Single Source of Truth
Customer records, product prices, invoices, and payment logs exist in disconnected files. Updating a customer's GSTIN or a product's unit price in one sheet does not automatically reflect elsewhere, causing data inconsistency and redundancy.

### 6. Lack of Role-Based Security and Access Control
Spreadsheets and shared folders offer little or no granular authorization. Staff members who only need to generate invoices or record payments can unintentionally alter product master pricing, delete historical invoices, change business tax settings, or view confidential revenue reports. There is also no encrypted authentication or user-level accountability (`created_by` / `recorded_by`).

### 7. Time-Consuming Document Generation and Poor Presentation
Repeatedly formatting Word or Excel templates to produce clean PDF invoices—complete with HSN/SAC codes, tax breakdowns, amount in words, bank details, and updated payment status—wastes staff time and often leads to inconsistent layouts.

### 8. Delayed and Labor-Intensive Reporting
Preparing daily, monthly, yearly, or custom date-range sales summaries with separate CGST, SGST, and IGST totals, as well as pending receivables reports, requires hours of manual consolidation. Owners lack real-time visibility into revenue and outstanding dues.

### 9. Difficult Search, Filtering, and Historical Retrieval
Finding a specific invoice by invoice number, customer name, status, or date range requires opening multiple folders or flipping through physical books.

### 10. Poor Data Durability and Backup Risk
Local files and paper records are vulnerable to accidental deletion, file corruption, hardware failure, or physical damage without automated relational integrity or structured backup mechanisms.

## Impact Summary Table

| Limitation | Business Impact |
| --- | --- |
| Manual GST & Rounding Errors | Financial loss, tax return mismatch, customer disputes |
| Duplicate Invoice Numbers | Non-compliance with GST invoicing rules, audit issues |
| Disconnected Payment Logs | Unnoticed overdue dues, delayed cash flow, overpayment risk |
| No Role-Based Access | Unauthorized edits/deletions, exposure of sensitive reports |
| Manual Report Compilation | Slow decision-making, high administrative overhead |
| No Centralized Storage | Redundant data entry, lost records, slow search |
