package com.chubb.apac.claims.claim.repository;

import com.chubb.apac.claims.claim.entity.ClaimDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimDocumentRepository extends JpaRepository<ClaimDocument, UUID> {
    List<ClaimDocument> findByClaimIdOrderByUploadedAtDesc(UUID claimId);
    Optional<ClaimDocument> findByIdAndClaimId(UUID id, UUID claimId);
}
