package com.chubb.apac.claims.assessment.controller;

import com.chubb.apac.claims.assessment.dto.ClaimDecisionRequest;
import com.chubb.apac.claims.assessment.dto.RequestInformationRequest;
import com.chubb.apac.claims.assessment.dto.ReviewClaimRequest;
import com.chubb.apac.claims.assessment.service.ClaimAssessmentService;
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
@Tag(name = "Claim Assessment", description = "Review, information requests, and claim approval/rejection decisions")
public class ClaimAssessmentController {

    private final ClaimAssessmentService assessmentService;

    @PutMapping("/{id}/review")
    @PreAuthorize("hasRole('CLAIMS_OFFICER')")
    @Operation(summary = "Move an assigned claim to UNDER_REVIEW")
    public ResponseEntity<ApiResponse<ClaimDetailDto>> startReview(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) ReviewClaimRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ClaimDetailDto updated = assessmentService.startReview(id, request, principal);
        return ResponseEntity.ok(ApiResponse.ok("Claim moved to UNDER_REVIEW", updated));
    }

    @PostMapping("/{id}/request-information")
    @PreAuthorize("hasRole('CLAIMS_OFFICER')")
    @Operation(summary = "Request additional information from the claimant")
    public ResponseEntity<ApiResponse<ClaimDetailDto>> requestInformation(
            @PathVariable UUID id,
            @Valid @RequestBody RequestInformationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ClaimDetailDto updated = assessmentService.requestInformation(id, request, principal);
        return ResponseEntity.ok(ApiResponse.ok("Additional information requested", updated));
    }

    @PutMapping("/{id}/decision")
    @PreAuthorize("hasRole('CLAIMS_OFFICER')")
    @Operation(summary = "Approve or reject a claim under review")
    public ResponseEntity<ApiResponse<ClaimDetailDto>> makeDecision(
            @PathVariable UUID id,
            @Valid @RequestBody ClaimDecisionRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ClaimDetailDto updated = assessmentService.makeDecision(id, request, principal);
        return ResponseEntity.ok(ApiResponse.ok("Claim decision recorded", updated));
    }
}
