package com.chubb.apac.claims.assessment.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewClaimRequest {
    @Size(max = 1000, message = "Review notes must not exceed 1000 characters")
    private String notes;
}
