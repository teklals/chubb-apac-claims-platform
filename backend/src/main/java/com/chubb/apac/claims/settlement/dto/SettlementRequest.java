package com.chubb.apac.claims.settlement.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementRequest {

    @DecimalMin(value = "0.01", message = "Settlement amount must be greater than zero")
    @Digits(integer = 15, fraction = 4, message = "Invalid monetary amount format")
    private BigDecimal settlementAmount;

    @NotBlank(message = "Payment method is required (e.g., BANK_TRANSFER, FAST, GIRO, CHEQUE)")
    @Size(max = 50, message = "Payment method must not exceed 50 characters")
    private String paymentMethod;

    @Size(max = 80, message = "Payment reference must not exceed 80 characters")
    private String paymentReference;

    @Size(max = 1000, message = "Settlement notes must not exceed 1000 characters")
    private String notes;
}
