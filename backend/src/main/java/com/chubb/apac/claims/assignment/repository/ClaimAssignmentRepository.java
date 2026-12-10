package com.chubb.apac.claims.assignment.repository;

import com.chubb.apac.claims.assignment.entity.ClaimAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimAssignmentRepository extends JpaRepository<ClaimAssignment, UUID> {
    Optional<ClaimAssignment> findByClaimIdAndActiveTrue(UUID claimId);
    List<ClaimAssignment> findByClaimIdOrderByAssignedAtDesc(UUID claimId);
    List<ClaimAssignment> findByOfficerIdAndActiveTrue(UUID officerId);
}
