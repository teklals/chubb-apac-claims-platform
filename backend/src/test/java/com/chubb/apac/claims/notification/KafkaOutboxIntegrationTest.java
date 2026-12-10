package com.chubb.apac.claims.notification;

import com.chubb.apac.claims.assessment.repository.ClaimDecisionRepository;
import com.chubb.apac.claims.assignment.repository.ClaimAssignmentRepository;
import com.chubb.apac.claims.auth.dto.LoginRequest;
import com.chubb.apac.claims.claim.dto.CreateClaimRequest;
import com.chubb.apac.claims.claim.entity.ClaimType;
import com.chubb.apac.claims.claim.repository.ClaimDocumentRepository;
import com.chubb.apac.claims.claim.repository.ClaimHistoryRepository;
import com.chubb.apac.claims.claim.repository.ClaimRepository;
import com.chubb.apac.claims.notification.entity.OutboxStatus;
import com.chubb.apac.claims.notification.event.ClaimSubmitted;
import com.chubb.apac.claims.notification.repository.NotificationRepository;
import com.chubb.apac.claims.notification.repository.OutboxEventRepository;
import com.chubb.apac.claims.notification.service.NotificationProcessingService;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = {"chubb.claims.events"})
class KafkaOutboxIntegrationTest {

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
    @Autowired private NotificationProcessingService notificationProcessingService;

    private User customer;
    private User officer;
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

        customer = userRepository.save(User.builder()
                .email("cust.jp@example.com")
                .passwordHash(passwordEncoder.encode("Password123!"))
                .fullName("Kenji Sato")
                .role(Role.CUSTOMER)
                .marketCode("JP")
                .build());

        officer = userRepository.save(User.builder()
                .email("officer.jp@chubb.com")
                .passwordHash(passwordEncoder.encode("Officer123!"))
                .fullName("Yuki Tanaka")
                .role(Role.CLAIMS_OFFICER)
                .marketCode("JP")
                .build());

        customerToken = login("cust.jp@example.com", "Password123!");
        officerToken = login("officer.jp@chubb.com", "Officer123!");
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
    void shouldPublishOutboxEventsThroughKafkaAndDeduplicateNotifications() throws Exception {
        CreateClaimRequest request = CreateClaimRequest.builder()
                .policyNumber("POL-JP-MOT-3001")
                .claimType(ClaimType.MOTOR)
                .marketCode("JP")
                .incidentDate(LocalDate.now().minusDays(1))
                .incidentLocation("Shibuya, Tokyo")
                .description("Front fender impact in heavy rain")
                .vehicleRegistration("品川 500 あ 1234")
                .estimatedAmount(new BigDecimal("350000.00"))
                .build();

        MvcResult createRes = mockMvc.perform(post("/api/claims")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        String claimId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asText();

        // Wait briefly for async Kafka listener to consume ClaimSubmitted
        waitUntil(() -> notificationRepository.countByRecipientIdAndReadFalse(customer.getId()) >= 1);

        assertThat(outboxEventRepository.countByStatus(OutboxStatus.PUBLISHED)).isGreaterThanOrEqualTo(1);

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].eventType").value("ClaimSubmitted"));

        // Assign claim -> officer should receive ClaimAssigned notification via Kafka
        mockMvc.perform(post("/api/claims/" + claimId + "/assign")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk());

        waitUntil(() -> notificationRepository.countByRecipientIdAndReadFalse(officer.getId()) >= 1);

        // Idempotency check: delivering duplicate eventId twice creates only 1 row
        String dupEventId = "dup-test-" + UUID.randomUUID();
        ClaimSubmitted duplicateEvent = new ClaimSubmitted(
                dupEventId,
                UUID.fromString(claimId),
                "CLM-JP-2026-DUP",
                customer.getId(),
                ClaimType.MOTOR,
                "JP",
                "JPY",
                new BigDecimal("1000"),
                Instant.now()
        );
        long before = notificationRepository.count();
        notificationProcessingService.processEvent(duplicateEvent);
        notificationProcessingService.processEvent(duplicateEvent);
        assertThat(notificationRepository.count()).isEqualTo(before + 1);
    }

    private void waitUntil(java.util.function.BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 8000;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(150);
        }
        assertThat(condition.getAsBoolean()).isTrue();
    }
}
