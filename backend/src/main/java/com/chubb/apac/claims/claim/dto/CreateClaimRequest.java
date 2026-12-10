package com.chubb.apac.claims.claim.dto;

import com.chubb.apac.claims.claim.entity.ClaimType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateClaimRequest {

    @NotBlank(message = "Policy number is required")
    @Size(min = 4, max = 50, message = "Policy number must be between 4 and 50 characters")
    private String policyNumber;

    @NotNull(message = "Claim type (MOTOR or PROPERTY) is required")
    private ClaimType claimType;

    @NotBlank(message = "APAC market code is required (SG, HK, AU, JP, TH, MY)")
    private String marketCode;

    @NotNull(message = "Incident date is required")
    @PastOrPresent(message = "Incident date cannot be in the future")
    private LocalDate incidentDate;

    @NotBlank(message = "Incident location is required")
    @Size(max = 255, message = "Incident location must not exceed 255 characters")
    private String incidentLocation;

    @NotBlank(message = "Incident description is required")
    @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters")
    private String description;

    @Size(max = 40, message = "Vehicle registration must not exceed 40 characters")
    private String vehicleRegistration;

    @Size(max = 255, message = "Property address must not exceed 255 characters")
    private String propertyAddress;

    @NotNull(message = "Estimated claim amount is required")
    @DecimalMin(value = "0.01", message = "Estimated amount must be greater than zero")
    @Digits(integer = 15, fraction = 4, message = "Invalid monetary amount format")
    private BigDecimal estimatedAmount;
}
