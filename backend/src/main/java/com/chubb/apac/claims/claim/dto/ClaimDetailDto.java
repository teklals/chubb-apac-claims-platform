package com.chubb.apac.claims.claim.dto;

import com.chubb.apac.claims.assessment.entity.ClaimDecision;
import com.chubb.apac.claims.assessment.entity.DecisionType;
import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.entity.ClaimType;
import com.chubb.apac.claims.settlement.entity.ClaimSettlement;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimDetailDto {
    private UUID id;
    private String claimNumber;
    private String policyNumber;
    private ClaimType claimType;
    private ClaimStatus status;
    private String marketCode;
    private String currency;
    private LocalDate incidentDate;
    private String incidentLocation;
    private String description;
    private String vehicleRegistration;
    private String propertyAddress;
    private BigDecimal estimatedAmount;
    private BigDecimal approvedAmount;
    private BigDecimal settledAmount;
    private String infoRequestMessage;
    private UUID customerId;
    private String customerName;
    private String customerEmail;
    private UUID assignedOfficerId;
    private String assignedOfficerName;
    private String assignedOfficerEmail;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant closedAt;
    private List<ClaimDocumentDto> documents;
    private List<ClaimHistoryDto> history;
    private List<DecisionSummaryDto> decisions;
    private SettlementSummaryDto settlement;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DecisionSummaryDto {
        private UUID id;
        private DecisionType decisionType;
        private BigDecimal approvedAmount;
        private String remarks;
        private String officerName;
        private Instant decidedAt;

        public static DecisionSummaryDto from(ClaimDecision d) {
            return DecisionSummaryDto.builder()
                    .id(d.getId())
                    .decisionType(d.getDecisionType())
                    .approvedAmount(d.getApprovedAmount())
                    .remarks(d.getRemarks())
                    .officerName(d.getOfficer().getFullName())
                    .decidedAt(d.getDecidedAt())
                    .build();
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SettlementSummaryDto {
        private UUID id;
        private BigDecimal settlementAmount;
        private String currency;
        private String paymentReference;
        private String paymentMethod;
        private String notes;
        private String settledByName;
        private Instant settledAt;

        public static SettlementSummaryDto from(ClaimSettlement s) {
            return SettlementSummaryDto.builder()
                    .id(s.getId())
                    .settlementAmount(s.getSettlementAmount())
                    .currency(s.getCurrency())
                    .paymentReference(s.getPaymentReference())
                    .paymentMethod(s.getPaymentMethod())
                    .notes(s.getNotes())
                    .settledByName(s.getSettledBy().getFullName())
                    .settledAt(s.getSettledAt())
                    .build();
        }
    }

    public static ClaimDetailDto from(
            Claim claim,
            List<ClaimDocumentDto> documents,
            List<ClaimHistoryDto> history,
            List<DecisionSummaryDto> decisions,
            SettlementSummaryDto settlement) {
        return ClaimDetailDto.builder()
                .id(claim.getId())
                .claimNumber(claim.getClaimNumber())
                .policyNumber(claim.getPolicyNumber())
                .claimType(claim.getClaimType())
                .status(claim.getStatus())
                .marketCode(claim.getMarketCode())
                .currency(claim.getCurrency())
                .incidentDate(claim.getIncidentDate())
                .incidentLocation(claim.getIncidentLocation())
                .description(claim.getDescription())
                .vehicleRegistration(claim.getVehicleRegistration())
                .propertyAddress(claim.getPropertyAddress())
                .estimatedAmount(claim.getEstimatedAmount())
                .approvedAmount(claim.getApprovedAmount())
                .settledAmount(claim.getSettledAmount())
                .infoRequestMessage(claim.getInfoRequestMessage())
                .customerId(claim.getCustomer().getId())
                .customerName(claim.getCustomer().getFullName())
                .customerEmail(claim.getCustomer().getEmail())
                .assignedOfficerId(claim.getAssignedOfficer() != null ? claim.getAssignedOfficer().getId() : null)
                .assignedOfficerName(claim.getAssignedOfficer() != null ? claim.getAssignedOfficer().getFullName() : null)
                .assignedOfficerEmail(claim.getAssignedOfficer() != null ? claim.getAssignedOfficer().getEmail() : null)
                .createdAt(claim.getCreatedAt())
                .updatedAt(claim.getUpdatedAt())
                .closedAt(claim.getClosedAt())
                .documents(documents)
                .history(history)
                .decisions(decisions)
                .settlement(settlement)
                .build();
    }
}
