package com.chubb.apac.claims.claim.repository;

import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimRepository extends JpaRepository<Claim, UUID>, JpaSpecificationExecutor<Claim> {

    Optional<Claim> findByClaimNumber(String claimNumber);

    Page<Claim> findByCustomerId(UUID customerId, Pageable pageable);

    long countByCustomerId(UUID customerId);

    long countByCustomerIdAndStatusIn(UUID customerId, List<ClaimStatus> statuses);

    long countByStatus(ClaimStatus status);

    long countByStatusIn(List<ClaimStatus> statuses);

    long countByAssignedOfficerIdAndStatusIn(UUID officerId, List<ClaimStatus> statuses);

    @Query("SELECT c.status, COUNT(c) FROM Claim c GROUP BY c.status")
    List<Object[]> countClaimsGroupedByStatus();

    @Query("SELECT c.marketCode, c.currency, COUNT(c), " +
           "COALESCE(SUM(CASE WHEN c.approvedAmount IS NOT NULL THEN c.approvedAmount ELSE c.estimatedAmount END), 0) " +
           "FROM Claim c WHERE c.status NOT IN :closedStatuses GROUP BY c.marketCode, c.currency")
    List<Object[]> findOutstandingLiabilityByMarket(@Param("closedStatuses") List<ClaimStatus> closedStatuses);

    @Query("SELECT c.claimType, COUNT(c), " +
           "COALESCE(SUM(CASE WHEN c.approvedAmount IS NOT NULL THEN c.approvedAmount ELSE c.estimatedAmount END), 0) " +
           "FROM Claim c WHERE c.status NOT IN :closedStatuses GROUP BY c.claimType")
    List<Object[]> findOutstandingLiabilityByType(@Param("closedStatuses") List<ClaimStatus> closedStatuses);

    @Query("SELECT COALESCE(SUM(CASE WHEN c.approvedAmount IS NOT NULL THEN c.approvedAmount ELSE c.estimatedAmount END), 0) " +
           "FROM Claim c WHERE c.status NOT IN :closedStatuses")
    BigDecimal sumTotalOutstandingLiability(@Param("closedStatuses") List<ClaimStatus> closedStatuses);

    @Query("SELECT c FROM Claim c WHERE c.closedAt IS NOT NULL")
    List<Claim> findAllClosedClaims();

    @Query("SELECT c.assignedOfficer.id, c.assignedOfficer.fullName, c.assignedOfficer.email, c.assignedOfficer.marketCode, " +
           "SUM(CASE WHEN c.status = 'ASSIGNED' THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN c.status = 'UNDER_REVIEW' THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN c.status = 'MORE_INFO_REQUIRED' THEN 1 ELSE 0 END), " +
           "SUM(CASE WHEN c.status IN ('APPROVED', 'REJECTED', 'SETTLED') THEN 1 ELSE 0 END) " +
           "FROM Claim c WHERE c.assignedOfficer IS NOT NULL " +
           "GROUP BY c.assignedOfficer.id, c.assignedOfficer.fullName, c.assignedOfficer.email, c.assignedOfficer.marketCode")
    List<Object[]> aggregateOfficerWorkload();
}
