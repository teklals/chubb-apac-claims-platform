package com.chubb.apac.claims.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OfficerWorkloadDto {
    private UUID officerId;
    private String officerName;
    private String officerEmail;
    private String marketCode;
    private long assignedCount;
    private long underReviewCount;
    private long moreInfoCount;
    private long completedCount;
    private long activeWorkloadCount;
}
