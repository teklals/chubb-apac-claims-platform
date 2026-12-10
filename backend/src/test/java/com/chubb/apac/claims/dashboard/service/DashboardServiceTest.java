package com.chubb.apac.claims.dashboard.service;

import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.repository.ClaimRepository;
import com.chubb.apac.claims.dashboard.dto.DashboardSummaryDto;
import com.chubb.apac.claims.dashboard.dto.OfficerWorkloadDto;
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private ClaimRepository claimRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void shouldCalculateCustomerSummaryFromRepositoryCounts() {
        UUID customerId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(User.builder()
                .id(customerId)
                .email("cust@example.com")
                .passwordHash("hash")
                .fullName("Test Customer")
                .role(Role.CUSTOMER)
                .marketCode("SG")
                .active(true)
                .build());

        when(claimRepository.countByCustomerId(customerId)).thenReturn(5L);
        when(claimRepository.countByCustomerIdAndStatusIn(eq(customerId), anyList()))
                .thenReturn(2L, 1L, 1L, 1L);

        DashboardSummaryDto summary = dashboardService.getSummary(principal);

        assertThat(summary.getTotalClaims()).isEqualTo(5L);
        assertThat(summary.getPendingClaims()).isEqualTo(2L);
        assertThat(summary.getApprovedClaims()).isEqualTo(2L);
        assertThat(summary.getRejectedClaims()).isEqualTo(1L);
    }

    @Test
    void shouldIncludeOfficersWithZeroClaimsInWorkloadReport() {
        UUID officerId = UUID.randomUUID();
        User officer = User.builder()
                .id(officerId)
                .email("officer@chubb.com")
                .fullName("Idle Officer")
                .role(Role.CLAIMS_OFFICER)
                .marketCode("TH")
                .active(true)
                .build();

        when(userRepository.findByRoleAndActiveTrue(Role.CLAIMS_OFFICER)).thenReturn(List.of(officer));
        when(claimRepository.aggregateOfficerWorkload()).thenReturn(List.of());

        List<OfficerWorkloadDto> workload = dashboardService.getWorkload();

        assertThat(workload).hasSize(1);
        assertThat(workload.get(0).getOfficerEmail()).isEqualTo("officer@chubb.com");
        assertThat(workload.get(0).getActiveWorkloadCount()).isZero();
    }
}
