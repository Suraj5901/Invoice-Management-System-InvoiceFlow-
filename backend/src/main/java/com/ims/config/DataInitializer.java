package com.ims.config;

import com.ims.entity.*;
import com.ims.repository.*;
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
import java.util.Set;

/**
 * Idempotent multi-tenant bootstrap initializer for dev & h2 profiles.
 * NEVER overwrites existing businesses, users, customers, products, or invoices.
 */
@Component
@Profile({"dev", "h2"})
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roleRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.super-admin-username:admin}")
    private String superAdminUsername;

    @Value("${app.seed.super-admin-password:Admin@123}")
    private String superAdminPassword;

    @Value("${app.seed.apex-admin-username:apex_admin}")
    private String apexAdminUsername;

    @Value("${app.seed.apex-admin-password:ApexAdmin@123}")
    private String apexAdminPassword;

    @Value("${app.seed.ar-admin-username:ar_admin}")
    private String arAdminUsername;

    @Value("${app.seed.ar-admin-password:ArAdmin@123}")
    private String arAdminPassword;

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

        Role superAdminRole = ensureRole(RoleName.ROLE_SUPER_ADMIN, "Platform administrator managing businesses");
        Role bizAdminRole = ensureRole(RoleName.ROLE_BUSINESS_ADMIN, "Administrator of one business");
        Role bizStaffRole = ensureRole(RoleName.ROLE_BUSINESS_STAFF, "Staff member of one business");

        Business apex = ensureBusiness(
                "27AABCU9603R1ZM",
                Business.builder()
                        .name("Apex Digital Solutions Pvt. Ltd.")
                        .legalName("Apex Digital Solutions Pvt. Ltd.")
                        .gstin("27AABCU9603R1ZM")
                        .address("402, Tech Park Plaza, Andheri East")
                        .city("Mumbai")
                        .state("Maharashtra")
                        .pincode("400069")
                        .email("billing@apexdigital.example")
                        .phone("+91-22-4000-5500")
                        .website("https://apexdigital.example")
                        .bankName("State Bank of India")
                        .bankAccountNo("0000123456789012")
                        .bankIfsc("SBIN0000300")
                        .termsAndConditions("1. Goods/services once billed are subject to standard contract terms.\n2. Please pay on or before the due date.")
                        .defaultGstRate(new BigDecimal("18.00"))
                        .defaultPaymentTermsDays(15)
                        .defaultInvoiceTemplate(InvoiceTemplateType.PROFESSIONAL_BLUE)
                        .invoicePrefix("IMS")
                        .nextInvoiceNumber(1)
                        .active(true)
                        .build()
        );

        Business arEng = ensureBusiness(
                "27BRJPP0821M1ZH",
                Business.builder()
                        .name("A.R. ENGINEERING")
                        .legalName("WE UNDERTAKE ALL TYPE OF ENGINEERING WORKS")
                        .gstin("27BRJPP0821M1ZH")
                        .address("Gala No. A-9, Deewan & Shah Industrial Estate No. 2A, Navghar, Vasai (East)")
                        .city("Vasai (East)")
                        .state("Maharashtra")
                        .pincode("401208")
                        .email("arengineering7387@gmail.com")
                        .bankName("Bassein Catholic Co-operative Bank Ltd.")
                        .bankBranch("Vasai (W)")
                        .bankAccountNo("502000000017990")
                        .bankIfsc("BACB0000006")
                        .termsAndConditions(
                                "1. Interest @24% p.a. will be charged if payment is not made within 30 days.\n" +
                                "2. Product once sold will not be taken back or exchanged under any circumstances.\n" +
                                "3. Do not hand over any product to any person on our behalf without written permission.\n" +
                                "4. We reserve lien on the product supplied until full payment is received.\n" +
                                "5. Cheque accepted subject to realization.\n" +
                                "6. Subject to Mumbai Jurisdiction."
                        )
                        .defaultGstRate(new BigDecimal("18.00"))
                        .defaultPaymentTermsDays(30)
                        .defaultInvoiceTemplate(InvoiceTemplateType.AR_ENGINEERING_CLASSIC)
                        .invoicePrefix("ARE")
                        .nextInvoiceNumber(1)
                        .active(true)
                        .build()
        );

        ensureUser(superAdminUsername, "Main Super Admin", "superadmin@ims.local", superAdminPassword, null, Set.of(superAdminRole));
        ensureUser(apexAdminUsername, "Apex Business Admin", "apex.admin@ims.local", apexAdminPassword, apex, Set.of(bizAdminRole));
        ensureUser(arAdminUsername, "A.R. Engineering Admin", "ar.admin@ims.local", arAdminPassword, arEng, Set.of(bizAdminRole));
        ensureUser(staffUsername, "Riya Sharma (Staff)", "staff@ims.local", staffPassword, apex, Set.of(bizStaffRole));

        log.info("Multi-tenant bootstrap verified (businesses={}, users={}).", businessRepository.count(), userRepository.count());
    }

    private Role ensureRole(RoleName name, String description) {
        return roleRepository.findByName(name)
                .orElseGet(() -> roleRepository.save(Role.builder().name(name).description(description).build()));
    }

    private Business ensureBusiness(String gstin, Business candidate) {
        return businessRepository.findByGstinIgnoreCase(gstin)
                .orElseGet(() -> businessRepository.save(candidate));
    }

    private void ensureUser(String username, String fullName, String email, String rawPassword, Business business, Set<Role> roles) {
        if (userRepository.findByUsernameIgnoreCase(username).isPresent()) {
            return;
        }
        String safeEmail = userRepository.existsByEmailIgnoreCase(email) ? username + "@ims.local" : email;
        userRepository.save(User.builder()
                .username(username)
                .fullName(fullName)
                .email(safeEmail)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .active(true)
                .business(business)
                .roles(roles)
                .build());
    }
}
