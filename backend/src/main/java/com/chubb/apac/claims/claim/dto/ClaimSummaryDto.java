package com.chubb.apac.claims.claim.dto;

import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.entity.ClaimType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimSummaryDto {
    private UUID id;
    private String claimNumber;
    private String policyNumber;
    private ClaimType claimType;
    private ClaimStatus status;
    private String marketCode;
    private String currency;
    private LocalDate incidentDate;
    private String incidentLocation;
    private BigDecimal estimatedAmount;
    private BigDecimal approvedAmount;
    private BigDecimal settledAmount;
    private UUID customerId;
    private String customerName;
    private UUID assignedOfficerId;
    private String assignedOfficerName;
    private Instant createdAt;
    private Instant updatedAt;

    public static ClaimSummaryDto from(Claim claim) {
        return ClaimSummaryDto.builder()
                .id(claim.getId())
                .claimNumber(claim.getClaimNumber())
                .policyNumber(claim.getPolicyNumber())
                .claimType(claim.getClaimType())
                .status(claim.getStatus())
                .marketCode(claim.getMarketCode())
                .currency(claim.getCurrency())
                .incidentDate(claim.getIncidentDate())
                .incidentLocation(claim.getIncidentLocation())
                .estimatedAmount(claim.getEstimatedAmount())
                .approvedAmount(claim.getApprovedAmount())
                .settledAmount(claim.getSettledAmount())
                .customerId(claim.getCustomer().getId())
                .customerName(claim.getCustomer().getFullName())
                .assignedOfficerId(claim.getAssignedOfficer() != null ? claim.getAssignedOfficer().getId() : null)
                .assignedOfficerName(claim.getAssignedOfficer() != null ? claim.getAssignedOfficer().getFullName() : null)
                .createdAt(claim.getCreatedAt())
                .updatedAt(claim.getUpdatedAt())
                .build();
    }
}
