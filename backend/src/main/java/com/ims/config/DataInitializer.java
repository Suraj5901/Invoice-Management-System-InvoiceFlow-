package com.ims.config;

import com.ims.dto.InvoiceDtos;
import com.ims.dto.PaymentDtos;
import com.ims.entity.*;
import com.ims.repository.*;
import com.ims.service.GstCalculatorService;
import com.ims.service.SettingsService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Safe development-only data initializer.
 * Active ONLY under "dev" and "h2" Spring profiles.
 */
@Component
@Profile({"dev", "h2"})
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final BusinessSettingsRepository settingsRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final GstCalculatorService gstCalculatorService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.admin-username:admin}")
    private String adminUsername;

    @Value("${app.seed.admin-password:Admin@123}")
    private String adminPassword;

    @Value("${app.seed.staff-username:staff}")
    private String staffUsername;

    @Value("${app.seed.staff-password:Staff@123}")
    private String staffPassword;

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }

        Role adminRole = ensureRole(RoleName.ROLE_ADMIN, "Full administrative access");
        Role staffRole = ensureRole(RoleName.ROLE_STAFF, "Operational invoicing and payment access");

        ensureBusinessSettings();

        User admin = ensureUser(adminUsername, "Suraj Pal (Admin)", "admin@ims.local", adminPassword, Set.of(adminRole));
        ensureUser(staffUsername, "Riya Sharma (Staff)", "staff@ims.local", staffPassword, Set.of(staffRole));

        if (customerRepository.count() == 0 && productRepository.count() == 0 && invoiceRepository.count() == 0) {
            seedDemoBusinessData(admin);
            log.info("Development demo data initialized successfully.");
        }
    }

    private Role ensureRole(RoleName name, String description) {
        return roleRepository.findByName(name)
                .orElseGet(() -> roleRepository.save(Role.builder().name(name).description(description).build()));
    }

    private void ensureBusinessSettings() {
        if (settingsRepository.findById(SettingsService.DEFAULT_SETTINGS_ID).isEmpty()) {
            settingsRepository.save(BusinessSettings.builder()
                    .id(SettingsService.DEFAULT_SETTINGS_ID)
                    .companyName("Apex Digital Solutions Pvt. Ltd.")
                    .address("402, Tech Park Plaza, Andheri East")
                    .city("Mumbai")
                    .state("Maharashtra")
                    .pincode("400069")
                    .phone("+91-22-4000-5500")
                    .email("billing@apexdigital.example")
                    .website("https://apexdigital.example")
                    .gstin("27AABCU9603R1ZM")
                    .invoicePrefix("IMS")
                    .nextInvoiceNumber(1)
                    .defaultPaymentTermsDays(15)
                    .bankName("State Bank of India")
                    .bankAccountNo("0000123456789012")
                    .bankIfsc("SBIN0000300")
                    .termsAndConditions(
                            "1. Goods/services once billed are subject to standard contract terms.\n" +
                            "2. Please pay on or before the due date to avoid late payment interest.\n" +
                            "3. Quote the invoice number as reference for bank/UPI transfers."
                    )
                    .build());
        }
    }

    private User ensureUser(String username, String fullName, String email, String rawPassword, Set<Role> roles) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseGet(() -> userRepository.save(User.builder()
                        .username(username)
                        .fullName(fullName)
                        .email(email)
                        .passwordHash(passwordEncoder.encode(rawPassword))
                        .active(true)
                        .roles(roles)
                        .build()));
    }

    private void seedDemoBusinessData(User admin) {
        Customer c1 = customerRepository.save(Customer.builder()
                .name("Sahyadri Infotech Pvt. Ltd.").email("accounts@sahyadri.example").mobile("9820112233")
                .address("12, Nariman Point").city("Mumbai").state("Maharashtra").pincode("400021")
                .gstin("27AADCS1234F1Z5").active(true).build());
        Customer c2 = customerRepository.save(Customer.builder()
                .name("Deccan Retail Ventures").email("billing@deccanretail.example").mobile("9822334455")
                .address("45, FC Road, Shivajinagar").city("Pune").state("Maharashtra").pincode("411004")
                .gstin("27BBCCD5678G1Z2").active(true).build());
        Customer c3 = customerRepository.save(Customer.builder()
                .name("Karnataka Cloud Systems").email("finance@kcloud.example").mobile("9845001122")
                .address("88, MG Road, Indiranagar").city("Bengaluru").state("Karnataka").pincode("560038")
                .gstin("29AAACK9012H1Z8").active(true).build());
        Customer c4 = customerRepository.save(Customer.builder()
                .name("Sabarmati Traders LLP").email("payables@sabarmati.example").mobile("9825113344")
                .address("21, SG Highway").city("Ahmedabad").state("Gujarat").pincode("380054")
                .gstin("24AABFS3456J1Z1").active(true).build());
        Customer c5 = customerRepository.save(Customer.builder()
                .name("Capital Horizon Consulting").email("ap@capitalhorizon.example").mobile("9811223344")
                .address("701, Connaught Place").city("New Delhi").state("Delhi").pincode("110001")
                .gstin("07AADCC7890K1Z4").active(true).build());

        Product p1 = productRepository.save(Product.builder()
                .name("ERP Software License").productCode("PRD-ERP-001").hsnSacCode("998314")
                .description("Annual enterprise ERP cloud subscription per organization")
                .unitPrice(new BigDecimal("25000.00")).gstRate(new BigDecimal("18.00")).unit("License").active(true).build());
        Product p2 = productRepository.save(Product.builder()
                .name("Web Application Development").productCode("PRD-WEB-002").hsnSacCode("998313")
                .description("Custom responsive full-stack web application engineering")
                .unitPrice(new BigDecimal("15000.00")).gstRate(new BigDecimal("18.00")).unit("Sprint").active(true).build());
        Product p3 = productRepository.save(Product.builder()
                .name("Managed Cloud Hosting").productCode("PRD-CLD-003").hsnSacCode("998315")
                .description("Dedicated cloud infrastructure with automated backups")
                .unitPrice(new BigDecimal("4500.00")).gstRate(new BigDecimal("18.00")).unit("Month").active(true).build());
        Product p4 = productRepository.save(Product.builder()
                .name("Thermal Receipt Printer").productCode("PRD-HW-005").hsnSacCode("844332")
                .description("High-speed USB/LAN POS thermal billing printer")
                .unitPrice(new BigDecimal("6200.00")).gstRate(new BigDecimal("12.00")).unit("Nos").active(true).build());
        Product p5 = productRepository.save(Product.builder()
                .name("Office Stationery Bundle").productCode("PRD-ST-008").hsnSacCode("482010")
                .description("Eco-friendly A4 paper, registers, and billing folders")
                .unitPrice(new BigDecimal("1000.00")).gstRate(new BigDecimal("5.00")).unit("Pack").active(true).build());
        Product p6 = productRepository.save(Product.builder()
                .name("Accounting Bookkeeping Guide").productCode("PRD-BK-007").hsnSacCode("490199")
                .description("Printed GST compliance & accounting reference handbook")
                .unitPrice(new BigDecimal("500.00")).gstRate(new BigDecimal("0.00")).unit("Copy").active(true).build());
        Product p7 = productRepository.save(Product.builder()
                .name("Workstation Graphics Card").productCode("PRD-HW-009").hsnSacCode("847330")
                .description("Professional CAD/rendering GPU module")
                .unitPrice(new BigDecimal("42000.00")).gstRate(new BigDecimal("28.00")).unit("Nos").active(true).build());

        LocalDate today = LocalDate.now();
        BusinessSettings settings = settingsRepository.findById(SettingsService.DEFAULT_SETTINGS_ID).orElseThrow();
        String sellerState = settings.getState();

        // Seed 6 realistic invoices across the last 5 months showcasing INTRA/INTER GST & all statuses
        createSeedInvoice(settings, admin, c1, sellerState, today.minusMonths(4).withDayOfMonth(12),
                today.minusMonths(4).withDayOfMonth(27), InvoiceStatus.PAID,
                List.of(item(p1, "1", "0"), item(p3, "2", "0")), true, false,
                PaymentMethod.BANK_TRANSFER, "NEFT-20260812-001");

        createSeedInvoice(settings, admin, c3, sellerState, today.minusMonths(3).withDayOfMonth(8),
                today.minusMonths(3).withDayOfMonth(23), InvoiceStatus.PAID,
                List.of(item(p2, "2", "5"), item(p3, "3", "0")), true, false,
                PaymentMethod.UPI, "UPI-20260915-772");

        createSeedInvoice(settings, admin, c2, sellerState, today.minusMonths(2).withDayOfMonth(15),
                today.minusMonths(1).withDayOfMonth(1), InvoiceStatus.OVERDUE,
                List.of(item(p4, "3", "0"), item(p5, "4", "0")), false, true,
                PaymentMethod.CHEQUE, "CHQ-445512");

        createSeedInvoice(settings, admin, c4, sellerState, today.minusMonths(1).withDayOfMonth(10),
                today.plusDays(5), InvoiceStatus.PARTIALLY_PAID,
                List.of(item(p7, "1", "0"), item(p6, "5", "0")), false, true,
                PaymentMethod.BANK_TRANSFER, "RTGS-998821");

        createSeedInvoice(settings, admin, c5, sellerState, today.minusDays(5),
                today.plusDays(10), InvoiceStatus.UNPAID,
                List.of(item(p1, "1", "0"), item(p2, "1", "0")), false, false,
                null, null);

        createSeedInvoice(settings, admin, c1, sellerState, today,
                today.plusDays(15), InvoiceStatus.DRAFT,
                List.of(item(p3, "6", "10")), false, false,
                null, null);
    }

    private InvoiceDtos.InvoiceItemRequest item(Product p, String qty, String discount) {
        return new InvoiceDtos.InvoiceItemRequest(
                p.getId(), p.getName(), p.getProductCode(), p.getHsnSacCode(),
                new BigDecimal(qty), p.getUnitPrice(), new BigDecimal(discount), p.getGstRate()
        );
    }

    private void createSeedInvoice(
            BusinessSettings settings, User admin, Customer customer, String sellerState,
            LocalDate invoiceDate, LocalDate dueDate, InvoiceStatus status,
            List<InvoiceDtos.InvoiceItemRequest> items,
            boolean payFull, boolean payHalf,
            PaymentMethod method, String ref
    ) {
        int seq = settings.getNextInvoiceNumber();
        settings.setNextInvoiceNumber(seq + 1);
        settingsRepository.save(settings);
        String invNo = String.format("%s-%d-%04d", settings.getInvoicePrefix(), invoiceDate.getYear(), seq);

        GstCalculatorService.InvoiceCalculationResult calc =
                gstCalculatorService.calculateInvoice(sellerState, customer.getState(), items);

        Invoice invoice = Invoice.builder()
                .invoiceNumber(invNo)
                .customer(customer)
                .sellerState(calc.sellerState())
                .placeOfSupply(calc.placeOfSupply())
                .gstType(calc.gstType())
                .invoiceDate(invoiceDate)
                .dueDate(dueDate)
                .status(status)
                .subtotal(calc.subtotal())
                .totalDiscount(calc.totalDiscount())
                .taxableAmount(calc.taxableAmount())
                .cgstAmount(calc.cgstAmount())
                .sgstAmount(calc.sgstAmount())
                .igstAmount(calc.igstAmount())
                .totalTax(calc.totalTax())
                .grandTotal(calc.grandTotal())
                .paidAmount(BigDecimal.ZERO)
                .balanceAmount(calc.grandTotal())
                .notes("Thank you for your business!")
                .createdBy(admin)
                .build();

        for (int i = 0; i < items.size(); i++) {
            InvoiceDtos.InvoiceItemRequest ir = items.get(i);
            Product p = productRepository.findById(ir.productId()).orElse(null);
            InvoiceItem entity = InvoiceItem.builder()
                    .invoice(invoice)
                    .product(p)
                    .productName(ir.productName())
                    .productCode(ir.productCode())
                    .hsnSacCode(ir.hsnSacCode())
                    .quantity(ir.quantity())
                    .unitPrice(ir.unitPrice())
                    .build();
            gstCalculatorService.applyLineCalculation(entity, calc.lines().get(i));
            invoice.getItems().add(entity);
        }

        invoice = invoiceRepository.save(invoice);

        if (payFull || payHalf) {
            BigDecimal payAmt = payFull
                    ? invoice.getGrandTotal()
                    : invoice.getGrandTotal().multiply(new BigDecimal("0.40")).setScale(2, java.math.RoundingMode.HALF_UP);
            paymentRepository.save(Payment.builder()
                    .invoice(invoice)
                    .paymentDate(invoiceDate.plusDays(3))
                    .amount(payAmt)
                    .paymentMethod(method)
                    .transactionReference(ref)
                    .notes(payFull ? "Full settlement received" : "Advance / partial payment received")
                    .recordedBy(admin)
                    .build());
            invoice.setPaidAmount(payAmt);
            invoice.setBalanceAmount(invoice.getGrandTotal().subtract(payAmt));
            invoiceRepository.save(invoice);
        }
    }
}
