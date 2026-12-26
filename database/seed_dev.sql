-- =====================================================================
-- Optional Standalone Development Seed Data for MySQL 8.0
-- Note: Running the Spring Boot app with profile "dev" also seeds
-- users, customers, products, invoices, and payments automatically
-- via DataInitializer when APP_SEED_DEMO_DATA=true.
-- =====================================================================

USE invoice_management;

INSERT IGNORE INTO roles (name, description) VALUES
    ('ROLE_ADMIN', 'Full administrative access to all modules, reports, users, and settings'),
    ('ROLE_STAFF', 'Operational access to customers, product catalog, invoicing, and payment recording');

INSERT IGNORE INTO business_settings (
    id, company_name, address, city, state, pincode, phone, email, website, gstin,
    invoice_prefix, next_invoice_number, default_payment_terms_days,
    bank_name, bank_account_no, bank_ifsc, terms_and_conditions
) VALUES (
    1,
    'Apex Digital Solutions Pvt. Ltd.',
    '402, Tech Park Plaza, Andheri East',
    'Mumbai',
    'Maharashtra',
    '400069',
    '+91-22-4000-5500',
    'billing@apexdigital.example',
    'https://apexdigital.example',
    '27AABCU9603R1ZM',
    'IMS',
    1,
    15,
    'State Bank of India',
    '0000123456789012',
    'SBIN0000300',
    '1. Goods/services once billed are subject to standard contract terms.\n2. Please pay on or before the due date to avoid late payment interest.\n3. Quote the invoice number as reference for bank/UPI transfers.'
);

INSERT IGNORE INTO customers (name, email, mobile, address, city, state, pincode, gstin, active) VALUES
    ('Sahyadri Infotech Pvt. Ltd.', 'accounts@sahyadri.example', '9820112233', '12, Nariman Point', 'Mumbai', 'Maharashtra', '400021', '27AADCS1234F1Z5', TRUE),
    ('Deccan Retail Ventures', 'billing@deccanretail.example', '9822334455', '45, FC Road, Shivajinagar', 'Pune', 'Maharashtra', '411004', '27BBCCD5678G1Z2', TRUE),
    ('Karnataka Cloud Systems', 'finance@kcloud.example', '9845001122', '88, MG Road, Indiranagar', 'Bengaluru', 'Karnataka', '560038', '29AAACK9012H1Z8', TRUE),
    ('Sabarmati Traders LLP', 'payables@sabarmati.example', '9825113344', '21, SG Highway', 'Ahmedabad', 'Gujarat', '380054', '24AABFS3456J1Z1', TRUE),
    ('Capital Horizon Consulting', 'ap@capitalhorizon.example', '9811223344', '701, Connaught Place', 'New Delhi', 'Delhi', '110001', '07AADCC7890K1Z4', TRUE);

INSERT IGNORE INTO products (name, product_code, hsn_sac_code, description, unit_price, gst_rate, unit, active) VALUES
    ('ERP Software License', 'PRD-ERP-001', '998314', 'Annual enterprise ERP cloud subscription per organization', 25000.00, 18.00, 'License', TRUE),
    ('Web Application Development', 'PRD-WEB-002', '998313', 'Custom responsive full-stack web application engineering', 15000.00, 18.00, 'Sprint', TRUE),
    ('Managed Cloud Hosting', 'PRD-CLD-003', '998315', 'Dedicated cloud infrastructure with automated backups', 4500.00, 18.00, 'Month', TRUE),
    ('IT Support & AMC', 'PRD-AMC-004', '998319', 'Preventive maintenance and helpdesk support package', 8000.00, 18.00, 'Quarter', TRUE),
    ('Thermal Receipt Printer', 'PRD-HW-005', '844332', 'High-speed USB/LAN POS thermal billing printer', 6200.00, 12.00, 'Nos', TRUE),
    ('Barcode Scanner Wireless', 'PRD-HW-006', '847160', '2D handheld wireless barcode scanner with cradle', 3200.00, 18.00, 'Nos', TRUE),
    ('Accounting Bookkeeping Guide', 'PRD-BK-007', '490199', 'Printed GST compliance & accounting reference handbook', 500.00, 0.00, 'Copy', TRUE),
    ('Office Stationery Bundle', 'PRD-ST-008', '482010', 'Eco-friendly A4 paper, registers, and billing folders', 1000.00, 5.00, 'Pack', TRUE),
    ('Workstation Graphics Card', 'PRD-HW-009', '847330', 'Professional CAD/rendering GPU module', 42000.00, 28.00, 'Nos', TRUE);
