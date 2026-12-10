package com.chubb.apac.claims.claim.service;

import com.chubb.apac.claims.claim.entity.Claim;
import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.claim.entity.ClaimType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ClaimSpecification {

    private ClaimSpecification() {
    }

    public static Specification<Claim> withFilters(
            ClaimStatus status,
            String marketCode,
            ClaimType claimType,
            UUID customerId,
            UUID assignedOfficerId,
            boolean unassignedOnly,
            String search) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (marketCode != null && !marketCode.isBlank()) {
                predicates.add(cb.equal(root.get("marketCode"), marketCode.trim().toUpperCase()));
            }
            if (claimType != null) {
                predicates.add(cb.equal(root.get("claimType"), claimType));
            }
            if (customerId != null) {
                predicates.add(cb.equal(root.get("customer").get("id"), customerId));
            }
            if (unassignedOnly) {
                predicates.add(cb.isNull(root.get("assignedOfficer")));
            } else if (assignedOfficerId != null) {
                predicates.add(cb.equal(root.get("assignedOfficer").get("id"), assignedOfficerId));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("claimNumber")), pattern),
                        cb.like(cb.lower(root.get("policyNumber")), pattern),
                        cb.like(cb.lower(root.get("incidentLocation")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
