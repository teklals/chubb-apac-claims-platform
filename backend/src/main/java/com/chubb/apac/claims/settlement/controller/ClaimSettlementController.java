package com.chubb.apac.claims.settlement.controller;

import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.claim.dto.ClaimDetailDto;
import com.chubb.apac.claims.common.dto.ApiResponse;
import com.chubb.apac.claims.settlement.dto.SettlementRequest;
import com.chubb.apac.claims.settlement.service.ClaimSettlementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/claims")
@RequiredArgsConstructor
@Tag(name = "Claim Settlement", description = "Process financial payout and close approved claims")
public class ClaimSettlementController {

    private final ClaimSettlementService settlementService;

    @PostMapping("/{id}/settlement")
    @PreAuthorize("hasRole('CLAIMS_OFFICER')")
    @Operation(summary = "Process settlement for an APPROVED claim")
    public ResponseEntity<ApiResponse<ClaimDetailDto>> settleClaim(
            @PathVariable UUID id,
            @Valid @RequestBody SettlementRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ClaimDetailDto settled = settlementService.settleClaim(id, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Claim settlement processed successfully", settled));
    }
}
