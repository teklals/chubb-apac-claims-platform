package com.chubb.apac.claims.assignment.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssignClaimRequest {
    private UUID officerId;

    @Size(max = 500, message = "Assignment notes must not exceed 500 characters")
    private String notes;
}
