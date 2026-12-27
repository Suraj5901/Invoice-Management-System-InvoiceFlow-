-- =====================================================================
-- Multi-Tenant Upgrade Migration (V3) - MySQL 8.0
-- Preserves all existing records and adds strict business_id isolation
-- =====================================================================

CREATE TABLE IF NOT EXISTS businesses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    legal_name VARCHAR(200),
    gstin VARCHAR(15),
    address VARCHAR(300) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    pincode VARCHAR(15),
    email VARCHAR(120),
    phone VARCHAR(30),
    website VARCHAR(150),
    logo_data MEDIUMTEXT,
    bank_name VARCHAR(120),
    bank_branch VARCHAR(120),
    bank_account_no VARCHAR(50),
    bank_ifsc VARCHAR(20),
    terms_and_conditions TEXT,
    default_gst_rate DECIMAL(5,2) NOT NULL DEFAULT 18.00,
    default_payment_terms_days INT NOT NULL DEFAULT 15,
    default_invoice_template VARCHAR(40) NOT NULL DEFAULT 'PROFESSIONAL_BLUE',
    invoice_prefix VARCHAR(20) NOT NULL DEFAULT 'IMS',
    next_invoice_number INT NOT NULL DEFAULT 1,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    business_id BIGINT,
    actor_user_id BIGINT,
    actor_username VARCHAR(80),
    action VARCHAR(60) NOT NULL,
    entity_type VARCHAR(60),
    entity_id BIGINT,
    details VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_business (business_id),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO roles (name, description) VALUES
    ('ROLE_SUPER_ADMIN', 'Main platform administrator controlling businesses and system overview'),
    ('ROLE_BUSINESS_ADMIN', 'Administrator managing a single business tenant'),
    ('ROLE_BUSINESS_STAFF', 'Staff member operating within a single assigned business');

INSERT INTO businesses (
    id, name, legal_name, gstin, address, city, state, pincode, email, phone, website,
    bank_name, bank_branch, bank_account_no, bank_ifsc, terms_and_conditions,
    default_gst_rate, default_payment_terms_days, default_invoice_template,
    invoice_prefix, next_invoice_number, active
)
SELECT
    1, company_name, company_name, gstin, address, city, state, pincode, email, phone, website,
    bank_name, NULL, bank_account_no, bank_ifsc, terms_and_conditions,
    18.00, default_payment_terms_days, 'PROFESSIONAL_BLUE',
    invoice_prefix, next_invoice_number, TRUE
FROM business_settings WHERE id = 1
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT IGNORE INTO businesses (
    id, name, legal_name, gstin, address, city, state, pincode, email, phone, website,
    bank_name, bank_branch, bank_account_no, bank_ifsc, terms_and_conditions,
    default_gst_rate, default_payment_terms_days, default_invoice_template,
    invoice_prefix, next_invoice_number, active
) VALUES (
    2,
    'A.R. ENGINEERING',
    'WE UNDERTAKE ALL TYPE OF ENGINEERING WORKS',
    '27BRJPP0821M1ZH',
    'Gala No. A-9, Deewan & Shah Industrial Estate No. 2A, Navghar, Vasai (East)',
    'Vasai (East)',
    'Maharashtra',
    '401208',
    'arengineering7387@gmail.com',
    NULL, NULL,
    'Bassein Catholic Co-operative Bank Ltd.',
    'Vasai (W)',
    '502000000017990',
    'BACB0000006',
    '1. Interest @24% p.a. will be charged if payment is not made within 30 days.\n2. Product once sold will not be taken back or exchanged under any circumstances.\n3. Do not hand over any product to any person on our behalf without written permission.\n4. We reserve lien on the product supplied until full payment is received.\n5. Cheque accepted subject to realization.\n6. Subject to Mumbai Jurisdiction.',
    18.00, 30, 'AR_ENGINEERING_CLASSIC', 'ARE', 1, TRUE
);

