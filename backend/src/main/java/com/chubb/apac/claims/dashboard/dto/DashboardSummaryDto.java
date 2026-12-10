package com.chubb.apac.claims.dashboard.dto;

import com.chubb.apac.claims.claim.entity.ClaimStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryDto {
    private String role;

    // Customer metrics
    private Long totalClaims;
    private Long pendingClaims;
    private Long approvedClaims;
    private Long settledClaims;
    private Long rejectedClaims;

    // Claims Officer metrics
    private Long unassignedClaims;
    private Long assignedClaims;
    private Long pendingReviews;
    private Long additionalInfoRequests;
    private Long completedClaims;

    // Manager metrics
    private Long totalOutstandingClaims;
    private Double averageProcessingTimeHours;
    private BigDecimal totalOutstandingLiability;
    private Map<ClaimStatus, Long> claimsByStatus;
    private List<MarketLiabilityDto> claimsByMarket;
}
