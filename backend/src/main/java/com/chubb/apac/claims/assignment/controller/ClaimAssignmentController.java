package com.chubb.apac.claims.assignment.controller;

import com.chubb.apac.claims.assignment.dto.AssignClaimRequest;
import com.chubb.apac.claims.assignment.service.ClaimAssignmentService;
import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.claim.dto.ClaimDetailDto;
import com.chubb.apac.claims.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/claims")
@RequiredArgsConstructor
@Tag(name = "Claim Assignment", description = "Pick up or assign incoming claims to claims officers")
public class ClaimAssignmentController {

    private final ClaimAssignmentService assignmentService;

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER', 'MANAGER')")
    @Operation(summary = "Assign a claim to a claims officer (or self-pickup if officerId omitted)")
    public ResponseEntity<ApiResponse<ClaimDetailDto>> assignClaim(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) AssignClaimRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ClaimDetailDto updated = assignmentService.assignClaim(id, request, principal);
        return ResponseEntity.ok(ApiResponse.ok("Claim assigned successfully", updated));
    }
}
