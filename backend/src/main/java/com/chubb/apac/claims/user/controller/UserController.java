package com.chubb.apac.claims.user.controller;

import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.common.dto.ApiResponse;
import com.chubb.apac.claims.user.dto.UserSummaryDto;
import com.chubb.apac.claims.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User profile and claims officer directory")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user profile")
    public ResponseEntity<ApiResponse<UserSummaryDto>> getCurrentUser(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getProfile(principal.getId())));
    }

    @GetMapping("/officers")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER', 'MANAGER')")
    @Operation(summary = "List active claims officers, optionally filtered by APAC market code")
    public ResponseEntity<ApiResponse<List<UserSummaryDto>>> listOfficers(
            @RequestParam(required = false) String marketCode) {
        return ResponseEntity.ok(ApiResponse.ok(userService.listActiveOfficers(marketCode)));
    }
}
