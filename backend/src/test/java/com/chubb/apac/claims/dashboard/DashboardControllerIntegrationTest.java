package com.chubb.apac.claims.dashboard;

import com.chubb.apac.claims.assessment.repository.ClaimDecisionRepository;
import com.chubb.apac.claims.assignment.repository.ClaimAssignmentRepository;
import com.chubb.apac.claims.auth.dto.LoginRequest;
import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.entity.ClaimType;
import com.chubb.apac.claims.claim.repository.ClaimDocumentRepository;
import com.chubb.apac.claims.claim.repository.ClaimHistoryRepository;
import com.chubb.apac.claims.claim.repository.ClaimRepository;
import com.chubb.apac.claims.notification.repository.NotificationRepository;
import com.chubb.apac.claims.notification.repository.OutboxEventRepository;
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
import java.time.Instant;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = {"chubb.claims.events"})
class DashboardControllerIntegrationTest {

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
    private String managerToken;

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

        User customer = userRepository.save(User.builder()
                .email("cust.dash@example.com")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .fullName("Dash Customer")
                .role(Role.CUSTOMER)
                .marketCode("SG")
                .build());

        User officer = userRepository.save(User.builder()
                .email("officer.dash@chubb.com")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .fullName("Dash Officer")
                .role(Role.CLAIMS_OFFICER)
                .marketCode("SG")
                .build());

        userRepository.save(User.builder()
                .email("manager.dash@chubb.com")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .fullName("Dash Manager")
                .role(Role.MANAGER)
                .marketCode("SG")
                .build());

        // 1 SUBMITTED (unassigned)
        claimRepository.save(Claim.builder()
                .claimNumber("CLM-SG-2026-D001")
                .policyNumber("POL-SG-001")
                .customer(customer)
                .claimType(ClaimType.MOTOR)
                .status(ClaimStatus.SUBMITTED)
                .marketCode("SG")
                .currency("SGD")
                .incidentDate(LocalDate.now().minusDays(1))
                .incidentLocation("Singapore")
                .description("Test claim 1")
                .estimatedAmount(new BigDecimal("2000.00"))
                .build());

        // 1 UNDER_REVIEW (assigned)
        claimRepository.save(Claim.builder()
                .claimNumber("CLM-HK-2026-D002")
                .policyNumber("POL-HK-002")
                .customer(customer)
                .assignedOfficer(officer)
                .claimType(ClaimType.PROPERTY)
                .status(ClaimStatus.UNDER_REVIEW)
                .marketCode("HK")
                .currency("HKD")
                .incidentDate(LocalDate.now().minusDays(2))
                .incidentLocation("Hong Kong")
                .description("Test claim 2")
                .estimatedAmount(new BigDecimal("15000.00"))
                .build());

        // 1 SETTLED (closed)
        claimRepository.save(Claim.builder()
                .claimNumber("CLM-SG-2026-D003")
                .policyNumber("POL-SG-003")
                .customer(customer)
                .assignedOfficer(officer)
                .claimType(ClaimType.MOTOR)
                .status(ClaimStatus.SETTLED)
                .marketCode("SG")
                .currency("SGD")
                .incidentDate(LocalDate.now().minusDays(5))
                .incidentLocation("Singapore")
                .description("Test claim 3")
                .estimatedAmount(new BigDecimal("3000.00"))
                .approvedAmount(new BigDecimal("2800.00"))
                .settledAmount(new BigDecimal("2800.00"))
                .closedAt(Instant.now())
                .build());

        customerToken = login("cust.dash@example.com", "Password123!");
        officerToken = login("officer.dash@chubb.com", "Password123!");
        managerToken = login("manager.dash@chubb.com", "Password123!");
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
    void shouldReturnRoleSpecificDashboardsAndEnforceAccessControl() throws Exception {
        // Customer summary
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.totalClaims").value(3))
                .andExpect(jsonPath("$.data.pendingClaims").value(2))
                .andExpect(jsonPath("$.data.approvedClaims").value(1));

        // Customer forbidden from workload and liability
        mockMvc.perform(get("/api/dashboard/workload")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/dashboard/liability")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Officer summary & workload
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("CLAIMS_OFFICER"))
                .andExpect(jsonPath("$.data.unassignedClaims").value(1))
                .andExpect(jsonPath("$.data.assignedClaims").value(1))
                .andExpect(jsonPath("$.data.completedClaims").value(1));

        mockMvc.perform(get("/api/dashboard/workload")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].activeWorkloadCount").value(1));

        mockMvc.perform(get("/api/dashboard/liability")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isForbidden());

        // Manager summary & liability
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MANAGER"))
                .andExpect(jsonPath("$.data.totalClaims").value(3))
                .andExpect(jsonPath("$.data.totalOutstandingClaims").value(2))
                .andExpect(jsonPath("$.data.claimsByMarket.length()").value(6));

        mockMvc.perform(get("/api/dashboard/liability")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalOutstandingClaims").value(2))
                .andExpect(jsonPath("$.data.totalNominalExposure").value(17000.00));
    }
}
