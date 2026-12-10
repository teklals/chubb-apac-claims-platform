package com.chubb.apac.claims.dashboard.dto;

import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.entity.ClaimType;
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
public class LiabilityExposureDto {
    private long totalOutstandingClaims;
    private BigDecimal totalNominalExposure;
    private List<MarketLiabilityDto> byMarket;
    private List<TypeLiabilityDto> byClaimType;
    private Map<ClaimStatus, Long> countsByStatus;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TypeLiabilityDto {
        private ClaimType claimType;
        private long outstandingClaims;
        private BigDecimal outstandingExposure;
    }
}
