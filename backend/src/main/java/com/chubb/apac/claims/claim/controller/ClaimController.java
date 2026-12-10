package com.chubb.apac.claims.claim.controller;

import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.claim.dto.*;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.entity.ClaimType;
import com.chubb.apac.claims.claim.service.ClaimService;
import com.chubb.apac.claims.common.dto.ApiResponse;
import com.chubb.apac.claims.common.dto.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/claims")
@RequiredArgsConstructor
@Tag(name = "Claims Management", description = "Submit, track, search, and attach documents to motor & property claims")
public class ClaimController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt", "updatedAt", "estimatedAmount", "approvedAmount", "incidentDate", "status", "marketCode", "claimNumber"
    );

    private final ClaimService claimService;

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Submit a new motor or property insurance claim")
    public ResponseEntity<ApiResponse<ClaimDetailDto>> createClaim(
            @Valid @RequestBody CreateClaimRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ClaimDetailDto created = claimService.createClaim(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Claim submitted successfully", created));
    }

    @GetMapping
    @Operation(summary = "List claims with pagination, sorting, and filtering (customers see only their own)")
    public ResponseEntity<ApiResponse<PagedResponse<ClaimSummaryDto>>> listClaims(
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(required = false) String marketCode,
            @RequestParam(required = false) ClaimType claimType,
            @RequestParam(defaultValue = "false") boolean assignedToMe,
            @RequestParam(defaultValue = "false") boolean unassignedOnly,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal UserPrincipal principal) {

        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        PagedResponse<ClaimSummaryDto> result = claimService.listClaims(
                status, marketCode, claimType, assignedToMe, unassignedOnly, search, pageable, principal);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping("/my-claims")
    @Operation(summary = "List claims belonging to the customer or assigned to the claims officer")
    public ResponseEntity<ApiResponse<PagedResponse<ClaimSummaryDto>>> getMyClaims(
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal UserPrincipal principal) {

        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        return ResponseEntity.ok(ApiResponse.ok(claimService.getMyClaims(status, pageable, principal)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get complete claim details, documents, decisions, settlement, and audit history")
    public ResponseEntity<ApiResponse<ClaimDetailDto>> getClaimById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(claimService.getClaimById(id, principal)));
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload supporting document for a claim")
    public ResponseEntity<ApiResponse<ClaimDocumentDto>> uploadDocument(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description,
            @AuthenticationPrincipal UserPrincipal principal) {
        ClaimDocumentDto uploaded = claimService.uploadDocument(id, file, description, principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Document uploaded successfully", uploaded));
    }

    @GetMapping("/{id}/documents/{docId}")
    @Operation(summary = "Download a claim document securely")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable UUID id,
            @PathVariable UUID docId,
            @AuthenticationPrincipal UserPrincipal principal) {
        ClaimService.DocumentDownload download = claimService.loadDocumentForDownload(id, docId, principal);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + download.fileName() + "\"")
                .body(download.resource());
    }

    @PostMapping("/{id}/respond")
    @PreAuthorize("hasRole('CUSTOMER')")
    @Operation(summary = "Respond to an officer's additional information request")
    public ResponseEntity<ApiResponse<ClaimDetailDto>> respondToInfoRequest(
            @PathVariable UUID id,
            @Valid @RequestBody RespondInfoRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ClaimDetailDto updated = claimService.respondToInfoRequest(id, request, principal);
        return ResponseEntity.ok(ApiResponse.ok("Response submitted and claim returned to review", updated));
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String safeSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(safePage, safeSize, Sort.by(direction, safeSort));
    }
}
