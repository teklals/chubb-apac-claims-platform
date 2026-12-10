package com.chubb.apac.claims.claim.service;

import com.chubb.apac.claims.claim.entity.ClaimStatus;
import com.chubb.apac.claims.common.exception.InvalidStateTransitionException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class ClaimStateMachine {

    private static final Map<ClaimStatus, Set<ClaimStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(ClaimStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(ClaimStatus.SUBMITTED, EnumSet.of(ClaimStatus.ASSIGNED));
        ALLOWED_TRANSITIONS.put(ClaimStatus.ASSIGNED, EnumSet.of(ClaimStatus.UNDER_REVIEW, ClaimStatus.ASSIGNED));
        ALLOWED_TRANSITIONS.put(ClaimStatus.UNDER_REVIEW, EnumSet.of(
                ClaimStatus.MORE_INFO_REQUIRED,
                ClaimStatus.APPROVED,
                ClaimStatus.REJECTED
        ));
        ALLOWED_TRANSITIONS.put(ClaimStatus.MORE_INFO_REQUIRED, EnumSet.of(ClaimStatus.UNDER_REVIEW));
        ALLOWED_TRANSITIONS.put(ClaimStatus.APPROVED, EnumSet.of(ClaimStatus.SETTLED));
        ALLOWED_TRANSITIONS.put(ClaimStatus.REJECTED, EnumSet.noneOf(ClaimStatus.class));
        ALLOWED_TRANSITIONS.put(ClaimStatus.SETTLED, EnumSet.noneOf(ClaimStatus.class));
    }

    public void validateTransition(ClaimStatus current, ClaimStatus target) {
        if (current == null || target == null) {
            throw new InvalidStateTransitionException("Claim status transition cannot involve null states");
        }
        Set<ClaimStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(ClaimStatus.class));
        if (!allowed.contains(target)) {
            throw new InvalidStateTransitionException(
                    String.format("Invalid claim status transition from %s to %s", current, target));
        }
    }

    public boolean canTransition(ClaimStatus current, ClaimStatus target) {
        return ALLOWED_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(ClaimStatus.class)).contains(target);
    }
}
