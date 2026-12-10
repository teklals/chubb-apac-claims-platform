package com.chubb.apac.claims.claim;

import com.chubb.apac.claims.assessment.repository.ClaimDecisionRepository;
import com.chubb.apac.claims.assignment.repository.ClaimAssignmentRepository;
import com.chubb.apac.claims.auth.dto.LoginRequest;
import com.chubb.apac.claims.claim.dto.CreateClaimRequest;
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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = {"chubb.claims.events"})
class ClaimControllerIntegrationTest {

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

    private String customerAToken;
    private String customerBToken;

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
                .email("cust.a@example.com")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .fullName("Customer A")
                .role(Role.CUSTOMER)
                .marketCode("SG")
                .build());
        userRepository.save(User.builder()
                .email("cust.b@example.com")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .fullName("Customer B")
                .role(Role.CUSTOMER)
                .marketCode("HK")
                .build());

        customerAToken = login("cust.a@example.com", "Password123!");
        customerBToken = login("cust.b@example.com", "Password123!");
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    @Test
    void shouldCreateClaimUploadDocumentAndEnforceCustomerIsolation() throws Exception {
        CreateClaimRequest request = CreateClaimRequest.builder()
                .policyNumber("POL-SG-9981")
                .claimType(ClaimType.MOTOR)
                .marketCode("SG")
                .incidentDate(LocalDate.now().minusDays(1))
                .incidentLocation("Marina Bay, Singapore")
                .description("Side mirror and door panel damage in carpark")
                .vehicleRegistration("SGP8821K")
                .estimatedAmount(new BigDecimal("2850.75"))
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + customerAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.currency").value("SGD"))
                .andExpect(jsonPath("$.data.history[0].action").value("CLAIM_SUBMITTED"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data");
        String claimId = created.path("id").asText();

        // Customer B cannot view Customer A's claim -> 403
        mockMvc.perform(get("/api/claims/" + claimId)
                        .header("Authorization", "Bearer " + customerBToken))
                .andExpect(status().isForbidden());

        // Customer A uploads supporting document
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "police-report.txt",
                "text/plain",
                "Traffic incident report #12345".getBytes(StandardCharsets.UTF_8)
        );

        MvcResult uploadResult = mockMvc.perform(multipart("/api/claims/" + claimId + "/documents")
                        .file(file)
                        .param("description", "Police report")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.fileName").value("police-report.txt"))
                .andReturn();

        String docId = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Customer A can download their document
        mockMvc.perform(get("/api/claims/" + claimId + "/documents/" + docId)
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isOk())
                .andExpect(content().string("Traffic incident report #12345"));

        // Customer B cannot download Customer A's document -> 403
        mockMvc.perform(get("/api/claims/" + claimId + "/documents/" + docId)
                        .header("Authorization", "Bearer " + customerBToken))
                .andExpect(status().isForbidden());

        // My-claims returns 1 for Customer A and 0 for Customer B
        mockMvc.perform(get("/api/claims/my-claims")
                        .header("Authorization", "Bearer " + customerAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        mockMvc.perform(get("/api/claims/my-claims")
                        .header("Authorization", "Bearer " + customerBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }
}
