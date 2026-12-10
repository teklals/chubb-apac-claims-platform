package com.chubb.apac.claims.claim.repository;

import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.entity.ClaimType;
import com.chubb.apac.claims.common.config.JpaAuditingConfig;
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(JpaAuditingConfig.class)
@ActiveProfiles("test")
class ClaimRepositorySchemaTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ClaimRepository claimRepository;

    @Test
    void shouldPersistAndQueryClaimWithBigDecimalAndMarketCode() {
        User customer = userRepository.save(User.builder()
                .email("customer.sg@example.com")
                .passwordHash("hashed")
                .fullName("Tan Wei Ming")
                .role(Role.CUSTOMER)
                .marketCode("SG")
                .build());

        Claim claim = claimRepository.save(Claim.builder()
                .claimNumber("CLM-SG-2026-0001")
                .policyNumber("POL-SG-MOT-1001")
                .customer(customer)
                .claimType(ClaimType.MOTOR)
                .status(ClaimStatus.SUBMITTED)
                .marketCode("SG")
                .currency("SGD")
                .incidentDate(LocalDate.now().minusDays(2))
                .incidentLocation("Orchard Road, Singapore")
                .description("Rear bumper collision at traffic junction")
                .vehicleRegistration("SBA1234X")
                .estimatedAmount(new BigDecimal("4250.5000"))
                .build());

        assertThat(claim.getId()).isNotNull();
        assertThat(claim.getCreatedAt()).isNotNull();
        assertThat(claimRepository.findByClaimNumber("CLM-SG-2026-0001"))
                .isPresent()
                .get()
                .satisfies(found -> {
                    assertThat(found.getCurrency()).isEqualTo("SGD");
                    assertThat(found.getEstimatedAmount()).isEqualByComparingTo("4250.50");
                });
    }
}
