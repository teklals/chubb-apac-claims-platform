package com.chubb.apac.claims.claim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RespondInfoRequest {
    @NotBlank(message = "Response message is required")
    @Size(min = 3, max = 1500, message = "Response message must be between 3 and 1500 characters")
    private String message;
}
