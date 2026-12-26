-- =====================================================================
-- Seed Reference Data: Roles & Default Business Settings (V2)
-- Note: User accounts are seeded safely by DataInitializer in dev/h2
-- =====================================================================

INSERT INTO roles (name, description) VALUES
    ('ROLE_ADMIN', 'Full administrative access to all modules, reports, users, and settings'),
    ('ROLE_STAFF', 'Operational access to customers, product catalog, invoicing, and payment recording');

INSERT INTO business_settings (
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
