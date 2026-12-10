package com.chubb.apac.claims.claim.dto;

import com.chubb.apac.claims.claim.entity.ClaimHistory;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimHistoryDto {
    private UUID id;
    private ClaimStatus previousStatus;
    private ClaimStatus newStatus;
    private String action;
    private String remarks;
    private String changedByName;
    private String changedByRole;
    private Instant changedAt;

    public static ClaimHistoryDto from(ClaimHistory h) {
        return ClaimHistoryDto.builder()
                .id(h.getId())
                .previousStatus(h.getPreviousStatus())
                .newStatus(h.getNewStatus())
                .action(h.getAction())
                .remarks(h.getRemarks())
                .changedByName(h.getChangedBy().getFullName())
                .changedByRole(h.getChangedBy().getRole().name())
                .changedAt(h.getChangedAt())
                .build();
    }
}
