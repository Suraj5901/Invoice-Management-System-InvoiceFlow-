package com.ims;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ims.entity.BusinessSettings;
import com.ims.entity.Role;
import com.ims.entity.RoleName;
import com.ims.entity.User;
import com.ims.repository.BusinessSettingsRepository;
import com.ims.repository.RoleRepository;
import com.ims.repository.UserRepository;
import com.ims.service.SettingsService;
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
    @Autowired private BusinessSettingsRepository settingsRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String staffToken;

    @BeforeEach
    void setUp() throws Exception {
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_ADMIN).build()));
        Role staffRole = roleRepository.findByName(RoleName.ROLE_STAFF)
                .orElseGet(() -> roleRepository.save(Role.builder().name(RoleName.ROLE_STAFF).build()));

        if (settingsRepository.findById(SettingsService.DEFAULT_SETTINGS_ID).isEmpty()) {
            settingsRepository.save(BusinessSettings.builder()
                    .id(SettingsService.DEFAULT_SETTINGS_ID)
                    .companyName("Test Corp India Pvt Ltd")
                    .address("Andheri East")
                    .city("Mumbai")
                    .state("Maharashtra")
                    .pincode("400069")
                    .gstin("27AABCU9603R1ZM")
                    .invoicePrefix("TST")
                    .nextInvoiceNumber(1)
                    .defaultPaymentTermsDays(15)
                    .build());
        }

        if (userRepository.findByUsernameIgnoreCase("testadmin").isEmpty()) {
            userRepository.save(User.builder()
                    .username("testadmin").fullName("Test Admin").email("testadmin@ims.test")
                    .passwordHash(passwordEncoder.encode("Secret@123")).active(true).roles(Set.of(adminRole)).build());
        }
        if (userRepository.findByUsernameIgnoreCase("teststaff").isEmpty()) {
            userRepository.save(User.builder()
                    .username("teststaff").fullName("Test Staff").email("teststaff@ims.test")
                    .passwordHash(passwordEncoder.encode("Staff@123")).active(true).roles(Set.of(staffRole)).build());
        }

        adminToken = loginAndGetToken("testadmin", "Secret@123");
        staffToken = loginAndGetToken("teststaff", "Staff@123");
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        String payload = objectMapper.writeValueAsString(java.util.Map.of("username", username, "password", password));
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("token").asText();
    }

    @Test
    @DisplayName("Protected APIs reject unauthenticated requests and bad credentials")
    void authSecurityCheck() throws Exception {
        mockMvc.perform(get("/api/customers")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"testadmin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("End-to-end: Customer -> Product -> Intra/Inter Invoice -> PDF -> Partial & Full Payment -> Reports -> RBAC")
    void fullBusinessWorkflow() throws Exception {
        // 1. Create Intra-state customer (Maharashtra)
        String custIntraJson = """
                {"name":"Mumbai Client","email":"m@client.test","mobile":"9820001111",
                 "address":"Bandra West","city":"Mumbai","state":"Maharashtra","pincode":"400050",
                 "gstin":"27AADCS1234F1Z5","active":true}
                """;
        long intraCustId = createAndReturnId("/api/customers", custIntraJson, adminToken);

        // 2. Create Inter-state customer (Karnataka)
        String custInterJson = """
                {"name":"Bengaluru Client","email":"b@client.test","mobile":"9845002222",
                 "address":"Indiranagar","city":"Bengaluru","state":"Karnataka","pincode":"560038",
                 "gstin":"29AAACK9012H1Z8","active":true}
                """;
        long interCustId = createAndReturnId("/api/customers", custInterJson, adminToken);

        // 3. Create Product (Rs. 1,000, 18% GST)
        String code = "PRD-IT-" + System.nanoTime();
        String productJson = """
                {"name":"Cloud Consulting","productCode":"%s","hsnSacCode":"998314",
                 "description":"GST test product","unitPrice":1000.00,"gstRate":18.00,"unit":"Hour","active":true}
                """.formatted(code);
        long productId = createAndReturnId("/api/products", productJson, adminToken);

        // 4. Create Intra-state Invoice -> Expect CGST 90, SGST 90, IGST 0, Grand Total 1180
        LocalDate today = LocalDate.now();
        String intraInvJson = """
                {"customerId":%d,"invoiceDate":"%s","dueDate":"%s","saveAsDraft":false,
                 "items":[{"productId":%d,"productName":"Cloud Consulting","productCode":"%s",
                           "hsnSacCode":"998314","quantity":1,"unitPrice":1000.00,"discountPercent":0,"gstRate":18.00}]}
                """.formatted(intraCustId, today, today.plusDays(15), productId, code);

        MvcResult intraRes = mockMvc.perform(post("/api/invoices")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(intraInvJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gstType").value("INTRA_STATE"))
                .andExpect(jsonPath("$.cgstAmount").value(90.0))
                .andExpect(jsonPath("$.sgstAmount").value(90.0))
                .andExpect(jsonPath("$.igstAmount").value(0.0))
                .andExpect(jsonPath("$.grandTotal").value(1180.0))
                .andExpect(jsonPath("$.status").value("UNPAID"))
                .andReturn();
        JsonNode intraNode = objectMapper.readTree(intraRes.getResponse().getContentAsString());
        long intraInvId = intraNode.get("id").asLong();
        String intraInvNo = intraNode.get("invoiceNumber").asText();

        // 5. Create Inter-state Invoice -> Expect IGST 180, CGST 0, SGST 0, Grand Total 1180, unique number
        String interInvJson = """
                {"customerId":%d,"invoiceDate":"%s","dueDate":"%s","saveAsDraft":false,
                 "items":[{"productId":%d,"productName":"Cloud Consulting","productCode":"%s",
                           "hsnSacCode":"998314","quantity":1,"unitPrice":1000.00,"discountPercent":0,"gstRate":18.00}]}
                """.formatted(interCustId, today, today.plusDays(15), productId, code);

        MvcResult interRes = mockMvc.perform(post("/api/invoices")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(interInvJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gstType").value("INTER_STATE"))
                .andExpect(jsonPath("$.cgstAmount").value(0.0))
                .andExpect(jsonPath("$.sgstAmount").value(0.0))
                .andExpect(jsonPath("$.igstAmount").value(180.0))
                .andExpect(jsonPath("$.grandTotal").value(1180.0))
                .andReturn();
        String interInvNo = objectMapper.readTree(interRes.getResponse().getContentAsString()).get("invoiceNumber").asText();
        assertThat(interInvNo).isNotEqualTo(intraInvNo);

        // 6. Download PDF and verify real PDF bytes
        MvcResult pdfRes = mockMvc.perform(get("/api/invoices/{id}/pdf", intraInvId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(pdfBytes.length).isGreaterThan(1000);
        assertThat(new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        // 7. Record partial payment (Rs. 500) -> status PARTIALLY_PAID, balance 680
        String partialPay = """
                {"invoiceId":%d,"paymentDate":"%s","amount":500.00,"paymentMethod":"UPI","transactionReference":"UPI-PART-1"}
                """.formatted(intraInvId, today);
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(partialPay))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/invoices/{id}", intraInvId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.paidAmount").value(500.0))
                .andExpect(jsonPath("$.balanceAmount").value(680.0));

        // 8. Prevent overpayment (Rs. 700 > Rs. 680)
        String overPay = """
                {"invoiceId":%d,"paymentDate":"%s","amount":700.00,"paymentMethod":"CASH"}
                """.formatted(intraInvId, today);
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overPay))
                .andExpect(status().isBadRequest());

        // 9. Record remaining payment (Rs. 680) -> status PAID, balance 0
        String finalPay = """
                {"invoiceId":%d,"paymentDate":"%s","amount":680.00,"paymentMethod":"BANK_TRANSFER","transactionReference":"NEFT-FINAL"}
                """.formatted(intraInvId, today);
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + staffToken) // Staff CAN record payment
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(finalPay))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/invoices/{id}", intraInvId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paidAmount").value(1180.0))
                .andExpect(jsonPath("$.balanceAmount").value(0.0));

        // 10. Dashboard & Reports reflect real data
        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInvoices").isNumber())
                .andExpect(jsonPath("$.totalSales").isNumber());

        mockMvc.perform(get("/api/reports/sales?groupBy=MONTHLY").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grandTotalSales").isNumber());

        mockMvc.perform(get("/api/reports/pending-payments").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPendingInvoices").isNumber());

        // 11. Verify Staff RBAC restrictions enforced on backend
        mockMvc.perform(get("/api/products").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/customers/{id}", intraCustId)
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reports/sales").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/settings")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/invoices/{id}/cancel", intraInvId)
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isForbidden());
    }

    private long createAndReturnId(String url, String json, String token) throws Exception {
        MvcResult res = mockMvc.perform(post(url)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }
}
