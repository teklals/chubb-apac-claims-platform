package com.chubb.apac.claims.workflow;

import com.chubb.apac.claims.assessment.dto.ClaimDecisionRequest;
import com.chubb.apac.claims.assessment.dto.RequestInformationRequest;
import com.chubb.apac.claims.assessment.entity.DecisionType;
import com.chubb.apac.claims.assessment.repository.ClaimDecisionRepository;
import com.chubb.apac.claims.assignment.repository.ClaimAssignmentRepository;
import com.chubb.apac.claims.auth.dto.LoginRequest;
import com.chubb.apac.claims.claim.dto.CreateClaimRequest;
import com.chubb.apac.claims.claim.dto.RespondInfoRequest;
import com.chubb.apac.claims.claim.entity.ClaimType;
import com.chubb.apac.claims.claim.repository.ClaimDocumentRepository;
import com.chubb.apac.claims.claim.repository.ClaimHistoryRepository;
import com.chubb.apac.claims.claim.repository.ClaimRepository;
import com.chubb.apac.claims.notification.repository.NotificationRepository;
import com.chubb.apac.claims.notification.repository.OutboxEventRepository;
import com.chubb.apac.claims.settlement.dto.SettlementRequest;
import com.chubb.apac.claims.settlement.repository.ClaimSettlementRepository;
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = {"chubb.claims.events"})
class ClaimWorkflowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private UserRepository userRepository;
    @Autowired private ClaimRepository claimRepository;
    @Autowired private ClaimDocumentRepository claimDocumentRepository;
    @Autowired private ClaimHistoryRepository claimHistoryRepository;
    @Autowired private ClaimAssignmentRepository claimAssignmentRepository;
    @Autowired private ClaimDecisionRepository claimDecisionRepository;
    @Autowired private ClaimSettlementRepository claimSettlementRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;

    private String customerToken;
    private String officerToken;

    @BeforeEach
    void setup() throws Exception {
        claimSettlementRepository.deleteAll();
        claimDecisionRepository.deleteAll();
        claimAssignmentRepository.deleteAll();
        claimHistoryRepository.deleteAll();
        claimDocumentRepository.deleteAll();
        claimRepository.deleteAll();
        notificationRepository.deleteAll();
        outboxEventRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(User.builder()
                .email("customer.au@example.com")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .fullName("Liam Byrne")
                .role(Role.CUSTOMER)
                .marketCode("AU")
                .build());

        userRepository.save(User.builder()
                .email("officer.au@chubb.com")
                .passwordHash(passwordEncoder.encode("Officer123!"))
                .fullName("Chloe Chen")
                .role(Role.CLAIMS_OFFICER)
                .marketCode("AU")
                .build());

        customerToken = login("customer.au@example.com", "Password123!");
        officerToken = login("officer.au@chubb.com", "Officer123!");
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    @Test
    void shouldExecuteFullPropertyClaimLifecycleThroughSettlement() throws Exception {
        CreateClaimRequest createReq = CreateClaimRequest.builder()
                .policyNumber("POL-AU-PROP-5510")
                .claimType(ClaimType.PROPERTY)
                .marketCode("AU")
                .incidentDate(LocalDate.now().minusDays(3))
                .incidentLocation("Sydney CBD, NSW")
                .description("Burst pipe causing water damage to kitchen flooring")
                .propertyAddress("45 Pitt Street, Sydney NSW 2000")
                .estimatedAmount(new BigDecimal("12500.00"))
                .build();

        MvcResult createRes = mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();

        String claimId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Customer cannot assign -> 403
        mockMvc.perform(post("/api/claims/" + claimId + "/assign")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Officer self-assigns
        mockMvc.perform(post("/api/claims/" + claimId + "/assign")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"));

        // Officer cannot approve before starting review -> 409 Conflict
        ClaimDecisionRequest approveEarly = ClaimDecisionRequest.builder()
                .decision(DecisionType.APPROVED)
                .approvedAmount(new BigDecimal("11000.00"))
                .remarks("Early attempt")
                .build();
        mockMvc.perform(put("/api/claims/" + claimId + "/decision")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveEarly)))
                .andExpect(status().isConflict());

        // Officer starts review
        mockMvc.perform(put("/api/claims/" + claimId + "/review")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UNDER_REVIEW"));

        // Officer requests additional info
        mockMvc.perform(post("/api/claims/" + claimId + "/request-information")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestInformationRequest("Please provide plumber invoice"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("MORE_INFO_REQUIRED"));

        // Customer responds
        mockMvc.perform(post("/api/claims/" + claimId + "/respond")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RespondInfoRequest("Uploaded plumber quote #PLM-77"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UNDER_REVIEW"));

        // Officer approves
        ClaimDecisionRequest approveReq = ClaimDecisionRequest.builder()
                .decision(DecisionType.APPROVED)
                .approvedAmount(new BigDecimal("11250.00"))
                .remarks("Verified repair quote and policy coverage")
                .build();
        mockMvc.perform(put("/api/claims/" + claimId + "/decision")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(approveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.approvedAmount").value(11250.00));

        // Officer settles
        SettlementRequest settlementReq = SettlementRequest.builder()
                .paymentMethod("BANK_TRANSFER")
                .notes("Disbursed via EFT")
                .build();
        mockMvc.perform(post("/api/claims/" + claimId + "/settlement")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settlementReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SETTLED"))
                .andExpect(jsonPath("$.data.settledAmount").value(11250.00))
                .andExpect(jsonPath("$.data.settlement.paymentMethod").value("BANK_TRANSFER"))
                .andExpect(jsonPath("$.data.history.length()").value(7));
    }
}
