package com.chubb.apac.claims.assessment.dto;

import com.chubb.apac.claims.assessment.entity.DecisionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class ClaimDecisionRequest {

    @NotNull(message = "Decision (APPROVED or REJECTED) is required")
    private DecisionType decision;

    @DecimalMin(value = "0.01", message = "Approved amount must be greater than zero")
    @Digits(integer = 15, fraction = 4, message = "Invalid monetary amount format")
    private BigDecimal approvedAmount;

    @NotBlank(message = "Decision remarks are required")
    @Size(min = 5, max = 1500, message = "Remarks must be between 5 and 1500 characters")
    private String remarks;
}
