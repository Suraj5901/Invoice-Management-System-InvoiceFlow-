# User Manual

## 1. Signing In
Open `http://localhost:4200`. Enter your **Username** and **Password** and click **Sign In**. On first login, use **Profile menu → Change Password** to replace the default development password.

## 2. Dashboard
Displays total billed sales, total payments received, pending payments, active customers, a 6-month sales bar chart, invoice status distribution, collection efficiency, and the 6 most recent invoices.

## 3. Business Settings (Admin Only)
Before creating invoices, confirm your **Company Name**, **GSTIN**, **Seller State** (e.g., `Maharashtra`), **Invoice Prefix**, and **Bank Details** under **Business Settings**. The **Seller State** automatically controls whether GST is calculated as **CGST + SGST** or **IGST**.

## 4. Customers
Navigate to **Customers** to add, edit, search, filter by state/status, or (Admin only) delete customers without invoices. Entering a customer's **State** and optional 15-character **GSTIN** enables automatic tax determination.

## 5. Products & Services
Admins can add, edit, activate/deactivate, or delete catalog items with **Product Code**, **HSN/SAC Code**, **Unit Price**, and **GST Rate (0–28%)**. Staff members have **read-only** catalog access.

## 6. Creating & Managing Invoices
1. Click **New Invoice**.
2. Select a **Customer** — a color-coded banner immediately indicates **Intra-State (CGST + SGST)** or **Inter-State (IGST)**.
3. Add one or more line items from the catalog (or custom items). Adjust **Quantity**, **Unit Price**, **Discount %**, and **GST %**.
4. Review the live **GST & Total Summary**.
5. Click **Save as Draft** or **Create & Issue Invoice**.
6. On **Invoice Details**, click **PDF Preview** to inspect the rendered PDF inline, **Download PDF** to save it, or **Print** for a hard copy.

## 7. Recording Payments
1. Open **Invoice Details → Record Payment** or **Payments → Record Payment**.
2. Use the quick **Pay Full** or **Pay 50%** buttons, or type any amount up to the remaining balance.
3. Choose the **Payment Method** (`UPI`, `BANK_TRANSFER`, `CASH`, `CHEQUE`, `CARD`, `OTHER`) and optional **Transaction Reference**.
4. Overpayments are rejected automatically. The invoice status updates immediately between **PARTIALLY PAID** and **PAID**.

## 8. Reports (Admin Only)
- **Sales Reports**: Group sales by **Daily**, **Monthly**, or **Yearly** periods with optional custom date range filters and CGST/SGST/IGST totals.
- **Pending Payments**: Lists every unpaid, partially paid, or overdue invoice with days overdue and outstanding balance.

## 9. User Management (Admin Only)
Create, edit, activate/disable, or delete Admin and Staff user accounts under **Users**.
