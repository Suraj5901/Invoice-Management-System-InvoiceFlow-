package com.ims;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ims.entity.Role;
import com.ims.entity.RoleName;
import com.ims.entity.User;
import com.ims.repository.RoleRepository;
import com.ims.repository.UserRepository;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FullStackIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String superAdminToken;

    @BeforeEach
    void setUp() throws Exception {
        Role superRole = ensureRole(RoleName.ROLE_SUPER_ADMIN);
        ensureRole(RoleName.ROLE_BUSINESS_ADMIN);
        ensureRole(RoleName.ROLE_BUSINESS_STAFF);

        if (userRepository.findByUsernameIgnoreCase("sa_test").isEmpty()) {
            userRepository.save(User.builder()
                    .username("sa_test").fullName("Super Admin").email("sa@ims.test")
                    .passwordHash(passwordEncoder.encode("Super@123")).active(true).roles(Set.of(superRole)).build());
        }
        superAdminToken = login("sa_test", "Super@123");
    }

    private Role ensureRole(RoleName name) {
        return roleRepository.findByName(name).orElseGet(() -> roleRepository.save(Role.builder().name(name).build()));
    }

    private String login(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    @DisplayName("Full multi-tenant isolation, IDOR protection, templates, payments, inactive business & RBAC")
    void multiTenantEndToEndSecurityAndWorkflow() throws Exception {
        String suffix = String.valueOf(System.nanoTime());

        // 1. SUPER_ADMIN creates Business 1: Apex Digital Solutions
        String apexReq = """
                {"name":"Apex Digital Test %s","legalName":"Apex Digital Solutions Pvt. Ltd.",
                 "gstin":"27AABCU9603R1ZM","address":"Andheri East","city":"Mumbai","state":"Maharashtra",
                 "pincode":"400069","email":"apex@test.local","phone":"9999000011",
                 "bankName":"State Bank of India","bankAccountNo":"1234567890","bankIfsc":"SBIN0000300",
                 "defaultGstRate":18.00,"defaultPaymentTermsDays":15,"defaultInvoiceTemplate":"PROFESSIONAL_BLUE",
                 "invoicePrefix":"APX","adminUsername":"apex_adm_%s","adminFullName":"Apex Admin",
                 "adminEmail":"apex_adm_%s@test.local","adminPassword":"Password@123"}
                """.formatted(suffix, suffix, suffix);
        long apexId = createAndGetId("/api/businesses", apexReq, superAdminToken);

        // 2. SUPER_ADMIN creates Business 2: A.R. ENGINEERING
        String arReq = """
                {"name":"A.R. ENGINEERING","legalName":"WE UNDERTAKE ALL TYPE OF ENGINEERING WORKS",
                 "gstin":"27BRJPP0821M1ZH","address":"Navghar Vasai East","city":"Vasai","state":"Maharashtra",
                 "pincode":"401208","email":"ar@test.local",
                 "bankName":"Bassein Catholic Co-operative Bank Ltd.","bankBranch":"Vasai (W)",
                 "bankAccountNo":"502000000017990","bankIfsc":"BACB0000006",
                 "defaultGstRate":18.00,"defaultPaymentTermsDays":30,"defaultInvoiceTemplate":"AR_ENGINEERING_CLASSIC",
                 "invoicePrefix":"ARE","adminUsername":"ar_adm_%s","adminFullName":"AR Admin",
                 "adminEmail":"ar_adm_%s@test.local","adminPassword":"Password@123"}
                """.formatted(suffix, suffix);
        long arId = createAndGetId("/api/businesses", arReq, superAdminToken);

        // 3. Log in as both business admins
        String apexToken = login("apex_adm_" + suffix, "Password@123");
        String arToken = login("ar_adm_" + suffix, "Password@123");

        // Verify non-SUPER_ADMIN cannot create businesses
        mockMvc.perform(post("/api/businesses")
                        .header("Authorization", "Bearer " + apexToken)
                        .contentType(MediaType.APPLICATION_JSON).content(arReq))
                .andExpect(status().isForbidden());

        // 4. Create same product code independently in BOTH businesses (per-tenant unique constraint!)
        String prodJson = """
                {"name":"Shafting Item","productCode":"PRD-SHARED-01","hsnSacCode":"9988",
                 "unitPrice":1000.00,"gstRate":18.00,"unit":"Nos","active":true}
                """;
        long apexProdId = createAndGetId("/api/products", prodJson, apexToken);
        long arProdId = createAndGetId("/api/products", prodJson, arToken);

        // 5. Create customers in each tenant
        long apexCustId = createAndGetId("/api/customers", """
                {"name":"Apex Client","mobile":"9820001111","address":"Bandra","city":"Mumbai","state":"Maharashtra","gstin":"27AADCS1234F1Z5"}
                """, apexToken);
        long arCustId = createAndGetId("/api/customers", """
                {"name":"Mala Industries","mobile":"9820002222","address":"Navghar Vasai","city":"Vasai","state":"Maharashtra","gstin":"27AACPC2846A1ZD"}
                """, arToken);

        LocalDate today = LocalDate.now();
        // 6. Create invoice in Apex (PROFESSIONAL_BLUE)
        long apexInvId = createAndGetId("/api/invoices", """
                {"customerId":%d,"invoiceDate":"%s","dueDate":"%s","saveAsDraft":false,
                 "items":[{"productId":%d,"productName":"Apex Consulting","hsnSacCode":"998314",
                           "quantity":1,"unitPrice":1000.00,"discountPercent":0,"gstRate":18.00}]}
                """.formatted(apexCustId, today, today.plusDays(15), apexProdId), apexToken);

        // 7. Create invoice in A.R. ENGINEERING (AR_ENGINEERING_CLASSIC, buyer Mala Industries)
        long arInvId = createAndGetId("/api/invoices", """
                {"customerId":%d,"invoiceDate":"%s","dueDate":"%s","saveAsDraft":false,
                 "challanNo":"10,11,13,14,15",
                 "items":[{"productId":%d,"productName":"20x165 MM MS shafting M12","hsnSacCode":"9988",
                           "quantity":2,"unitPrice":500.00,"discountPercent":0,"gstRate":18.00}]}
                """.formatted(arCustId, today, today.plusDays(30), arProdId), arToken);

        // 8. CROSS-TENANT IDOR PROTECTION TESTS
        mockMvc.perform(get("/api/invoices/{id}", arInvId).header("Authorization", "Bearer " + apexToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/invoices/{id}/pdf", arInvId).header("Authorization", "Bearer " + apexToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/customers/{id}", arCustId).header("Authorization", "Bearer " + apexToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/invoices/{id}", apexInvId).header("Authorization", "Bearer " + arToken))
                .andExpect(status().isNotFound());
        // Attempting to spoof businessId parameter -> 403 Forbidden
        mockMvc.perform(get("/api/customers?businessId=" + arId).header("Authorization", "Bearer " + apexToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/invoices").header("Authorization", "Bearer " + apexToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"businessId":%d,"customerId":%d,"invoiceDate":"%s","dueDate":"%s",
                                 "items":[{"productName":"Spoof","quantity":1,"unitPrice":100,"gstRate":18}]}
                                """.formatted(arId, apexCustId, today, today.plusDays(1))))
                .andExpect(status().isForbidden());

        // 9. Verify seller PDF templates
        byte[] arPdf = mockMvc.perform(get("/api/invoices/{id}/pdf", arInvId).header("Authorization", "Bearer " + arToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(arPdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        try (PdfReader reader = new PdfReader(arPdf)) {
            assertThat(reader.getNumberOfPages()).isEqualTo(1);
            String txt = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(txt).contains("A.R. ENGINEERING", "Mala Industries", "10,11,13,14,15", "Bassein Catholic Co-operative Bank Ltd.");
        }

        byte[] apexPdf = mockMvc.perform(get("/api/invoices/{id}/pdf", apexInvId).header("Authorization", "Bearer " + apexToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (PdfReader reader = new PdfReader(apexPdf)) {
            String txt = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(txt).contains("Apex Digital", "BILL TO", "State Bank of India");
            assertThat(txt).doesNotContain("Bassein Catholic Co-operative Bank");
        }

        // 10. Create BUSINESS_STAFF under A.R. ENGINEERING & verify restrictions
        String staffUser = "ar_staff_" + suffix;
        createAndGetId("/api/users", """
                {"username":"%s","fullName":"AR Staff","email":"%s@test.local","password":"Password@123",
                 "roles":["ROLE_BUSINESS_STAFF"],"active":true}
                """.formatted(staffUser, staffUser), arToken);
        String staffToken = login(staffUser, "Password@123");
        mockMvc.perform(get("/api/invoices/{id}", arInvId).header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/invoices/{id}", apexInvId).header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/reports/sales").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());

        // 11. Payments & overpayment prevention
        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"invoiceId":%d,"paymentDate":"%s","amount":500.00,"paymentMethod":"UPI"}
                                """.formatted(arInvId, today)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"invoiceId":%d,"paymentDate":"%s","amount":9999.00,"paymentMethod":"CASH"}
                                """.formatted(arInvId, today)))
                .andExpect(status().isBadRequest());

        // 12. Deactivate business -> login & existing JWT MUST both be rejected!
        mockMvc.perform(patch("/api/businesses/{id}/status?active=false", arId)
                        .header("Authorization", "Bearer " + superAdminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("username", "ar_adm_" + suffix, "password", "Password@123"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/invoices").header("Authorization", "Bearer " + arToken))
                .andExpect(status().isUnauthorized());

        // SUPER_ADMIN system dashboard works & sees both businesses
        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + superAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("SYSTEM"))
                .andExpect(jsonPath("$.totalBusinesses").isNumber());
    }

    private long createAndGetId(String url, String json, String token) throws Exception {
        MvcResult res = mockMvc.perform(post(url)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
