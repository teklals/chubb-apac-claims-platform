package com.chubb.apac.claims.dashboard.controller;

import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.common.dto.ApiResponse;
import com.chubb.apac.claims.dashboard.dto.DashboardSummaryDto;
import com.chubb.apac.claims.dashboard.dto.LiabilityExposureDto;
import com.chubb.apac.claims.dashboard.dto.OfficerWorkloadDto;
import com.chubb.apac.claims.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard & Reporting", description = "Real-time claims metrics, officer workload, and APAC liability exposure")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    @Operation(summary = "Get role-specific dashboard summary metrics")
    public ResponseEntity<ApiResponse<DashboardSummaryDto>> getSummary(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getSummary(principal)));
    }

    @GetMapping("/workload")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER', 'MANAGER')")
    @Operation(summary = "Get claims officer workload breakdown")
    public ResponseEntity<ApiResponse<List<OfficerWorkloadDto>>> getWorkload() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getWorkload()));
    }

    @GetMapping("/liability")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Get outstanding liability exposure by APAC market, currency, and claim type")
    public ResponseEntity<ApiResponse<LiabilityExposureDto>> getLiability() {
        return ResponseEntity.ok(ApiResponse.ok(dashboardService.getLiability()));
    }
}
