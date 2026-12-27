package com.ims.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "businesses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Business {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "legal_name", length = 200)
    private String legalName;

    @Column(length = 15)
    private String gstin;

    @Column(nullable = false, length = 300)
    private String address;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String state;

    @Column(length = 15)
    private String pincode;

    @Column(length = 120)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(length = 150)
    private String website;

    @Column(name = "logo_data", columnDefinition = "TEXT")
    private String logoData;

    @Column(name = "bank_name", length = 120)
    private String bankName;

    @Column(name = "bank_branch", length = 120)
    private String bankBranch;

    @Column(name = "bank_account_no", length = 50)
    private String bankAccountNo;

    @Column(name = "bank_ifsc", length = 20)
    private String bankIfsc;

    @Column(name = "terms_and_conditions", columnDefinition = "TEXT")
    private String termsAndConditions;

    @Column(name = "default_gst_rate", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal defaultGstRate = new BigDecimal("18.00");

    @Column(name = "default_payment_terms_days", nullable = false)
    @Builder.Default
    private Integer defaultPaymentTermsDays = 15;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_invoice_template", nullable = false, length = 40)
    @Builder.Default
    private InvoiceTemplateType defaultInvoiceTemplate = InvoiceTemplateType.PROFESSIONAL_BLUE;

    @Column(name = "invoice_prefix", nullable = false, length = 20)
    @Builder.Default
    private String invoicePrefix = "IMS";

    @Column(name = "next_invoice_number", nullable = false)
    @Builder.Default
    private Integer nextInvoiceNumber = 1;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
