package com.chubb.apac.claims.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarketLiabilityDto {
    private String marketCode;
    private String countryName;
    private String currency;
    private long totalClaims;
    private long outstandingClaims;
    private BigDecimal outstandingExposure;
}
