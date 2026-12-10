package com.chubb.apac.claims.common;

import com.chubb.apac.claims.common.exception.BusinessValidationException;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum ApacMarket {
    SG("SG", "Singapore", "SGD"),
    HK("HK", "Hong Kong", "HKD"),
    AU("AU", "Australia", "AUD"),
    JP("JP", "Japan", "JPY"),
    TH("TH", "Thailand", "THB"),
    MY("MY", "Malaysia", "MYR");

    private final String marketCode;
    private final String countryName;
    private final String currency;

    ApacMarket(String marketCode, String countryName, String currency) {
        this.marketCode = marketCode;
        this.countryName = countryName;
        this.currency = currency;
    }

    public static ApacMarket fromCode(String marketCode) {
        if (marketCode == null || marketCode.isBlank()) {
            throw new BusinessValidationException("Market code is required");
        }
        return Arrays.stream(values())
                .filter(m -> m.marketCode.equalsIgnoreCase(marketCode.trim()))
                .findFirst()
                .orElseThrow(() -> new BusinessValidationException(
                        "Unsupported APAC market code: " + marketCode + ". Allowed values: SG, HK, AU, JP, TH, MY"));
    }
}
