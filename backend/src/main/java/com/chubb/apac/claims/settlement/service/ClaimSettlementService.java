package com.chubb.apac.claims.settlement.service;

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
import com.chubb.apac.claims.settlement.dto.SettlementRequest;
import com.chubb.apac.claims.settlement.entity.ClaimSettlement;
import com.chubb.apac.claims.settlement.repository.ClaimSettlementRepository;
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
public class ClaimSettlementService {

    private final ClaimRepository claimRepository;
    private final ClaimSettlementRepository settlementRepository;
    private final UserService userService;
    private final ClaimService claimService;
    private final ClaimStateMachine stateMachine;
    private final ClaimHistoryService historyService;
    private final ObjectProvider<ClaimLifecycleEventPort> eventPublisherProvider;

    @Transactional
    public ClaimDetailDto settleClaim(UUID claimId, SettlementRequest request, UserPrincipal principal) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + claimId));

        stateMachine.validateTransition(claim.getStatus(), ClaimStatus.SETTLED);

        if (settlementRepository.existsByClaimId(claimId)) {
            throw new BusinessValidationException("Settlement already processed for claim " + claim.getClaimNumber());
        }
        if (claim.getApprovedAmount() == null) {
            throw new BusinessValidationException("Claim does not have an approved payout amount");
        }

        BigDecimal amount = request.getSettlementAmount() != null
                ? request.getSettlementAmount()
                : claim.getApprovedAmount();
        if (amount.compareTo(claim.getApprovedAmount()) > 0) {
            throw new BusinessValidationException("Settlement amount cannot exceed approved amount");
        }

        String reference = (request.getPaymentReference() != null && !request.getPaymentReference().isBlank())
                ? request.getPaymentReference().trim()
                : "PAY-" + claim.getMarketCode() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        User officer = userService.getById(principal.getId());

        ClaimSettlement settlement = ClaimSettlement.builder()
                .claim(claim)
                .settledBy(officer)
                .settlementAmount(amount)
                .currency(claim.getCurrency())
                .paymentReference(reference)
                .paymentMethod(request.getPaymentMethod().trim().toUpperCase())
                .notes(request.getNotes() != null ? request.getNotes().trim() : null)
                .build();
        settlementRepository.save(settlement);

        ClaimStatus prev = claim.getStatus();
        claim.setSettledAmount(amount);
        claim.setStatus(ClaimStatus.SETTLED);
        claim.setClosedAt(Instant.now());
        claim = claimRepository.save(claim);

        historyService.record(claim, officer, prev, ClaimStatus.SETTLED, "CLAIM_SETTLED",
                String.format("Settled %s %s via %s (Ref: %s)", amount.toPlainString(), claim.getCurrency(),
                        settlement.getPaymentMethod(), reference));

        Claim finalClaim = claim;
        eventPublisherProvider.ifAvailable(p -> p.publishClaimSettled(finalClaim, officer, amount, reference));
        log.info("Claim {} settled for {} {} ref={}", claim.getClaimNumber(), amount, claim.getCurrency(), reference);

        return claimService.buildClaimDetail(claim);
    }
}
