package com.chubb.apac.claims.assessment.repository;

import com.chubb.apac.claims.assessment.entity.ClaimDecision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClaimDecisionRepository extends JpaRepository<ClaimDecision, UUID> {
    List<ClaimDecision> findByClaimIdOrderByDecidedAtDesc(UUID claimId);
}
