package com.chubb.apac.claims.common.config;

import com.chubb.apac.claims.assessment.entity.ClaimDecision;
import com.chubb.apac.claims.assessment.entity.DecisionType;
import com.chubb.apac.claims.assessment.repository.ClaimDecisionRepository;
import com.chubb.apac.claims.assignment.entity.ClaimAssignment;
import com.chubb.apac.claims.assignment.repository.ClaimAssignmentRepository;
import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimHistory;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.entity.ClaimType;
import com.chubb.apac.claims.claim.repository.ClaimHistoryRepository;
import com.chubb.apac.claims.claim.repository.ClaimRepository;
import com.chubb.apac.claims.settlement.entity.ClaimSettlement;
import com.chubb.apac.claims.settlement.repository.ClaimSettlementRepository;
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final ClaimRepository claimRepository;
    private final ClaimHistoryRepository historyRepository;
    private final ClaimAssignmentRepository assignmentRepository;
    private final ClaimDecisionRepository decisionRepository;
    private final ClaimSettlementRepository settlementRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }

        String defaultHash = passwordEncoder.encode("Password123!");

        User custSg = userRepository.save(User.builder()
                .email("customer@chubb-demo.com")
                .passwordHash(defaultHash)
                .fullName("Wei Ming Tan")
                .role(Role.CUSTOMER)
                .marketCode("SG")
                .phone("+65-9123-4567")
                .build());

        User custJp = userRepository.save(User.builder()
                .email("kenji.sato@chubb-demo.com")
                .passwordHash(defaultHash)
                .fullName("Kenji Sato")
                .role(Role.CUSTOMER)
                .marketCode("JP")
                .phone("+81-90-1234-5678")
                .build());

        User officer1 = userRepository.save(User.builder()
                .email("officer@chubb-demo.com")
                .passwordHash(defaultHash)
                .fullName("Marcus Lim")
                .role(Role.CLAIMS_OFFICER)
                .marketCode("SG")
                .phone("+65-6398-8001")
                .build());

        User officer2 = userRepository.save(User.builder()
                .email("chloe.chen@chubb-demo.com")
                .passwordHash(defaultHash)
                .fullName("Chloe Chen")
                .role(Role.CLAIMS_OFFICER)
                .marketCode("AU")
                .phone("+61-2-9335-3200")
                .build());

        User manager = userRepository.save(User.builder()
                .email("manager@chubb-demo.com")
                .passwordHash(defaultHash)
                .fullName("Priya Menon")
                .role(Role.MANAGER)
                .marketCode("SG")
                .phone("+65-6398-8099")
                .build());

        // 1. SG Motor - SUBMITTED (unassigned)
        Claim c1 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-SG-2026-1001")
                .policyNumber("POL-SG-MOT-7712")
                .customer(custSg)
                .claimType(ClaimType.MOTOR)
                .status(ClaimStatus.SUBMITTED)
                .marketCode("SG")
                .currency("SGD")
                .incidentDate(LocalDate.now().minusDays(2))
                .incidentLocation("CTE Expressway Exit 10, Singapore")
                .description("Rear-end collision during evening peak hour; rear bumper and tail light damaged.")
                .vehicleRegistration("SML4821G")
                .estimatedAmount(new BigDecimal("4800.00"))
                .build());
        addHistory(c1, custSg, null, ClaimStatus.SUBMITTED, "CLAIM_SUBMITTED", "Claim submitted via portal");

        // 2. SG Property - UNDER_REVIEW (assigned to officer1)
        Claim c2 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-SG-2026-1002")
                .policyNumber("POL-SG-PRP-2204")
                .customer(custSg)
                .assignedOfficer(officer1)
                .claimType(ClaimType.PROPERTY)
                .status(ClaimStatus.UNDER_REVIEW)
                .marketCode("SG")
                .currency("SGD")
                .incidentDate(LocalDate.now().minusDays(6))
                .incidentLocation("Bukit Timah Road, Singapore")
                .description("Roof storm damage causing water leakage into master bedroom ceiling.")
                .propertyAddress("18 Bukit Timah Crescent, Singapore 259712")
                .estimatedAmount(new BigDecimal("14500.00"))
                .build());
        assignmentRepository.save(ClaimAssignment.builder().claim(c2).officer(officer1).assignedBy(manager).active(true).build());
        addHistory(c2, custSg, null, ClaimStatus.SUBMITTED, "CLAIM_SUBMITTED", "Initial submission");
        addHistory(c2, officer1, ClaimStatus.SUBMITTED, ClaimStatus.ASSIGNED, "CLAIM_ASSIGNED", "Picked up by Marcus Lim");
        addHistory(c2, officer1, ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW, "REVIEW_STARTED", "Reviewing contractor quote");

        // 3. HK Property - MORE_INFO_REQUIRED (assigned to officer1)
        Claim c3 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-HK-2026-1003")
                .policyNumber("POL-HK-PRP-8810")
                .customer(custSg)
                .assignedOfficer(officer1)
                .claimType(ClaimType.PROPERTY)
                .status(ClaimStatus.MORE_INFO_REQUIRED)
                .marketCode("HK")
                .currency("HKD")
                .incidentDate(LocalDate.now().minusDays(9))
                .incidentLocation("Wan Chai, Hong Kong")
                .description("Electrical short circuit damaged kitchen cabinetry and appliances.")
                .propertyAddress("Flat 12B, Johnston Road, Wan Chai, HK")
                .estimatedAmount(new BigDecimal("68000.00"))
                .infoRequestMessage("Please upload the licensed electrician inspection report and appliance invoices.")
                .build());
        assignmentRepository.save(ClaimAssignment.builder().claim(c3).officer(officer1).assignedBy(officer1).active(true).build());
        addHistory(c3, custSg, null, ClaimStatus.SUBMITTED, "CLAIM_SUBMITTED", "Initial submission");
        addHistory(c3, officer1, ClaimStatus.SUBMITTED, ClaimStatus.ASSIGNED, "CLAIM_ASSIGNED", "Assigned to Marcus Lim");
        addHistory(c3, officer1, ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW, "REVIEW_STARTED", "Assessment initiated");
        addHistory(c3, officer1, ClaimStatus.UNDER_REVIEW, ClaimStatus.MORE_INFO_REQUIRED, "INFO_REQUESTED", c3.getInfoRequestMessage());

        // 4. AU Motor - APPROVED (assigned to officer2, ready for settlement)
        Claim c4 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-AU-2026-1004")
                .policyNumber("POL-AU-MOT-4490")
                .customer(custJp)
                .assignedOfficer(officer2)
                .claimType(ClaimType.MOTOR)
                .status(ClaimStatus.APPROVED)
                .marketCode("AU")
                .currency("AUD")
                .incidentDate(LocalDate.now().minusDays(12))
                .incidentLocation("Melbourne CBD, VIC")
                .description("Hailstorm windshield fracture and bonnet denting.")
                .vehicleRegistration("VIC902AW")
                .estimatedAmount(new BigDecimal("7200.00"))
                .approvedAmount(new BigDecimal("6850.00"))
                .build());
        assignmentRepository.save(ClaimAssignment.builder().claim(c4).officer(officer2).assignedBy(manager).active(true).build());
        decisionRepository.save(ClaimDecision.builder()
                .claim(c4).officer(officer2).decisionType(DecisionType.APPROVED)
                .approvedAmount(new BigDecimal("6850.00"))
                .remarks("Repairer assessment verified; excess AUD 350 deducted.").build());
        addHistory(c4, custJp, null, ClaimStatus.SUBMITTED, "CLAIM_SUBMITTED", "Submitted online");
        addHistory(c4, officer2, ClaimStatus.SUBMITTED, ClaimStatus.ASSIGNED, "CLAIM_ASSIGNED", "Assigned to Chloe Chen");
        addHistory(c4, officer2, ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW, "REVIEW_STARTED", "Assessor reviewing");
        addHistory(c4, officer2, ClaimStatus.UNDER_REVIEW, ClaimStatus.APPROVED, "CLAIM_APPROVED", "Approved AUD 6850.00");

        // 5. JP Motor - SETTLED
        Claim c5 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-JP-2026-1005")
                .policyNumber("POL-JP-MOT-3319")
                .customer(custJp)
                .assignedOfficer(officer2)
                .claimType(ClaimType.MOTOR)
                .status(ClaimStatus.SETTLED)
                .marketCode("JP")
                .currency("JPY")
                .incidentDate(LocalDate.now().minusDays(20))
                .incidentLocation("Minato-ku, Tokyo")
                .description("Parking garage pillar scrape along passenger side doors.")
                .vehicleRegistration("品川 300 さ 8812")
                .estimatedAmount(new BigDecimal("420000.00"))
                .approvedAmount(new BigDecimal("395000.00"))
                .settledAmount(new BigDecimal("395000.00"))
                .closedAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .build());
        assignmentRepository.save(ClaimAssignment.builder().claim(c5).officer(officer2).assignedBy(officer2).active(true).build());
        decisionRepository.save(ClaimDecision.builder()
                .claim(c5).officer(officer2).decisionType(DecisionType.APPROVED)
                .approvedAmount(new BigDecimal("395000.00"))
                .remarks("Approved dealer bodyshop estimate.").build());
        settlementRepository.save(ClaimSettlement.builder()
                .claim(c5).settledBy(officer2).settlementAmount(new BigDecimal("395000.00"))
                .currency("JPY").paymentMethod("BANK_TRANSFER").paymentReference("PAY-JP-902145")
                .notes("Settled to claimant bank account").build());
        addHistory(c5, custJp, null, ClaimStatus.SUBMITTED, "CLAIM_SUBMITTED", "Claim filed");
        addHistory(c5, officer2, ClaimStatus.SUBMITTED, ClaimStatus.SETTLED, "CLAIM_SETTLED", "Settled JPY 395000.00");

        // 6. TH Property - ASSIGNED
        Claim c6 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-TH-2026-1006")
                .policyNumber("POL-TH-PRP-6102")
                .customer(custSg)
                .assignedOfficer(officer2)
                .claimType(ClaimType.PROPERTY)
                .status(ClaimStatus.ASSIGNED)
                .marketCode("TH")
                .currency("THB")
                .incidentDate(LocalDate.now().minusDays(4))
                .incidentLocation("Sukhumvit, Bangkok")
                .description("Monsoon flood water ingress into ground floor warehouse unit.")
                .propertyAddress("88 Sukhumvit Soi 24, Bangkok 10110")
                .estimatedAmount(new BigDecimal("245000.00"))
                .build());
        assignmentRepository.save(ClaimAssignment.builder().claim(c6).officer(officer2).assignedBy(manager).active(true).build());
        addHistory(c6, custSg, null, ClaimStatus.SUBMITTED, "CLAIM_SUBMITTED", "Submitted");
        addHistory(c6, manager, ClaimStatus.SUBMITTED, ClaimStatus.ASSIGNED, "CLAIM_ASSIGNED", "Assigned to Chloe Chen");

        // 7. MY Motor - REJECTED
        Claim c7 = claimRepository.save(Claim.builder()
                .claimNumber("CLM-MY-2026-1007")
                .policyNumber("POL-MY-MOT-5120")
                .customer(custJp)
                .assignedOfficer(officer1)
                .claimType(ClaimType.MOTOR)
                .status(ClaimStatus.REJECTED)
                .marketCode("MY")
                .currency("MYR")
                .incidentDate(LocalDate.now().minusDays(15))
                .incidentLocation("Petaling Jaya, Selangor")
                .description("Tyre sidewall puncture from road pothole.")
                .vehicleRegistration("WXY4410")
                .estimatedAmount(new BigDecimal("1800.00"))
                .closedAt(Instant.now().minus(2, ChronoUnit.DAYS))
                .build());
        assignmentRepository.save(ClaimAssignment.builder().claim(c7).officer(officer1).assignedBy(officer1).active(true).build());
        decisionRepository.save(ClaimDecision.builder()
                .claim(c7).officer(officer1).decisionType(DecisionType.REJECTED)
                .remarks("Wear-and-tear tyre damage excluded under standard motor policy section 3.2.").build());
        addHistory(c7, custJp, null, ClaimStatus.SUBMITTED, "CLAIM_SUBMITTED", "Submitted");
        addHistory(c7, officer1, ClaimStatus.SUBMITTED, ClaimStatus.REJECTED, "CLAIM_REJECTED", "Excluded under policy section 3.2");

        log.info("Seeded Chubb APAC demo dataset: 5 users and 7 claims across 6 APAC markets");
    }

    private void addHistory(Claim claim, User actor, ClaimStatus prev, ClaimStatus next, String action, String remarks) {
        historyRepository.save(ClaimHistory.builder()
                .claim(claim)
                .changedBy(actor)
                .previousStatus(prev)
                .newStatus(next)
                .action(action)
                .remarks(remarks)
                .build());
    }
}