ALTER TABLE users ADD COLUMN business_id BIGINT NULL;
ALTER TABLE customers ADD COLUMN business_id BIGINT NULL;
ALTER TABLE products ADD COLUMN business_id BIGINT NULL;
ALTER TABLE invoices
    ADD COLUMN business_id BIGINT NULL,
    ADD COLUMN invoice_template VARCHAR(40) NOT NULL DEFAULT 'PROFESSIONAL_BLUE',
    ADD COLUMN challan_no VARCHAR(120) NULL,
    ADD COLUMN seller_name VARCHAR(150) NULL,
    ADD COLUMN seller_legal_name VARCHAR(200) NULL,
    ADD COLUMN seller_gstin VARCHAR(15) NULL,
    ADD COLUMN seller_address VARCHAR(300) NULL,
    ADD COLUMN seller_city VARCHAR(100) NULL,
    ADD COLUMN seller_pincode VARCHAR(15) NULL,
    ADD COLUMN seller_email VARCHAR(120) NULL,
    ADD COLUMN seller_phone VARCHAR(30) NULL,
    ADD COLUMN seller_bank_name VARCHAR(120) NULL,
    ADD COLUMN seller_bank_branch VARCHAR(120) NULL,
    ADD COLUMN seller_bank_account_no VARCHAR(50) NULL,
    ADD COLUMN seller_bank_ifsc VARCHAR(20) NULL,
    ADD COLUMN seller_terms TEXT NULL;
ALTER TABLE payments ADD COLUMN business_id BIGINT NULL;

UPDATE customers SET business_id = 1 WHERE business_id IS NULL;
UPDATE products SET business_id = 1 WHERE business_id IS NULL;
UPDATE invoices SET business_id = 1 WHERE business_id IS NULL;
UPDATE payments SET business_id = 1 WHERE business_id IS NULL;

UPDATE invoices i
JOIN businesses b ON b.id = i.business_id
SET i.seller_name = b.name,
    i.seller_legal_name = b.legal_name,
    i.seller_gstin = b.gstin,
    i.seller_address = b.address,
    i.seller_city = b.city,
    i.seller_pincode = b.pincode,
    i.seller_email = b.email,
    i.seller_phone = b.phone,
    i.seller_bank_name = b.bank_name,
    i.seller_bank_branch = b.bank_branch,
    i.seller_bank_account_no = b.bank_account_no,
    i.seller_bank_ifsc = b.bank_ifsc,
    i.seller_terms = b.terms_and_conditions
WHERE i.seller_name IS NULL;

ALTER TABLE customers MODIFY COLUMN business_id BIGINT NOT NULL;
ALTER TABLE products MODIFY COLUMN business_id BIGINT NOT NULL;
ALTER TABLE invoices MODIFY COLUMN business_id BIGINT NOT NULL;
ALTER TABLE payments MODIFY COLUMN business_id BIGINT NOT NULL;

ALTER TABLE users ADD CONSTRAINT fk_users_business FOREIGN KEY (business_id) REFERENCES businesses (id) ON DELETE RESTRICT;
ALTER TABLE customers ADD CONSTRAINT fk_customers_business FOREIGN KEY (business_id) REFERENCES businesses (id) ON DELETE RESTRICT;
ALTER TABLE products ADD CONSTRAINT fk_products_business FOREIGN KEY (business_id) REFERENCES businesses (id) ON DELETE RESTRICT;
ALTER TABLE invoices ADD CONSTRAINT fk_invoices_business FOREIGN KEY (business_id) REFERENCES businesses (id) ON DELETE RESTRICT;
ALTER TABLE payments ADD CONSTRAINT fk_payments_business FOREIGN KEY (business_id) REFERENCES businesses (id) ON DELETE RESTRICT;

CREATE INDEX idx_customers_business ON customers (business_id);
CREATE INDEX idx_products_business ON products (business_id);
CREATE INDEX idx_invoices_business ON invoices (business_id);
CREATE INDEX idx_payments_business ON payments (business_id);

ALTER TABLE products DROP INDEX product_code;
ALTER TABLE products ADD CONSTRAINT uk_products_business_code UNIQUE (business_id, product_code);

ALTER TABLE invoices DROP INDEX invoice_number;
ALTER TABLE invoices ADD CONSTRAINT uk_invoices_business_number UNIQUE (business_id, invoice_number);
