# 1.3 Working of the Current System

**Project Title:** Invoice Management System (InvoiceFlow)  
**Student Name:** Suraj Pal  
**Programme:** MCA – Semester I (Mini Project 1A)  
**University:** University of Mumbai – Centre for Distance and Online Education (CDOE)  
**Project Guide:** Prof. Sufiya Ahmed  

---

## Introduction

In many small and medium-sized businesses (SMBs), service agencies, and retail traders, invoicing and billing operations are still handled manually using paper invoice books, standalone spreadsheet templates (such as Microsoft Excel or Google Sheets), and static word-processing documents. Before introducing an automated web-based Invoice Management System, it is essential to understand how the existing (current) system operates on a day-to-day basis.

## Step-by-Step Workflow of the Current System

```mermaid
flowchart TD
    A["Receive Customer Order / Service Request"] --> B["Manually Look Up Customer Details & GSTIN"]
    B --> C["Open Spreadsheet / Word Template or Paper Bill Book"]
    C --> D["Manually Enter Items, Quantity, Rate & Discounts"]
    D --> E["Manually Determine CGST/SGST vs IGST & Calculate Totals"]
    E --> F["Assign Invoice Number Manually & Export/Print Copy"]
    F --> G["Send Invoice via Email / WhatsApp / Hand Delivery"]
    G --> H["Track Partial / Full Payments in Separate Ledger or Sheet"]
    H --> I["Compile Monthly Sales & Pending Reports Manually"]
```

### 1. Customer Information Recording
Customer details such as business name, mobile number, email address, postal address, state, and GSTIN are stored in scattered notebooks, mobile contacts, email threads, or disconnected spreadsheet files. Whenever a repeat order arrives, staff members must search through older bills or files to copy these details.

### 2. Product and Pricing Lookup
Product descriptions, HSN/SAC codes, unit prices, and applicable GST slabs (0%, 5%, 12%, 18%, or 28%) are maintained either from memory or in an unlinked price list sheet. Price updates are frequently out of sync across different staff members' copies.

### 3. Invoice Drafting and Numbering
Staff duplicate a previous invoice file in Word or Excel, overwrite customer and line-item entries, and manually increment the invoice number by looking at the last saved file or bill-book stub.

### 4. Tax (GST) Calculation
The billing clerk manually checks whether the customer belongs to the same state as the seller (requiring **CGST + SGST**) or a different state (requiring **IGST**). Discounts, taxable values, tax percentages, rounding, and grand totals are entered or calculated with basic spreadsheet formulas that can accidentally be overwritten or broken.

### 5. Invoice Delivery and Archiving
Once prepared, the document is printed on paper or saved as a static PDF with manual filenames and emailed or sent via messaging apps. Copies are archived in local folders or physical box files, often without centralized backups.

### 6. Payment Tracking and Reconciliation
When a customer makes a partial or full payment via UPI, bank transfer (NEFT/RTGS), cash, or cheque, the payment is recorded separately in a bank statement, notebook, or second spreadsheet tab. The original invoice document is rarely updated in real time to reflect the paid amount, remaining balance, or updated status (`Unpaid`, `Partially Paid`, `Paid`, or `Overdue`).

### 7. Sales and Pending Payment Reporting
At the end of the day, month, or financial year, the business owner or accountant manually gathers individual invoice files and payment logs, totals taxable values and CGST/SGST/IGST amounts, and cross-checks which customers still have overdue balances.

## Summary of Current System Characteristics

| Aspect | Current Manual / Spreadsheet Practice |
| --- | --- |
| **Data Storage** | Paper bill books, local Word/Excel files, scattered folders |
| **Access Control** | Shared files or single desktop; no role-based permissions |
| **GST Determination** | Manual state check and manual formula editing |
| **Invoice Numbering** | Manually typed by checking the last issued file |
| **Payment Tracking** | Separate register/sheet; disconnected from invoice status |
| **Reporting** | Manually compiled periodically at high time cost |
| **Backup & Security** | Dependent on ad-hoc manual copying; no audit trail |
