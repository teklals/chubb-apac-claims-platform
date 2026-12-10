package com.chubb.apac.claims.claim.service;

import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimHistory;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.repository.ClaimHistoryRepository;
import com.chubb.apac.claims.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClaimHistoryService {

    private final ClaimHistoryRepository claimHistoryRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Claim claim, User changedBy, ClaimStatus previousStatus, ClaimStatus newStatus, String action, String remarks) {
        ClaimHistory history = ClaimHistory.builder()
                .claim(claim)
                .changedBy(changedBy)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .action(action)
                .remarks(remarks)
                .build();
        claimHistoryRepository.save(history);
    }
}
