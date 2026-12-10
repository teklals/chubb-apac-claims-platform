package com.chubb.apac.claims.assessment.service;

import com.chubb.apac.claims.assessment.dto.ClaimDecisionRequest;
import com.chubb.apac.claims.assessment.dto.RequestInformationRequest;
import com.chubb.apac.claims.assessment.dto.ReviewClaimRequest;
import com.chubb.apac.claims.assessment.entity.ClaimDecision;
import com.chubb.apac.claims.assessment.entity.DecisionType;
import com.chubb.apac.claims.assessment.repository.ClaimDecisionRepository;
import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.claim.dto.ClaimDetailDto;
import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.repository.ClaimRepository;
import com.chubb.apac.claims.claim.service.ClaimHistoryService;
import com.chubb.apac.claims.claim.service.ClaimService;
import com.chubb.apac.claims.claim.service.ClaimStateMachine;
import com.chubb.apac.claims.common.event.ClaimLifecycleEventPort;
import com.chubb.apac.claims.common.exception.BusinessValidationException;
import com.chubb.apac.claims.common.exception.ResourceNotFoundException;
import com.chubb.apac.claims.common.exception.UnauthorizedActionException;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimAssessmentService {

    private final ClaimRepository claimRepository;
    private final ClaimDecisionRepository decisionRepository;
    private final UserService userService;
    private final ClaimService claimService;
    private final ClaimStateMachine stateMachine;
    private final ClaimHistoryService historyService;
    private final ObjectProvider<ClaimLifecycleEventPort> eventPublisherProvider;

    @Transactional
    public ClaimDetailDto startReview(UUID claimId, ReviewClaimRequest request, UserPrincipal principal) {
        Claim claim = loadAssignedClaim(claimId, principal);
        stateMachine.validateTransition(claim.getStatus(), ClaimStatus.UNDER_REVIEW);

        User officer = userService.getById(principal.getId());
        ClaimStatus prev = claim.getStatus();
        claim.setStatus(ClaimStatus.UNDER_REVIEW);
        claim = claimRepository.save(claim);

        String notes = (request != null && request.getNotes() != null && !request.getNotes().isBlank())
                ? request.getNotes().trim()
                : "Claims officer started formal assessment";
        historyService.record(claim, officer, prev, ClaimStatus.UNDER_REVIEW, "REVIEW_STARTED", notes);
        log.info("Claim {} moved to UNDER_REVIEW by officer={}", claim.getClaimNumber(), officer.getEmail());

        return claimService.buildClaimDetail(claim);
    }

    @Transactional
    public ClaimDetailDto requestInformation(UUID claimId, RequestInformationRequest request, UserPrincipal principal) {
        Claim claim = loadAssignedClaim(claimId, principal);
        stateMachine.validateTransition(claim.getStatus(), ClaimStatus.MORE_INFO_REQUIRED);

        User officer = userService.getById(principal.getId());
        ClaimStatus prev = claim.getStatus();
        String message = request.getMessage().trim();

        claim.setStatus(ClaimStatus.MORE_INFO_REQUIRED);
        claim.setInfoRequestMessage(message);
        claim = claimRepository.save(claim);

        decisionRepository.save(ClaimDecision.builder()
                .claim(claim)
                .officer(officer)
                .decisionType(DecisionType.MORE_INFO_REQUIRED)
                .remarks(message)
                .build());

        historyService.record(claim, officer, prev, ClaimStatus.MORE_INFO_REQUIRED, "INFO_REQUESTED", message);

        Claim finalClaim = claim;
        eventPublisherProvider.ifAvailable(p -> p.publishAdditionalInfoRequested(finalClaim, officer, message));
        log.info("Additional info requested on claim {} by officer={}", claim.getClaimNumber(), officer.getEmail());

        return claimService.buildClaimDetail(claim);
    }

    @Transactional
    public ClaimDetailDto makeDecision(UUID claimId, ClaimDecisionRequest request, UserPrincipal principal) {
        if (request.getDecision() == DecisionType.MORE_INFO_REQUIRED) {
            throw new BusinessValidationException("Use /request-information endpoint to request additional information");
        }

        Claim claim = loadAssignedClaim(claimId, principal);
        ClaimStatus targetStatus = request.getDecision() == DecisionType.APPROVED
                ? ClaimStatus.APPROVED
                : ClaimStatus.REJECTED;
        stateMachine.validateTransition(claim.getStatus(), targetStatus);

        BigDecimal approvedAmount = null;
        if (targetStatus == ClaimStatus.APPROVED) {
            approvedAmount = request.getApprovedAmount();
            if (approvedAmount == null || approvedAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessValidationException("Approved amount greater than zero is required when approving a claim");
            }
            claim.setApprovedAmount(approvedAmount);
        } else {
            claim.setClosedAt(Instant.now());
        }

        User officer = userService.getById(principal.getId());
        ClaimStatus prev = claim.getStatus();
        claim.setStatus(targetStatus);
        claim.setInfoRequestMessage(null);
        claim = claimRepository.save(claim);

        String remarks = request.getRemarks().trim();
        decisionRepository.save(ClaimDecision.builder()
                .claim(claim)
                .officer(officer)
                .decisionType(request.getDecision())
                .approvedAmount(approvedAmount)
                .remarks(remarks)
                .build());

        String action = targetStatus == ClaimStatus.APPROVED ? "CLAIM_APPROVED" : "CLAIM_REJECTED";
        historyService.record(claim, officer, prev, targetStatus, action, remarks);

        Claim finalClaim = claim;
        BigDecimal finalApproved = approvedAmount;
        if (targetStatus == ClaimStatus.APPROVED) {
            eventPublisherProvider.ifAvailable(p -> p.publishClaimApproved(finalClaim, officer, finalApproved, remarks));
        } else {
            eventPublisherProvider.ifAvailable(p -> p.publishClaimRejected(finalClaim, officer, remarks));
        }
        log.info("Claim {} {} by officer={}", claim.getClaimNumber(), targetStatus, officer.getEmail());

        return claimService.buildClaimDetail(claim);
    }

    private Claim loadAssignedClaim(UUID claimId, UserPrincipal principal) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + claimId));
        if (claim.getAssignedOfficer() == null || !claim.getAssignedOfficer().getId().equals(principal.getId())) {
            throw new UnauthorizedActionException("Claim must be assigned to you before performing assessment actions");
        }
        return claim;
    }
}
