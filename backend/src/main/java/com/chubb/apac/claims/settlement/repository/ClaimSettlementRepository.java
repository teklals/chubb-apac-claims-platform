package com.chubb.apac.claims.settlement.repository;

import com.chubb.apac.claims.settlement.entity.ClaimSettlement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ClaimSettlementRepository extends JpaRepository<ClaimSettlement, UUID> {
    Optional<ClaimSettlement> findByClaimId(UUID claimId);
    boolean existsByClaimId(UUID claimId);
}
