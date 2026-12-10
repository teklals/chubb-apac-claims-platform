package com.chubb.apac.claims.claim.service;

import com.chubb.apac.claims.assessment.repository.ClaimDecisionRepository;
import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.claim.dto.*;
import com.chubb.apac.claims.claim.entity.*;
import com.chubb.apac.claims.claim.repository.ClaimDocumentRepository;
import com.chubb.apac.claims.claim.repository.ClaimHistoryRepository;
import com.chubb.apac.claims.claim.repository.ClaimRepository;
import com.chubb.apac.claims.common.ApacMarket;
import com.chubb.apac.claims.common.dto.PagedResponse;
import com.chubb.apac.claims.common.event.ClaimLifecycleEventPort;
import com.chubb.apac.claims.common.exception.BusinessValidationException;
import com.chubb.apac.claims.common.exception.ResourceNotFoundException;
import com.chubb.apac.claims.common.exception.UnauthorizedActionException;
import com.chubb.apac.claims.settlement.repository.ClaimSettlementRepository;
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Year;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final ClaimDocumentRepository claimDocumentRepository;
    private final ClaimHistoryRepository claimHistoryRepository;
    private final ClaimDecisionRepository claimDecisionRepository;
    private final ClaimSettlementRepository claimSettlementRepository;
    private final UserService userService;
    private final ClaimStateMachine stateMachine;
    private final ClaimHistoryService historyService;
    private final DocumentStorageService documentStorageService;
    private final ObjectProvider<ClaimLifecycleEventPort> eventPublisherProvider;

    @Transactional
    public ClaimDetailDto createClaim(CreateClaimRequest request, UserPrincipal principal) {
        User customer = userService.getById(principal.getId());
        ApacMarket market = ApacMarket.fromCode(request.getMarketCode());

        if (request.getClaimType() == ClaimType.MOTOR &&
                (request.getVehicleRegistration() == null || request.getVehicleRegistration().isBlank())) {
            throw new BusinessValidationException("Vehicle registration is required for MOTOR claims");
        }
        if (request.getClaimType() == ClaimType.PROPERTY &&
                (request.getPropertyAddress() == null || request.getPropertyAddress().isBlank())) {
            throw new BusinessValidationException("Property address is required for PROPERTY claims");
        }

        String claimNumber = generateClaimNumber(market.getMarketCode());

        Claim claim = Claim.builder()
                .claimNumber(claimNumber)
                .policyNumber(request.getPolicyNumber().trim().toUpperCase())
                .customer(customer)
                .claimType(request.getClaimType())
                .status(ClaimStatus.SUBMITTED)
                .marketCode(market.getMarketCode())
                .currency(market.getCurrency())
                .incidentDate(request.getIncidentDate())
                .incidentLocation(request.getIncidentLocation().trim())
                .description(request.getDescription().trim())
                .vehicleRegistration(request.getVehicleRegistration() != null ? request.getVehicleRegistration().trim().toUpperCase() : null)
                .propertyAddress(request.getPropertyAddress() != null ? request.getPropertyAddress().trim() : null)
                .estimatedAmount(request.getEstimatedAmount())
                .build();

        claim = claimRepository.save(claim);
        historyService.record(claim, customer, null, ClaimStatus.SUBMITTED, "CLAIM_SUBMITTED",
                "Claim submitted by customer for " + market.getCountryName() + " (" + market.getCurrency() + ")");

        Claim finalClaim = claim;
        eventPublisherProvider.ifAvailable(publisher -> publisher.publishClaimSubmitted(finalClaim));
        log.info("Created claim {} for customer={} market={}", claim.getClaimNumber(), customer.getEmail(), market.getMarketCode());

        return buildClaimDetail(claim);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ClaimSummaryDto> listClaims(
            ClaimStatus status,
            String marketCode,
            ClaimType claimType,
            boolean assignedToMe,
            boolean unassignedOnly,
            String search,
            Pageable pageable,
            UserPrincipal principal) {

        UUID customerFilter = principal.getRole() == Role.CUSTOMER ? principal.getId() : null;
        UUID officerFilter = (assignedToMe && principal.getRole() == Role.CLAIMS_OFFICER) ? principal.getId() : null;

        if (marketCode != null && !marketCode.isBlank()) {
            ApacMarket.fromCode(marketCode);
        }

        Specification<Claim> spec = ClaimSpecification.withFilters(
                status,
                marketCode,
                claimType,
                customerFilter,
                officerFilter,
                unassignedOnly,
                search
        );

        Page<ClaimSummaryDto> page = claimRepository.findAll(spec, pageable).map(ClaimSummaryDto::from);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ClaimSummaryDto> getMyClaims(ClaimStatus status, Pageable pageable, UserPrincipal principal) {
        Specification<Claim> spec;
        if (principal.getRole() == Role.CUSTOMER) {
            spec = ClaimSpecification.withFilters(status, null, null, principal.getId(), null, false, null);
        } else {
            spec = ClaimSpecification.withFilters(status, null, null, null, principal.getId(), false, null);
        }
        Page<ClaimSummaryDto> page = claimRepository.findAll(spec, pageable).map(ClaimSummaryDto::from);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public ClaimDetailDto getClaimById(UUID claimId, UserPrincipal principal) {
        Claim claim = findClaimWithAccessCheck(claimId, principal);
        return buildClaimDetail(claim);
    }

    @Transactional
    public ClaimDocumentDto uploadDocument(UUID claimId, MultipartFile file, String description, UserPrincipal principal) {
        Claim claim = findClaimWithAccessCheck(claimId, principal);
        User actor = userService.getById(principal.getId());

        DocumentStorageService.StoredFile stored = documentStorageService.store(claim.getId(), file);
        ClaimDocument document = ClaimDocument.builder()
                .claim(claim)
                .uploadedBy(actor)
                .fileName(stored.fileName())
                .contentType(stored.contentType())
                .fileSize(stored.fileSize())
                .storagePath(stored.storagePath())
                .description(description != null ? description.trim() : null)
                .build();
        document = claimDocumentRepository.save(document);

        if (principal.getRole() == Role.CUSTOMER && claim.getStatus() == ClaimStatus.MORE_INFO_REQUIRED) {
            ClaimStatus prev = claim.getStatus();
            stateMachine.validateTransition(prev, ClaimStatus.UNDER_REVIEW);
            claim.setStatus(ClaimStatus.UNDER_REVIEW);
            claim.setInfoRequestMessage(null);
            claimRepository.save(claim);
            historyService.record(claim, actor, prev, ClaimStatus.UNDER_REVIEW, "ADDITIONAL_INFO_PROVIDED",
                    "Customer uploaded document: " + stored.fileName());
        } else {
            historyService.record(claim, actor, claim.getStatus(), claim.getStatus(), "DOCUMENT_UPLOADED",
                    "Document uploaded: " + stored.fileName());
        }

        return ClaimDocumentDto.from(document);
    }

    @Transactional
    public ClaimDetailDto respondToInfoRequest(UUID claimId, RespondInfoRequest request, UserPrincipal principal) {
        Claim claim = findClaimWithAccessCheck(claimId, principal);
        if (principal.getRole() != Role.CUSTOMER) {
            throw new UnauthorizedActionException("Only the claimant customer can respond to an information request");
        }
        stateMachine.validateTransition(claim.getStatus(), ClaimStatus.UNDER_REVIEW);

        User customer = userService.getById(principal.getId());
        ClaimStatus prev = claim.getStatus();
        claim.setStatus(ClaimStatus.UNDER_REVIEW);
        claim.setInfoRequestMessage(null);
        claim = claimRepository.save(claim);

        historyService.record(claim, customer, prev, ClaimStatus.UNDER_REVIEW, "ADDITIONAL_INFO_PROVIDED",
                request.getMessage().trim());

        return buildClaimDetail(claim);
    }

    @Transactional(readOnly = true)
    public DocumentDownload loadDocumentForDownload(UUID claimId, UUID documentId, UserPrincipal principal) {
        findClaimWithAccessCheck(claimId, principal);
        ClaimDocument doc = claimDocumentRepository.findByIdAndClaimId(documentId, claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found for this claim"));
        Resource resource = documentStorageService.loadAsResource(doc.getStoragePath());
        return new DocumentDownload(doc.getFileName(), doc.getContentType(), resource);
    }

    public Claim findClaimWithAccessCheck(UUID claimId, UserPrincipal principal) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + claimId));
        if (principal.getRole() == Role.CUSTOMER && !claim.getCustomer().getId().equals(principal.getId())) {
            throw new UnauthorizedActionException("You are not authorized to access this claim");
        }
        return claim;
    }

    public ClaimDetailDto buildClaimDetail(Claim claim) {
        List<ClaimDocumentDto> docs = claimDocumentRepository.findByClaimIdOrderByUploadedAtDesc(claim.getId())
                .stream().map(ClaimDocumentDto::from).toList();
        List<ClaimHistoryDto> history = claimHistoryRepository.findByClaimIdOrderByChangedAtAsc(claim.getId())
                .stream().map(ClaimHistoryDto::from).toList();
        List<ClaimDetailDto.DecisionSummaryDto> decisions = claimDecisionRepository.findByClaimIdOrderByDecidedAtDesc(claim.getId())
                .stream().map(ClaimDetailDto.DecisionSummaryDto::from).toList();
        ClaimDetailDto.SettlementSummaryDto settlement = claimSettlementRepository.findByClaimId(claim.getId())
                .map(ClaimDetailDto.SettlementSummaryDto::from).orElse(null);

        return ClaimDetailDto.from(claim, docs, history, decisions, settlement);
    }

    private String generateClaimNumber(String marketCode) {
        String shortUuid = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return String.format("CLM-%s-%d-%s", marketCode, Year.now().getValue(), shortUuid);
    }

    public record DocumentDownload(String fileName, String contentType, Resource resource) {
    }
}
