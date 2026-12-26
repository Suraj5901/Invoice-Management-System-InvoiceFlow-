# Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    ROLES ||--o{ USER_ROLES : assigned_to
    USERS ||--o{ USER_ROLES : has
    USERS ||--o{ INVOICES : created_by
    USERS ||--o{ PAYMENTS : recorded_by
    CUSTOMERS ||--o{ INVOICES : billed_to
    INVOICES ||--|{ INVOICE_ITEMS : contains
    PRODUCTS ||--o{ INVOICE_ITEMS : referenced_by
    INVOICES ||--o{ PAYMENTS : settled_by

    ROLES {
        bigint id PK
        varchar name UK
        varchar description
    }
    USERS {
        bigint id PK
        varchar username UK
        varchar full_name
        varchar email UK
        varchar password_hash
        boolean active
        timestamp created_at
        timestamp updated_at
    }
    USER_ROLES {
        bigint user_id PK,FK
        bigint role_id PK,FK
    }
    BUSINESS_SETTINGS {
        bigint id PK
        varchar company_name
        varchar address
        varchar city
        varchar state
        varchar pincode
        varchar phone
        varchar email
        varchar gstin
        varchar invoice_prefix
        int next_invoice_number
        int default_payment_terms_days
        varchar bank_name
        varchar bank_account_no
        varchar bank_ifsc
        text terms_and_conditions
    }
    CUSTOMERS {
        bigint id PK
        varchar name
        varchar email
        varchar mobile
        varchar address
        varchar city
        varchar state
        varchar pincode
        varchar gstin
        boolean active
    }
    PRODUCTS {
        bigint id PK
        varchar name
        varchar product_code UK
        varchar hsn_sac_code
        varchar description
        decimal unit_price
        decimal gst_rate
        varchar unit
        boolean active
    }
    INVOICES {
        bigint id PK
        varchar invoice_number UK
        bigint customer_id FK
        varchar seller_state
        varchar place_of_supply
        varchar gst_type
        date invoice_date
        date due_date
        varchar status
        decimal subtotal
        decimal total_discount
        decimal taxable_amount
        decimal cgst_amount
        decimal sgst_amount
        decimal igst_amount
        decimal total_tax
        decimal grand_total
        decimal paid_amount
        decimal balance_amount
        bigint created_by FK
    }
    INVOICE_ITEMS {
        bigint id PK
        bigint invoice_id FK
        bigint product_id FK
        varchar product_name
        varchar product_code
        varchar hsn_sac_code
        decimal quantity
        decimal unit_price
        decimal discount_percent
        decimal discount_amount
        decimal taxable_amount
        decimal gst_rate
        decimal cgst_amount
        decimal sgst_amount
        decimal igst_amount
        decimal line_total
    }
    PAYMENTS {
        bigint id PK
        bigint invoice_id FK
        date payment_date
        decimal amount
        varchar payment_method
        varchar transaction_reference
        varchar notes
        bigint recorded_by FK
    }
```

Note: `business_settings` is a singleton configuration row (`id = 1`).
`invoice_items` intentionally snapshots `product_name`, `product_code`, `hsn_sac_code`, `unit_price`, and `gst_rate` so historical invoices remain legally accurate even if the catalog product changes later.
