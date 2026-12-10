package com.chubb.apac.claims.assignment.service;

import com.chubb.apac.claims.assignment.dto.AssignClaimRequest;
import com.chubb.apac.claims.assignment.entity.ClaimAssignment;
import com.chubb.apac.claims.assignment.repository.ClaimAssignmentRepository;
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
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClaimAssignmentService {

    private final ClaimRepository claimRepository;
    private final ClaimAssignmentRepository assignmentRepository;
    private final UserService userService;
    private final ClaimService claimService;
    private final ClaimStateMachine stateMachine;
    private final ClaimHistoryService historyService;
    private final ObjectProvider<ClaimLifecycleEventPort> eventPublisherProvider;

    @Transactional
    public ClaimDetailDto assignClaim(UUID claimId, AssignClaimRequest request, UserPrincipal principal) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + claimId));

        stateMachine.validateTransition(claim.getStatus(), ClaimStatus.ASSIGNED);

        UUID targetOfficerId = request != null ? request.getOfficerId() : null;
        if (targetOfficerId == null) {
            if (principal.getRole() == Role.CLAIMS_OFFICER) {
                targetOfficerId = principal.getId();
            } else {
                throw new BusinessValidationException("Officer ID is required when a manager assigns a claim");
            }
        }

        User officer = userService.getById(targetOfficerId);
        if (officer.getRole() != Role.CLAIMS_OFFICER || !officer.isActive()) {
            throw new BusinessValidationException("Target user must be an active CLAIMS_OFFICER");
        }
        User actor = userService.getById(principal.getId());

        assignmentRepository.findByClaimIdAndActiveTrue(claimId).ifPresent(existing -> {
            existing.setActive(false);
            assignmentRepository.save(existing);
        });

        String notes = (request != null && request.getNotes() != null) ? request.getNotes().trim() : null;
        ClaimAssignment assignment = ClaimAssignment.builder()
                .claim(claim)
                .officer(officer)
                .assignedBy(actor)
                .notes(notes)
                .active(true)
                .build();
        assignmentRepository.save(assignment);

        ClaimStatus prevStatus = claim.getStatus();
        claim.setAssignedOfficer(officer);
        claim.setStatus(ClaimStatus.ASSIGNED);
        claim = claimRepository.save(claim);

        String action = prevStatus == ClaimStatus.SUBMITTED ? "CLAIM_ASSIGNED" : "CLAIM_REASSIGNED";
        historyService.record(claim, actor, prevStatus, ClaimStatus.ASSIGNED, action,
                "Assigned to " + officer.getFullName() + (notes != null && !notes.isBlank() ? " — " + notes : ""));

        Claim finalClaim = claim;
        eventPublisherProvider.ifAvailable(publisher -> publisher.publishClaimAssigned(finalClaim, officer));
        log.info("Claim {} assigned to officer={} by={}", claim.getClaimNumber(), officer.getEmail(), actor.getEmail());

        return claimService.buildClaimDetail(claim);
    }
}
